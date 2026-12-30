// SPDX-License-Identifier: GPL-2.0
/*
 * One driver for this phone's cameras that Linux has none for. Everything about a sensor (bus format, ID, modes, registers)
 * comes from the firmware file cam-<name>.bin, which camera-tables.py makes from the phone's own files.
 */
#include <linux/clk.h>
#include <linux/delay.h>
#include <linux/firmware.h>
#include <linux/gpio/consumer.h>
#include <linux/i2c.h>
#include <linux/module.h>
#include <linux/pm_runtime.h>
#include <linux/regulator/consumer.h>
#include <linux/unaligned.h>
#include <media/v4l2-ctrls.h>
#include <media/v4l2-fwnode.h>
#include <media/v4l2-subdev.h>

struct table_reg { __le16 addr, val; } __packed;
struct table_mode { __le32 width, height, hts, vts, regs; __le64 link, rate; } __packed;
struct table { /* then: modes, init, on, off, the modes' registers */
	char magic[4];
	__le16 id_reg, id, addr_len, val_len, lanes, order, modes, init, on, off;
	struct table_mode mode[];
} __packed;

enum maker { OMNIVISION, GALAXYCORE, SAMSUNG };
struct kind { const char *file; enum maker maker; u32 gain_min, gain_max, gain_one; };

static const struct kind ov32a1q = { "cam-ov32a1q.bin", OMNIVISION, 0x100, 0xf80, 0x100 };
static const struct kind gc8034 = { "cam-gc8034.bin", GALAXYCORE, 64, 1010, 64 };
static const struct kind s5kgw1 = { "cam-s5kgw1.bin", SAMSUNG, 32, 512, 32 };

static const char * const supply_names[] = { "vio", "vdig", "vana", "vfront" };

struct cam {
	struct v4l2_subdev sd;
	struct media_pad pad;
	struct v4l2_ctrl_handler ctrls;
	struct v4l2_ctrl *link, *rate, *hblank, *vblank, *exposure;
	struct regulator_bulk_data supplies[ARRAY_SIZE(supply_names)];
	struct gpio_desc *reset;
	struct clk *clk;
	const struct kind *kind;
	const struct firmware *fw;
	const struct table *t;
	const struct table_mode *mode;
	s64 links[8];
};

static struct cam *to_cam(struct v4l2_subdev *sd) { return container_of(sd, struct cam, sd); }
static struct i2c_client *client_of(struct cam *c) { return v4l2_get_subdevdata(&c->sd); }

static const struct table_reg *part(struct cam *c, int n) /* 0 init, 1 on, 2 off, 3+ modes */
{
	const struct table *t = c->t;
	const struct table_reg *r = (const void *)&t->mode[le16_to_cpu(t->modes)];
	int i;

	if (n > 0) r += le16_to_cpu(t->init);
	if (n > 1) r += le16_to_cpu(t->on);
	if (n > 2) r += le16_to_cpu(t->off);
	for (i = 3; i < n; i++) r += le32_to_cpu(t->mode[i - 3].regs);
	return r;
}

static int put(struct cam *c, u16 reg, u16 val, int len)
{
	int al = le16_to_cpu(c->t->addr_len);
	u8 b[4];

	if (al == 2) put_unaligned_be16(reg, b); else b[0] = reg;
	if (len == 2) put_unaligned_be16(val, b + al); else b[al] = val;
	return i2c_master_send(client_of(c), b, al + len) == al + len ? 0 : -EIO;
}

static int put_all(struct cam *c, int which, int count)
{
	const struct table_reg *r = part(c, which);
	int i, ret = 0;

	for (i = 0; i < count && !ret; i++) {
		ret = put(c, le16_to_cpu(r[i].addr), le16_to_cpu(r[i].val), le16_to_cpu(c->t->val_len));
		if (le16_to_cpu(r[i].addr) == 0x103)
			msleep(5); /* the sensor's own reset */
		if (c->kind->maker == SAMSUNG && le16_to_cpu(r[i].addr) == 0x6010)
			msleep(50); /* its processor starts */
	}
	if (ret)
		dev_err(&client_of(c)->dev, "part %d register 0x%x: %d\n", which, le16_to_cpu(r[i - 1].addr), ret);
	return ret;
}

