// blocks pin FILE               One UI: tell f2fs never to move this (empty) file, before it is filled
// blocks map FILE               prints where the file lies on its partition, as device-mapper lines without the device
// blocks open NAME ro|rw DEV < MAP   makes a block device of exactly these blocks and prints its path
// It refuses anything unclear: holes, unwritten or encrypted parts, overlaps, a map that is not in whole 4 KB blocks.
#include <linux/fiemap.h>
#include <linux/dm-ioctl.h>
#define FS_IOC_FIEMAP _IOWR('f', 11, struct fiemap)
#define F2FS_IOC_SET_PIN_FILE _IOW(0xf5, 13, unsigned)
#define MAX 8192

static struct { unsigned long long at, from, len; } part[MAX]; // in 512-byte sectors: in the file, on the partition, length
static int parts;

static int die(const char *why) { fprintf(stderr, "blocks: %s (%d)\n", why, errno); return 1; }

static int check(unsigned long long total) {
	unsigned long long next = 0;
	for (int i = 0; i < parts; i++) {
		if (part[i].at != next || !part[i].len || part[i].at % 8 || part[i].from % 8 || part[i].len % 8 || !part[i].from) return 0;
		next += part[i].len;
		for (int j = 0; j < i; j++) if (part[i].from < part[j].from + part[j].len && part[j].from < part[i].from + part[i].len) return 0;
	}
	return parts && (!total || next == total);
}

static int map(int fd) {
	static char buf[sizeof(struct fiemap) + 256 * sizeof(struct fiemap_extent)];
	struct fiemap *f = (void *)buf;
	unsigned long long size = lseek(fd, 0, SEEK_END), at = 0;
	if (size % 4096) size += 4096 - size % 4096;
	while (at < size) {
		memset(buf, 0, sizeof buf);
		f->fm_start = at; f->fm_length = size - at; f->fm_extent_count = 256;
		if (ioctl(fd, FS_IOC_FIEMAP, f) < 0) return die("FIEMAP");
		if (!f->fm_mapped_extents) return die("a hole");
		for (unsigned i = 0; i < f->fm_mapped_extents; i++) {
			struct fiemap_extent *e = &f->fm_extents[i];
			if (e->fe_flags & ~(FIEMAP_EXTENT_LAST | FIEMAP_EXTENT_MERGED)) return die("an extent that is not plain");
			if (e->fe_logical != at) return die("a gap");
			if (parts && part[parts - 1].from + part[parts - 1].len == e->fe_physical >> 9) part[parts - 1].len += e->fe_length >> 9;
			else {
				if (parts == MAX) return die("too many pieces");
				part[parts].at = at >> 9; part[parts].from = e->fe_physical >> 9; part[parts++].len = e->fe_length >> 9;
			}
			at += e->fe_length;
		}
	}
	if (parts && at > size) part[parts - 1].len -= (at - size) >> 9;
	if (!check(size >> 9)) return die("the map makes no sense");
	for (int i = 0; i < parts; i++) printf("%llu %llu %llu\n", part[i].at, part[i].len, part[i].from);
	return 0;
}

static unsigned long long number(char **p) {
	unsigned long long n = 0;
	while (**p == ' ' || **p == '\n') (*p)++;
	while (**p >= '0' && **p <= '9') n = n * 10 + *(*p)++ - '0';
	return n;
}

static int minor_of(unsigned long long dev) { return (dev & 0xff) | (dev >> 12 & 0xfff00); }

static struct dm_ioctl *head(char *buf, const char *name, size_t size) {
	struct dm_ioctl *d = (void *)buf;
	memset(buf, 0, sizeof *d);
	d->version[0] = 4; d->data_size = size; d->data_start = sizeof *d;
	strlcpy(d->name, name, sizeof d->name);
	return d;
}

static int open_map(const char *name, int ro, const char *dev) {
	static char text[MAX * 48], buf[sizeof(struct dm_ioctl) + MAX * 128];
	struct dm_ioctl *d;
	struct stat st;
	ssize_t n, have = 0;
	char *p = text, *out = buf + sizeof *d;
	int ctl = open("/dev/mapper/control", O_RDWR);
	if (ctl < 0) return die("no device mapper");
	if (stat(dev, &st) || !S_ISBLK(st.st_mode)) return die("no such partition");
	while ((n = read(0, text + have, sizeof text - 1 - have)) > 0) have += n;
	for (;;) {
		while (*p == ' ' || *p == '\n') p++;
		if (!*p) break;
		if (parts == MAX) return die("too many pieces");
		part[parts].at = number(&p); part[parts].len = number(&p); part[parts++].from = number(&p);
	}
	if (!check(0)) return die("the map makes no sense");
	for (int i = 0; i < parts; i++) {
		struct dm_target_spec *t = (void *)out;
		char *arg = out + sizeof *t;
		memset(out, 0, 128);
		t->sector_start = part[i].at; t->length = part[i].len;
		strlcpy(t->target_type, "linear", sizeof t->target_type);
		strlcpy(arg, utoa(st.st_rdev >> 8 & 0xfff), 64); strlcat(arg, ":", 64); strlcat(arg, utoa(minor_of(st.st_rdev)), 64);
		strlcat(arg, " ", 64); strlcat(arg, u64toa(part[i].from), 64); n = strlen(arg) + 1;
		t->next = sizeof *t + (n + 7) / 8 * 8; out += t->next;
	}
	{ static char b[sizeof *d + 64]; d = head(b, name, sizeof b); if (ioctl(ctl, DM_DEV_CREATE, d) < 0) return die("create"); }
	d = head(buf, name, out - buf); d->target_count = parts; d->flags = ro ? DM_READONLY_FLAG : 0;
	if (ioctl(ctl, DM_TABLE_LOAD, d) < 0) return die("load");
	{ static char b[sizeof *d + 64]; d = head(b, name, sizeof b); d->flags = ro ? DM_READONLY_FLAG : 0; if (ioctl(ctl, DM_DEV_SUSPEND, d) < 0) return die("start"); }
	printf("/dev/dm-%d\n", minor_of(d->dev));
	return 0;
}

int main(int argc, char **argv) {
	unsigned pin = 1;
	int fd;
	if (argc == 5 && !strcmp(argv[1], "open")) return open_map(argv[2], !strcmp(argv[3], "ro"), argv[4]);
	if (argc != 3) return die("wrong use");
	if ((fd = open(argv[2], strcmp(argv[1], "pin") ? O_RDONLY : O_RDWR)) < 0) return die("cannot open the file");
	if (!strcmp(argv[1], "pin")) return ioctl(fd, F2FS_IOC_SET_PIN_FILE, &pin) < 0 ? die("pin") : 0;
	return map(fd);
}
