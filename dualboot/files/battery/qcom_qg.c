// SPDX-License-Identifier: GPL-2.0-only
/*
 * Copyright (c) 2024, Danila Tikhonov <danila@jiaxyga.com>
 *
 * Miatoll/excalibur J6B 5020 mAh updates:
 * - Accurate 25 C OCV-to-SoC lookup table from Xiaomi's J6B battery profile
 * - IR compensation using S2 average voltage & current (cancels load sag)
 * - Time-gated smoothing so battery percentage stays steady
 * - Real charging/discharging/full status from the QG current register
 *   (Qualcomm QG hardware sign: negative = charging, positive = discharging)
 */

#include <linux/iio/consumer.h>
#include <linux/init.h>
#include <linux/jiffies.h>
#include <linux/kernel.h>
#include <linux/module.h>
#include <linux/mutex.h>
#include <linux/nvmem-consumer.h>
#include <linux/of.h>
#include <linux/of_address.h>
#include <linux/platform_device.h>
#include <linux/power_supply.h>
#include <linux/regmap.h>

/* BATT offsets */
#define QG_S2_NORMAL_AVG_V_DATA0_REG	0x80 /* 2-byte 0x80-0x81 */
#define QG_S2_NORMAL_AVG_I_DATA0_REG	0x82 /* 2-byte 0x82-0x83 */
#define QG_LAST_ADC_V_DATA0_REG		0xc0 /* 2-byte 0xc0-0xc1 */
#define QG_LAST_ADC_I_DATA0_REG		0xc2 /* 2-byte 0xc2-0xc3 */

/* SRAM offsets */
#define QG_SDAM_OCV_OFFSET		0x4c /* 4-byte 0x4c-0x4f */
#define QG_SDAM_LEARNED_CAPACITY_OFFSET	0x68 /* 2-byte 0x68-0x69 */

#define QG_RINT_MOHM			80
#define QG_STATUS_DEADBAND_UA		20000
#define QG_FULL_CURRENT_UA		150000

/* 25 C OCV (mV) -> SoC (%) from batterydata-J6B-sunwoda-5020mah.dtsi */
static const struct {
	int mv;
	int soc;
} j6b_ocv_table[] = {
	{ 4430, 100 },
	{ 4392, 96 },
	{ 4349, 92 },
	{ 4302, 88 },
	{ 4253, 84 },
	{ 4205, 80 },
	{ 4157, 76 },
	{ 4111, 72 },
	{ 4069, 68 },
	{ 4030, 64 },
	{ 3992, 60 },
	{ 3945, 56 },
	{ 3903, 52 },
	{ 3876, 48 },
	{ 3859, 44 },
	{ 3843, 40 },
	{ 3829, 36 },
	{ 3818, 32 },
	{ 3808, 28 },
	{ 3796, 24 },
	{ 3776, 20 },
	{ 3750, 16 },
	{ 3719, 12 },
	{ 3704, 8 },
	{ 3672, 5 },
	{ 3568, 3 },
	{ 3360, 1 },
	{ 3000, 0 },
};

struct qcom_qg_chip {
	struct device *dev;
	struct regmap *regmap;
	unsigned int base;

	struct iio_channel *batt_therm_chan;
	struct nvmem_device *sdam;

	struct power_supply *batt_psy;
	struct power_supply_battery_info *batt_info;

	struct mutex lock;
	bool has_smooth;
	int smooth_ocv_mv;
	unsigned long last_sample;
};

static int qcom_qg_get_current(struct qcom_qg_chip *chip, u8 offset, int *val)
{
	s16 temp;
	u8 readval[2];
	int ret;

	ret = regmap_bulk_read(chip->regmap, chip->base + offset, readval, 2);
	if (ret) {
		dev_err(chip->dev, "Failed to read current: %d\n", ret);
		return ret;
	}

	temp = (s16)(readval[1] << 8 | readval[0]);
	*val = div_s64((s64)temp * 152588, 1000);

	return 0;
}

static int qcom_qg_get_voltage(struct qcom_qg_chip *chip, u8 offset, int *val)
{
	int ret, temp;
	u8 readval[2];

	ret = regmap_bulk_read(chip->regmap, chip->base + offset, readval, 2);
	if (ret) {
		dev_err(chip->dev, "Failed to read voltage: %d\n", ret);
		return ret;
	}

	temp = readval[1] << 8 | readval[0];
	*val = div_u64((u64)temp * 194637, 1000);

	return 0;
}

static int qcom_qg_ocv_to_soc(int mv)
{
	int i;

	if (mv >= j6b_ocv_table[0].mv)
		return 100;
	for (i = 0; i < ARRAY_SIZE(j6b_ocv_table) - 1; i++) {
		int hi_mv = j6b_ocv_table[i].mv;
		int lo_mv = j6b_ocv_table[i + 1].mv;
		int hi_soc = j6b_ocv_table[i].soc;
		int lo_soc = j6b_ocv_table[i + 1].soc;

		if (mv >= lo_mv)
			return lo_soc + ((mv - lo_mv) * (hi_soc - lo_soc) +
					 (hi_mv - lo_mv) / 2) /
					(hi_mv - lo_mv);
	}
	return 0;
}