static int get_id(struct cam *c)
{
	int al = le16_to_cpu(c->t->addr_len), reg = le16_to_cpu(c->t->id_reg), i;
	struct i2c_client *cl = client_of(c);
	u8 a[2], v[2];

	for (i = 0; i < 2; i++) { /* one byte at a time works on both kinds */
		struct i2c_msg m[2] = { { cl->addr, 0, al, a }, { cl->addr, I2C_M_RD, 1, &v[i] } };

		if (al == 2) put_unaligned_be16(reg + i, a); else a[0] = reg + i;
		if (i2c_transfer(cl->adapter, m, 2) != 2)
			return -EIO;
	}
	return get_unaligned_be16(v);
}

static int power_on(struct device *dev)
{
	struct cam *c = to_cam(dev_get_drvdata(dev));
	int i, ret;

	gpiod_set_value_cansleep(c->reset, 1);
	for (i = 0; i < ARRAY_SIZE(supply_names); i++) {
		ret = regulator_enable(c->supplies[i].consumer);
		if (ret)
			goto off;
		usleep_range(1000, 1500);
	}
	ret = clk_prepare_enable(c->clk);
	if (ret)
		goto off;
	usleep_range(1000, 1500);
	gpiod_set_value_cansleep(c->reset, 0);
	usleep_range(8000, 9000);
	return 0;
off:
	while (i--)
		regulator_disable(c->supplies[i].consumer);
	return ret;
}

static int power_off(struct device *dev)
{
	struct cam *c = to_cam(dev_get_drvdata(dev));

	clk_disable_unprepare(c->clk);
	gpiod_set_value_cansleep(c->reset, 1);
	regulator_bulk_disable(ARRAY_SIZE(supply_names), c->supplies);
	return 0;
}

static int set_gain(struct cam *c, u32 gain)
{
	static const u16 step[] = { 64, 88, 125, 177, 250, 354, 505, 715, 1010 }; /* the sensor's own steps, the rest is digital */
	int i = ARRAY_SIZE(step) - 1, ret;

	if (c->kind->maker == SAMSUNG)
		return put(c, 0x204, gain, 2);
	if (c->kind->maker == OMNIVISION)
		return put(c, 0x3508, gain >> 8, 1) ?: put(c, 0x3509, gain, 1);
	while (i && gain < step[i])
		i--;
	gain = gain * 64 / step[i];
	ret = put(c, 0xfe, 0, 1) ?: put(c, 0xb6, i, 1);
	return ret ?: put(c, 0xb1, gain >> 6, 1) ?: put(c, 0xb2, (gain << 2) & 0xfc, 1);
}

static int set_exposure(struct cam *c, u32 lines)
{
	if (c->kind->maker == SAMSUNG)
		return put(c, 0x202, lines, 2);
	if (c->kind->maker == GALAXYCORE)
		return put(c, 0xfe, 0, 1) ?: put(c, 0x03, lines >> 8 & 0x7f, 1) ?: put(c, 0x04, lines, 1);
	return put(c, 0x3500, lines >> 16, 1) ?: put(c, 0x3501, lines >> 8, 1) ?: put(c, 0x3502, lines, 1);
}

static int set_ctrl(struct v4l2_ctrl *ctrl)
{
	struct cam *c = container_of(ctrl->handler, struct cam, ctrls);
	struct device *dev = &client_of(c)->dev;
	u32 height = le32_to_cpu(c->mode->height);
	int ret = 0;

	if (ctrl->id == V4L2_CID_VBLANK)
		__v4l2_ctrl_modify_range(c->exposure, 4, height + ctrl->val - 24, 1, height + ctrl->val - 24);
	if (!pm_runtime_get_if_in_use(dev))
		return 0;
	if (ctrl->id == V4L2_CID_EXPOSURE)
		ret = set_exposure(c, ctrl->val);
	else if (ctrl->id == V4L2_CID_ANALOGUE_GAIN)
		ret = set_gain(c, ctrl->val);
	else if (ctrl->id == V4L2_CID_VBLANK && c->kind->maker == SAMSUNG)
		ret = put(c, 0x340, height + ctrl->val, 2);
	else if (ctrl->id == V4L2_CID_VBLANK && c->kind->maker == OMNIVISION)
		ret = put(c, 0x380e, (height + ctrl->val) >> 8, 1) ?: put(c, 0x380f, height + ctrl->val, 1);
	pm_runtime_put(dev);
	return ret;
}

static const struct v4l2_ctrl_ops ctrl_ops = { .s_ctrl = set_ctrl };

