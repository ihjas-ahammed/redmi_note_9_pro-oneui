// cores: finds out when a CPU core dies. One small process on each core says "here" 4 times a second. If a core is silent
// for 6 s, another one writes it to the kernel log and crashes the kernel on purpose: the log then also gets the last
// things each core did (ftrace_dump_on_oops), and the phone restarts to One UI, where /sys/fs/pstore shows it.
#include <linux/sched.h>
#define SILENT 6000

static long now(void) { struct timespec t; my_syscall2(__NR_clock_gettime, 1 /* since the start */, &t); return t.tv_sec * 1000 + t.tv_nsec / 1000000; }

static void say(int core, const char *text) {
	char line[80] = "<2>cores: 0 ";
	int fd = open("kmsg", O_WRONLY);
	line[10] = '0' + core;
	strcpy(line + 12, text);
	if (fd >= 0) { write(fd, line, strlen(line)); close(fd); }
}

int main(void) {
	volatile long *seen = mmap(0, 4096, PROT_READ | PROT_WRITE, MAP_SHARED | MAP_ANONYMOUS, -1, 0);
	int crash = open("/proc/sysrq-trigger", O_WRONLY), prio = 50, me;
	chdir("/dev"); // stays valid after init moves /dev to the new root
	for (me = 0; me < 7; me++) if (fork() == 0) break; // the parent is core 7
	unsigned long mask = 1UL << me;
	if (my_syscall3(__NR_sched_setaffinity, 0, sizeof mask, &mask) < 0) return 0; // no such core (QEMU)
	my_syscall3(__NR_sched_setscheduler, 0, 1 /* SCHED_FIFO */, &prio);
	say(me, "watched\n");
	for (;;) {
		long t = now(), old = seen[me];
		seen[me] = t;
		// if this core was itself late, it judges nobody
		for (int c = 0; c < 8 && old && t - old < 1000; c++)
			if (seen[c] && t - seen[c] > SILENT && t - seen[c] < SILENT + 2000) { say(c, "stopped 6 s ago\n"); write(crash, "c", 1); }
		usleep(250000);
	}
}