static int qcom_qg_get_capacity(struct qcom_qg_chip *chip, int *val)
{
	int ret, v_avg_uv, i_avg_ua = 0, ocv_mv;

	ret = qcom_qg_get_voltage(chip, QG_S2_NORMAL_AVG_V_DATA0_REG, &v_avg_uv);
	if (ret) {
		dev_err(chip->dev, "Failed to get current voltage: %d\n", ret);
		return ret;
	}
	qcom_qg_get_current(chip, QG_S2_NORMAL_AVG_I_DATA0_REG, &i_avg_ua);

	/*
	 * Hardware QG current sign is negative when charging and positive
	 * when discharging, so adding (i_avg_ua * R_int) cancels IR drop/rise.
	 */
	ocv_mv = div_s64((s64)v_avg_uv + div_s64((s64)i_avg_ua * QG_RINT_MOHM, 1000), 1000);

	mutex_lock(&chip->lock);
	if (!chip->has_smooth) {
		chip->smooth_ocv_mv = ocv_mv;
		chip->last_sample = jiffies;
		chip->has_smooth = true;
	} else if (time_after_eq(jiffies, chip->last_sample + HZ)) {
		chip->smooth_ocv_mv = (chip->smooth_ocv_mv * 7 + ocv_mv) / 8;
		chip->last_sample = jiffies;
	}
	*val = qcom_qg_ocv_to_soc(chip->smooth_ocv_mv);
	mutex_unlock(&chip->lock);

	return 0;
}

static int qcom_qg_get_status(struct qcom_qg_chip *chip, int *val)
{
	int ret, i_avg_ua, soc = 0;

	ret = qcom_qg_get_current(chip, QG_S2_NORMAL_AVG_I_DATA0_REG, &i_avg_ua);
	if (ret)
		return ret;

	qcom_qg_get_capacity(chip, &soc);

	if (i_avg_ua < -QG_STATUS_DEADBAND_UA) {
		if (soc >= 100 && i_avg_ua > -QG_FULL_CURRENT_UA)
			*val = POWER_SUPPLY_STATUS_FULL;
		else
			*val = POWER_SUPPLY_STATUS_CHARGING;
	} else if (i_avg_ua > QG_STATUS_DEADBAND_UA) {
		*val = POWER_SUPPLY_STATUS_DISCHARGING;
	} else {
		*val = soc >= 99 ? POWER_SUPPLY_STATUS_FULL :
				   POWER_SUPPLY_STATUS_NOT_CHARGING;
	}

	return 0;
}

static enum power_supply_property qcom_qg_props[] = {
	POWER_SUPPLY_PROP_STATUS,
	POWER_SUPPLY_PROP_TECHNOLOGY,
	POWER_SUPPLY_PROP_VOLTAGE_MAX_DESIGN,
	POWER_SUPPLY_PROP_VOLTAGE_MIN_DESIGN,
	POWER_SUPPLY_PROP_VOLTAGE_NOW,
	POWER_SUPPLY_PROP_VOLTAGE_AVG,
	POWER_SUPPLY_PROP_VOLTAGE_OCV,
	POWER_SUPPLY_PROP_CURRENT_NOW,
	POWER_SUPPLY_PROP_CURRENT_AVG,
	POWER_SUPPLY_PROP_CHARGE_FULL_DESIGN,
	POWER_SUPPLY_PROP_CHARGE_FULL,
	POWER_SUPPLY_PROP_CAPACITY,
	POWER_SUPPLY_PROP_TEMP,
};

static int qcom_qg_get_property(struct power_supply *psy,
				enum power_supply_property psp,
				union power_supply_propval *val)
{
	struct qcom_qg_chip *chip = power_supply_get_drvdata(psy);
	int ret;