static int s_stream(struct v4l2_subdev *sd, int on)
{
	struct cam *c = to_cam(sd);
	struct device *dev = &client_of(c)->dev;
	struct v4l2_subdev_state *state = v4l2_subdev_lock_and_get_active_state(sd);
	int n = c->mode - c->t->mode, ret = 0;

	if (on) {
		ret = pm_runtime_resume_and_get(dev);
		if (!ret) {
			ret = put_all(c, 0, le16_to_cpu(c->t->init)) ?: put_all(c, 3 + n, le32_to_cpu(c->mode->regs)) ?:
			      __v4l2_ctrl_handler_setup(&c->ctrls) ?: put_all(c, 1, le16_to_cpu(c->t->on));
			dev_warn(dev, "mode %d starts: %d\n", n, ret);
			if (ret)
				pm_runtime_put(dev);
		}
	} else {
		put_all(c, 2, le16_to_cpu(c->t->off));
		msleep(35);
		pm_runtime_put(dev);
	}
	v4l2_subdev_unlock_state(state);
	return ret;
}

static u32 code_of(struct cam *c)
{
	static const u32 codes[] = { MEDIA_BUS_FMT_SBGGR10_1X10, MEDIA_BUS_FMT_SGBRG10_1X10,
				     MEDIA_BUS_FMT_SGRBG10_1X10, MEDIA_BUS_FMT_SRGGB10_1X10 };
	return codes[le16_to_cpu(c->t->order) & 3];
}

static int set_fmt(struct v4l2_subdev *sd, struct v4l2_subdev_state *state, struct v4l2_subdev_format *fmt)
{
	struct cam *c = to_cam(sd);
	const struct table_mode *m = c->t->mode;
	u32 w, h, best = U32_MAX;
	int i;

	for (i = 0; i < le16_to_cpu(c->t->modes); i++) {
		u32 off = abs((int)le32_to_cpu(c->t->mode[i].width) - (int)fmt->format.width) +
			  abs((int)le32_to_cpu(c->t->mode[i].height) - (int)fmt->format.height);
		if (off < best) {
			best = off;
			m = &c->t->mode[i];
		}
	}
	w = le32_to_cpu(m->width);
	h = le32_to_cpu(m->height);
	fmt->format = (struct v4l2_mbus_framefmt){ .width = w, .height = h, .code = code_of(c), .field = V4L2_FIELD_NONE,
						   .colorspace = V4L2_COLORSPACE_RAW };
	*v4l2_subdev_state_get_format(state, 0) = fmt->format;
	*v4l2_subdev_state_get_crop(state, 0) = (struct v4l2_rect){ .width = w, .height = h };
	if (fmt->which == V4L2_SUBDEV_FORMAT_ACTIVE) {
		u32 vb = le32_to_cpu(m->vts) - h, hb = le32_to_cpu(m->hts) - w;

		c->mode = m;
		__v4l2_ctrl_s_ctrl(c->link, m - c->t->mode);
		__v4l2_ctrl_modify_range(c->rate, 1, le64_to_cpu(m->rate), 1, le64_to_cpu(m->rate));
		__v4l2_ctrl_s_ctrl_int64(c->rate, le64_to_cpu(m->rate));
		__v4l2_ctrl_modify_range(c->hblank, hb, hb, 1, hb);
		__v4l2_ctrl_modify_range(c->vblank, vb, c->kind->maker == GALAXYCORE ? vb : 0xfff0 - h, 1, vb);
		__v4l2_ctrl_s_ctrl(c->vblank, vb);
	}
	return 0;
}

static int get_selection(struct v4l2_subdev *sd, struct v4l2_subdev_state *state, struct v4l2_subdev_selection *sel)
{
	struct cam *c = to_cam(sd);

	if (sel->target != V4L2_SEL_TGT_CROP && sel->target != V4L2_SEL_TGT_CROP_DEFAULT &&
	    sel->target != V4L2_SEL_TGT_CROP_BOUNDS && sel->target != V4L2_SEL_TGT_NATIVE_SIZE)
		return -EINVAL;
	sel->r = (struct v4l2_rect){ .width = le32_to_cpu(c->mode->width), .height = le32_to_cpu(c->mode->height) };
	return 0;
}

static int enum_code(struct v4l2_subdev *sd, struct v4l2_subdev_state *state, struct v4l2_subdev_mbus_code_enum *e)
{
	e->code = code_of(to_cam(sd));
	return e->index ? -EINVAL : 0;
}

