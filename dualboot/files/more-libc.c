// Functions of Android's C library that the engine (bionic_translation) lacks. Loaded before it with LD_PRELOAD.
#define _GNU_SOURCE
#include <pthread.h>
int bionic___register_atfork(void (*prepare)(void), void (*parent)(void), void (*child)(void), void *dso) { return pthread_atfork(prepare, parent, child); }
int __register_atfork(void (*prepare)(void), void (*parent)(void), void (*child)(void), void *dso) { return pthread_atfork(prepare, parent, child); }