	switch (psp) {
	case POWER_SUPPLY_PROP_STATUS:
		ret = qcom_qg_get_status(chip, &val->intval);
		if (ret)
			return ret;
		break;
	case POWER_SUPPLY_PROP_TECHNOLOGY:
		val->intval = POWER_SUPPLY_TECHNOLOGY_LION;
		break;
	case POWER_SUPPLY_PROP_VOLTAGE_MAX_DESIGN:
		val->intval = chip->batt_info->voltage_max_design_uv;
		break;
	case POWER_SUPPLY_PROP_VOLTAGE_MIN_DESIGN:
		val->intval = chip->batt_info->voltage_min_design_uv;
		break;
	case POWER_SUPPLY_PROP_VOLTAGE_NOW:
		ret = qcom_qg_get_voltage(chip,
				QG_LAST_ADC_V_DATA0_REG, &val->intval);
		if (ret)
			return ret;
		break;
	case POWER_SUPPLY_PROP_VOLTAGE_AVG:
		ret = qcom_qg_get_voltage(chip,
				QG_S2_NORMAL_AVG_V_DATA0_REG, &val->intval);
		if (ret)
			return ret;
		break;
	case POWER_SUPPLY_PROP_VOLTAGE_OCV:
		ret = nvmem_device_read(chip->sdam, QG_SDAM_OCV_OFFSET, 4, &val->intval);
		if (ret < 0)
			return ret;
		break;
	case POWER_SUPPLY_PROP_CURRENT_NOW:
		ret = qcom_qg_get_current(chip,
				QG_LAST_ADC_I_DATA0_REG, &val->intval);
		if (ret)
			return ret;
		break;
	case POWER_SUPPLY_PROP_CURRENT_AVG:
		ret = qcom_qg_get_current(chip,
				QG_S2_NORMAL_AVG_I_DATA0_REG, &val->intval);
		if (ret)
			return ret;
		break;
	case POWER_SUPPLY_PROP_CHARGE_FULL_DESIGN:
		val->intval = chip->batt_info->charge_full_design_uah;
		break;
	case POWER_SUPPLY_PROP_CHARGE_FULL:
		ret = nvmem_device_read(chip->sdam,
				QG_SDAM_LEARNED_CAPACITY_OFFSET, 2, &val->intval);
		if (ret < 0)
			return ret;
		val->intval *= 1000; /* mAh to uAh */
		break;
	case POWER_SUPPLY_PROP_CAPACITY:
		ret = qcom_qg_get_capacity(chip, &val->intval);
		if (ret)
			return ret;
		break;
	case POWER_SUPPLY_PROP_TEMP:
		ret = iio_read_channel_processed
					(chip->batt_therm_chan, &val->intval);
		if (ret < 0)
			return ret;
		val->intval /= 100; /* 1/1000 C (millidegC) to 1/10 C */
		break;
	default:
		dev_err(chip->dev, "invalid property: %d\n", psp);
		return -EINVAL;
	}
	return 0;
}

static struct power_supply_desc batt_psy_desc = {
	.name = "qcom_qg",
	.type = POWER_SUPPLY_TYPE_BATTERY,
	.properties = qcom_qg_props,
	.num_properties = ARRAY_SIZE(qcom_qg_props),
	.get_property = qcom_qg_get_property,
};

static int qcom_qg_probe(struct platform_device *pdev)
{
	struct qcom_qg_chip *chip;
	struct power_supply_config psy_cfg = {};
	int ret;

	chip = devm_kzalloc(&pdev->dev, sizeof(*chip), GFP_KERNEL);
	if (!chip)
		return -ENOMEM;

	chip->dev = &pdev->dev;
	mutex_init(&chip->lock);

	chip->regmap = dev_get_regmap(chip->dev->parent, NULL);
	if (!chip->regmap)
		return dev_err_probe(chip->dev, -ENODEV,
				     "Failed to locate the regmap\n");

	ret = device_property_read_u32(chip->dev, "reg", &chip->base);
	if (ret < 0)
		return dev_err_probe(chip->dev, ret,
				     "Couldn't read base address\n");

	chip->batt_therm_chan = devm_iio_channel_get(chip->dev, "batt-therm");
	if (IS_ERR(chip->batt_therm_chan))
		return dev_err_probe(chip->dev, PTR_ERR(chip->batt_therm_chan),
				     "Couldn't get batt-therm IIO channel\n");

	chip->sdam = devm_nvmem_device_get(chip->dev, NULL);
	if (IS_ERR(chip->sdam))
		return dev_err_probe(chip->dev, PTR_ERR(chip->sdam),
				     "Couldn't get SDAM nvmem device\n");

	psy_cfg.drv_data = chip;
	psy_cfg.of_node = chip->dev->of_node;

	chip->batt_psy =
		devm_power_supply_register(chip->dev, &batt_psy_desc, &psy_cfg);
	if (IS_ERR(chip->batt_psy))
		return dev_err_probe(chip->dev, PTR_ERR(chip->batt_psy),
				     "Failed to register power supply\n");

	ret = power_supply_get_battery_info(chip->batt_psy, &chip->batt_info);
	if (ret)
		return dev_err_probe(chip->dev, ret,
				     "Failed to get battery info\n");

	platform_set_drvdata(pdev, chip);

	return 0;
}

static const struct of_device_id qcom_qg_of_match[] = {
	{ .compatible = "qcom,pm6150-qg", },
	{ /* sentinel */ },
};
MODULE_DEVICE_TABLE(of, qcom_qg_of_match);

static struct platform_driver qcom_qg_driver = {
	.driver = {
		.name = "qcom,qcom_qg",
		.of_match_table = qcom_qg_of_match,
	},
	.probe = qcom_qg_probe,
};

module_platform_driver(qcom_qg_driver);

MODULE_AUTHOR("Danila Tikhonov <danila@jiaxyga.com>");
MODULE_DESCRIPTION("Qualcomm PMIC QGauge (QG) driver");
MODULE_LICENSE("GPL");