static int enum_size(struct v4l2_subdev *sd, struct v4l2_subdev_state *state, struct v4l2_subdev_frame_size_enum *e)
{
	struct cam *c = to_cam(sd);

	if (e->index >= le16_to_cpu(c->t->modes) || e->code != code_of(c))
		return -EINVAL;
	e->min_width = e->max_width = le32_to_cpu(c->t->mode[e->index].width);
	e->min_height = e->max_height = le32_to_cpu(c->t->mode[e->index].height);
	return 0;
}

static int init_state(struct v4l2_subdev *sd, struct v4l2_subdev_state *state)
{
	struct v4l2_subdev_format fmt = { .which = V4L2_SUBDEV_FORMAT_TRY };

	fmt.format.width = le32_to_cpu(to_cam(sd)->mode->width);
	fmt.format.height = le32_to_cpu(to_cam(sd)->mode->height);
	return set_fmt(sd, state, &fmt);
}

static const struct v4l2_subdev_video_ops video_ops = { .s_stream = s_stream };
static const struct v4l2_subdev_pad_ops pad_ops = {
	.enum_mbus_code = enum_code, .enum_frame_size = enum_size, .get_fmt = v4l2_subdev_get_fmt, .set_fmt = set_fmt,
	.get_selection = get_selection,
};
static const struct v4l2_subdev_ops subdev_ops = { .video = &video_ops, .pad = &pad_ops };
static const struct v4l2_subdev_internal_ops internal_ops = { .init_state = init_state };

static int add_ctrls(struct cam *c)
{
	const struct table_mode *m = c->mode;
	u32 w = le32_to_cpu(m->width), h = le32_to_cpu(m->height), hb = le32_to_cpu(m->hts) - w, vb = le32_to_cpu(m->vts) - h;
	struct v4l2_fwnode_device_properties props;
	int i, n = le16_to_cpu(c->t->modes), ret;

	for (i = 0; i < n; i++)
		c->links[i] = le64_to_cpu(c->t->mode[i].link);
	v4l2_ctrl_handler_init(&c->ctrls, 8);
	c->link = v4l2_ctrl_new_int_menu(&c->ctrls, NULL, V4L2_CID_LINK_FREQ, n - 1, 0, c->links);
	c->rate = v4l2_ctrl_new_std(&c->ctrls, NULL, V4L2_CID_PIXEL_RATE, 1, le64_to_cpu(m->rate), 1, le64_to_cpu(m->rate));
	c->hblank = v4l2_ctrl_new_std(&c->ctrls, NULL, V4L2_CID_HBLANK, hb, hb, 1, hb);
	c->exposure = v4l2_ctrl_new_std(&c->ctrls, &ctrl_ops, V4L2_CID_EXPOSURE, 4, h + vb - 24, 1, h + vb - 24);
	c->vblank = v4l2_ctrl_new_std(&c->ctrls, &ctrl_ops, V4L2_CID_VBLANK, vb, c->kind->maker == GALAXYCORE ? vb : 0xfff0 - h, 1, vb);
	v4l2_ctrl_new_std(&c->ctrls, &ctrl_ops, V4L2_CID_ANALOGUE_GAIN, c->kind->gain_min, c->kind->gain_max, 1, c->kind->gain_one * 2);
	ret = v4l2_fwnode_device_parse(&client_of(c)->dev, &props);
	if (!ret)
		v4l2_ctrl_new_fwnode_properties(&c->ctrls, &ctrl_ops, &props);
	if (c->ctrls.error)
		return c->ctrls.error;
	c->link->flags |= V4L2_CTRL_FLAG_READ_ONLY;
	c->hblank->flags |= V4L2_CTRL_FLAG_READ_ONLY;
	c->sd.ctrl_handler = &c->ctrls;
	return ret;
}

static bool table_ok(struct cam *c)
{
	const struct table *t = c->t;
	size_t size = c->fw->size, need = sizeof(*t);
	int i, n;

	if (size < need || memcmp(t->magic, "MCAM", 4))
		return false;
	n = le16_to_cpu(t->modes);
	need += n * sizeof(t->mode[0]);
	if (!n || n > ARRAY_SIZE(c->links) || size < need)
		return false;
	need += (le16_to_cpu(t->init) + le16_to_cpu(t->on) + le16_to_cpu(t->off)) * sizeof(struct table_reg);
	for (i = 0; i < n; i++)
		need += (size_t)le32_to_cpu(t->mode[i].regs) * sizeof(struct table_reg);
	return size == need;
}

static void free_fw(void *fw) { release_firmware(fw); }

