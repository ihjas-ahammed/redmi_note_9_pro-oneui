// SPDX-License-Identifier: GPL-2.0
/*
 * /dev/q6call: passes commands to the sound chip's three call services (session manager, stream, processor) and waits for each
 * answer. The commands themselves are in call-sound, so they can be changed on a running phone.
 * Write: u32 service (9, 10, 11), u32 opcode, u16 session (0 for a new one), u16 0, payload. Then read: u32 status, u32 session.
 */
#include <linux/miscdevice.h>
#include <linux/module.h>
#include <linux/of.h>
#include <linux/slab.h>
#include <linux/soc/qcom/apr.h>
#include <linux/uaccess.h>

struct request { u32 service, opcode; u16 session, zero; u8 payload[]; } __packed;

static DEFINE_MUTEX(lock);
static DECLARE_WAIT_QUEUE_HEAD(wait);
static struct apr_device *services[3];
static u32 expected, answer[2];

static int callback(struct apr_device *adev, struct apr_resp_pkt *data)
{
	struct aprv2_ibasic_rsp_result_t *r = data->payload;

	if (data->hdr.opcode != APR_BASIC_RSP_RESULT || data->payload_size < sizeof(*r)) {
		dev_info(&adev->dev, "event %#x, %d bytes\n", data->hdr.opcode, data->payload_size);
		return 0;
	}
	if (r->opcode != READ_ONCE(expected))
		return 0;
	answer[0] = r->status;
	answer[1] = data->hdr.src_port;
	smp_wmb();
	WRITE_ONCE(expected, 0);
	wake_up(&wait);
	return 0;
}

static ssize_t q6call_write(struct file *file, const char __user *buf, size_t size, loff_t *pos)
{
	struct request *q;
	struct apr_pkt *p;
	ssize_t ret;
	size_t len = size - sizeof(*q);

	if (size < sizeof(*q) || size > 512 || len % 4)
		return -EINVAL;
	q = memdup_user(buf, size);
	if (IS_ERR(q))
		return PTR_ERR(q);
	p = kzalloc(APR_HDR_SIZE + len, GFP_KERNEL);
	mutex_lock(&lock);
	ret = !p ? -ENOMEM : q->service < 9 || q->service > 11 || !q->opcode ? -EINVAL : !services[q->service - 9] ? -ENODEV : 0;
	if (ret)
		goto out;
	p->hdr.hdr_field = APR_HDR_FIELD(APR_MSG_TYPE_SEQ_CMD, APR_HDR_LEN(APR_HDR_SIZE), APR_PKT_VER);
	p->hdr.pkt_size = APR_HDR_SIZE + len;
	p->hdr.dest_port = q->session;
	p->hdr.opcode = q->opcode;
	memcpy(p->payload, q->payload, len);
	answer[0] = answer[1] = ~0;
	WRITE_ONCE(expected, q->opcode);
	ret = apr_send_pkt(services[q->service - 9], p);
	if (ret >= 0)
		ret = wait_event_timeout(wait, !READ_ONCE(expected), HZ) ? size : -ETIMEDOUT;
	WRITE_ONCE(expected, 0);
out:
	mutex_unlock(&lock);
	kfree(p);
	kfree(q);
	return ret;
}

static ssize_t q6call_read(struct file *file, char __user *buf, size_t size, loff_t *pos)
{
	if (size < sizeof(answer))
		return -EINVAL;
	return copy_to_user(buf, answer, sizeof(answer)) ? -EFAULT : sizeof(answer);
}

static const struct file_operations fops = { .owner = THIS_MODULE, .write = q6call_write, .read = q6call_read };
static struct miscdevice misc = { .minor = MISC_DYNAMIC_MINOR, .name = "q6call", .fops = &fops, .mode = 0600 };

static int probe(struct apr_device *adev)
{
	int i = adev->svc_id - APR_SVC_ADSP_MVM;

	if (i < 0 || i > 2)
		return -EINVAL;
	mutex_lock(&lock);
	services[i] = adev;
	mutex_unlock(&lock);
	return 0;
}

static void remove(struct apr_device *adev)
{
	mutex_lock(&lock);
	services[adev->svc_id - APR_SVC_ADSP_MVM] = NULL;
	mutex_unlock(&lock);
}

static const struct of_device_id ids[] = { { .compatible = "cheip,q6call" }, {} };
MODULE_DEVICE_TABLE(of, ids);
static struct apr_driver driver = {
	.probe = probe, .remove = remove, .callback = callback, .driver = { .name = "q6call", .of_match_table = ids },
};

static int __init start(void)
{
	int ret = misc_register(&misc);

	if (ret)
		return ret;
	ret = apr_driver_register(&driver);
	if (ret)
		misc_deregister(&misc);
	return ret;
}

static void __exit stop(void)
{
	apr_driver_unregister(&driver);
	misc_deregister(&misc);
}
module_init(start);
module_exit(stop);
MODULE_DESCRIPTION("Call sound services of the sound chip");
MODULE_LICENSE("GPL");
