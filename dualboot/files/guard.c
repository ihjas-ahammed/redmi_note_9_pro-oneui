// guard SECONDS: the way back to One UI. Started first by init and keeps running next to Cheip OS.
// Restarts the phone when Power is held for 5 s, or after SECONDS unless Volume Up was held for 3 s before that
// or chips.start found that Cheip runs well (it makes /dev/usable). Power held works always.
// Also feeds the watchdog: if the kernel or this program dies, the phone restarts by itself 30 s later.
// A normal restart or power off gets 20 s (wifi-first.stop makes /dev/shutting-down), then the watchdog ends it too.
// guard held KEY: exits with 0 if the key is down now.
// Power held for about 7 s is a restart by the power chip, which needs no software at all.
#include <linux/input-event-codes.h>
#include <linux/watchdog.h>
#define EVIOCGKEY(len) _IOC(_IOC_READ, 'E', 0x18, len) // linux/input.h needs a full libc

static int inputs[32];

static void say(const char *text) {
	int fd = open("kmsg", O_WRONLY);
	if (fd >= 0) { write(fd, text, strlen(text)); close(fd); }
}

// asks for the key's state, so it works even if the shell takes the device for itself
static int held(int key) {
	unsigned char keys[KEY_MAX / 8 + 1];
	for (int i = 0; i < 32; i++) {
		memset(keys, 0, sizeof keys);
		if (inputs[i] >= 0 && ioctl(inputs[i], EVIOCGKEY(sizeof keys), keys) >= 0 && keys[key / 8] >> key % 8 & 1) return 1;
	}
	return 0;
}

static void find_inputs(void) {
	char name[] = "input/event00";
	for (int i = 0; i < 32; i++) {
		if (inputs[i] >= 0) continue;
		if (i < 10) { name[11] = '0' + i; name[12] = 0; } else { name[11] = '0' + i / 10; name[12] = '0' + i % 10; }
		inputs[i] = open(name, O_RDONLY | O_NONBLOCK);
	}
}

int main(int argc, char **argv) {
	int left = (argc > 1 ? atoi(argv[1]) : 600) * 4, power = 0, up = 0, down = 0, note, dog, limit = 30, soon = 5, sysrq = open("/proc/sysrq-trigger", O_WRONLY);
	int oom = open("/proc/self/oom_score_adj", O_WRONLY);
	write(oom, "-1000", 5); close(oom);
	chdir("/dev"); // stays valid after init moves /dev to the new root
	memset(inputs, -1, sizeof inputs);
	if (argc == 3) { find_inputs(); return !held(atoi(argv[2])); }
	dog = open("watchdog", O_WRONLY);
	if (dog >= 0) ioctl(dog, WDIOC_SETTIMEOUT, &limit);
	say(dog >= 0 ? "guard: watchdog on\n" : "guard: no watchdog\n");

	for (int tick = 0;; tick++) { // 4 a second
		if (tick % 4 == 0) { find_inputs(); if (dog >= 0) write(dog, "1", 1); }
		if (tick % 4 == 1) my_syscall3(__NR_syslog, 8, 0, 7); // plymouthd turns the kernel log off, turn it on again
		if (tick % 24 == 0) say("guard: alive\n"); // shows in the log when a freeze began
		power = held(KEY_POWER) ? power + 1 : 0;
		up = held(KEY_VOLUMEUP) ? up + 1 : 0;
		if (up == 12 && left) { left = 0; say("guard: staying\n"); }
		if (left && tick % 4 == 2 && (note = open("usable", O_RDONLY)) >= 0) { close(note); left = 0; say("guard: it runs, staying\n"); }
		if (down || (note = open("shutting-down", O_RDONLY)) >= 0) down++;
		if (power >= 20 || down > 80 || (left && --left == 0)) break;
		usleep(250000);
	}
	say(power >= 20 ? "guard: Power held, restarting\n" : "guard: time is up, restarting\n");
	if (dog >= 0) { ioctl(dog, WDIOC_SETTIMEOUT, &soon); write(dog, "1", 1); } // the restart below can hang
	write(sysrq, "s", 1); usleep(1200000); // saves data.img in the background, so it can't block this
	reboot(LINUX_REBOOT_CMD_RESTART);
	for (;;) sleep(60); // not reached; if the restart hangs, the watchdog does it
}