static int probe(struct i2c_client *client)
{
	struct device *dev = &client->dev;
	struct cam *c = devm_kzalloc(dev, sizeof(*c), GFP_KERNEL);
	int i, ret;

	if (!c)
		return -ENOMEM;
	c->kind = of_device_get_match_data(dev);
	ret = request_firmware(&c->fw, c->kind->file, dev) ?: devm_add_action_or_reset(dev, free_fw, (void *)c->fw);
	if (ret)
		return dev_err_probe(dev, ret, "no %s\n", c->kind->file);
	c->t = (const void *)c->fw->data;
	if (!table_ok(c))
		return dev_err_probe(dev, -EINVAL, "%s is broken\n", c->kind->file);
	c->mode = c->t->mode;

	c->clk = devm_clk_get(dev, NULL);
	c->reset = devm_gpiod_get(dev, "reset", GPIOD_OUT_HIGH);
	if (IS_ERR(c->clk) || IS_ERR(c->reset))
		return dev_err_probe(dev, IS_ERR(c->clk) ? PTR_ERR(c->clk) : PTR_ERR(c->reset), "clock or reset\n");
	for (i = 0; i < ARRAY_SIZE(supply_names); i++)
		c->supplies[i].supply = supply_names[i];
	ret = devm_regulator_bulk_get(dev, ARRAY_SIZE(supply_names), c->supplies);
	if (ret)
		return dev_err_probe(dev, ret, "power\n");

	v4l2_i2c_subdev_init(&c->sd, client, &subdev_ops);
	c->sd.internal_ops = &internal_ops;
	ret = power_on(dev);
	if (ret)
		return dev_err_probe(dev, ret, "power on\n");
	ret = get_id(c);
	dev_warn(dev, "%s: chip 0x%04x, expected 0x%04x\n", c->kind->file, ret, le16_to_cpu(c->t->id));
	if (ret != le16_to_cpu(c->t->id)) {
		ret = -ENODEV;
		goto err_power;
	}
	ret = add_ctrls(c);
	if (ret)
		goto err_ctrls;
	c->sd.flags |= V4L2_SUBDEV_FL_HAS_DEVNODE;
	c->sd.entity.function = MEDIA_ENT_F_CAM_SENSOR;
	c->pad.flags = MEDIA_PAD_FL_SOURCE;
	ret = media_entity_pads_init(&c->sd.entity, 1, &c->pad);
	if (ret)
		goto err_ctrls;
	c->sd.state_lock = c->ctrls.lock;
	ret = v4l2_subdev_init_finalize(&c->sd);
	if (ret)
		goto err_entity;
	pm_runtime_set_active(dev);
	pm_runtime_enable(dev);
	ret = v4l2_async_register_subdev_sensor(&c->sd);
	if (ret)
		goto err_pm;
	pm_runtime_idle(dev);
	return 0;
err_pm:
	pm_runtime_disable(dev);
	pm_runtime_set_suspended(dev);
	v4l2_subdev_cleanup(&c->sd);
err_entity:
	media_entity_cleanup(&c->sd.entity);
err_ctrls:
	v4l2_ctrl_handler_free(&c->ctrls);
err_power:
	power_off(dev);
	return ret;
}

static void remove(struct i2c_client *client)
{
	struct cam *c = to_cam(i2c_get_clientdata(client));

	v4l2_async_unregister_subdev(&c->sd);
	v4l2_subdev_cleanup(&c->sd);
	media_entity_cleanup(&c->sd.entity);
	v4l2_ctrl_handler_free(&c->ctrls);
	pm_runtime_disable(&client->dev);
	if (!pm_runtime_status_suspended(&client->dev))
		power_off(&client->dev);
	pm_runtime_set_suspended(&client->dev);
}

static const struct dev_pm_ops pm_ops = { SET_RUNTIME_PM_OPS(power_off, power_on, NULL) };
static const struct of_device_id ids[] = {
	{ .compatible = "ovti,ov32a1q", .data = &ov32a1q },
	{ .compatible = "galaxycore,gc8034", .data = &gc8034 },
	{ .compatible = "samsung,s5kgw1", .data = &s5kgw1 },
	{}
};
MODULE_DEVICE_TABLE(of, ids);
static struct i2c_driver cam_driver = {
	.driver = { .name = "miatoll_camera", .of_match_table = ids, .pm = &pm_ops }, .probe = probe, .remove = remove,
};
module_i2c_driver(cam_driver);
MODULE_DESCRIPTION("Cameras of the Redmi Note 9 Pro Max");
MODULE_LICENSE("GPL");
