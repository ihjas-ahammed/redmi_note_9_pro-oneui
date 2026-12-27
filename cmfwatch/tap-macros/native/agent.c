// Loaded into the running reCMF by "am attach-agent" (it is a debuggable build, and its signing key is not at hand).
// It only opens this APK next to reCMF's own classes and starts WatchLink. Nothing on disk changes: when reCMF restarts it is gone.
#include <jni.h>

static int bad(JNIEnv *e) {
    if (!(*e)->ExceptionCheck(e)) return 0;
    (*e)->ExceptionDescribe(e);
    (*e)->ExceptionClear(e);
    return 1;
}

JNIEXPORT jint JNICALL Agent_OnAttach(JavaVM *vm, char *apk, void *reserved) {
    JNIEnv *e;
    if (!apk || (*vm)->GetEnv(vm, (void **) &e, JNI_VERSION_1_6) != JNI_OK) return 0;
    jclass at = (*e)->FindClass(e, "android/app/ActivityThread");
    if (bad(e)) return 0;
    jmethodID app = (*e)->GetStaticMethodID(e, at, "currentApplication", "()Landroid/app/Application;");
    if (bad(e)) return 0;
    jobject context = (*e)->CallStaticObjectMethod(e, at, app);
    if (bad(e) || !context) return 0;
    jclass cc = (*e)->FindClass(e, "android/content/Context");
    jobject parent = (*e)->CallObjectMethod(e, context, (*e)->GetMethodID(e, cc, "getClassLoader", "()Ljava/lang/ClassLoader;"));
    if (bad(e)) return 0;
    jclass pl = (*e)->FindClass(e, "dalvik/system/PathClassLoader");
    jobject loader = (*e)->NewObject(e, pl, (*e)->GetMethodID(e, pl, "<init>", "(Ljava/lang/String;Ljava/lang/ClassLoader;)V"),
            (*e)->NewStringUTF(e, apk), parent);
    if (bad(e)) return 0;
    jclass cl = (*e)->FindClass(e, "java/lang/ClassLoader");
    jclass link = (jclass) (*e)->CallObjectMethod(e, loader,
            (*e)->GetMethodID(e, cl, "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;"), (*e)->NewStringUTF(e, "dev.local.macros.WatchLink"));
    if (bad(e) || !link) return 0;
    jmethodID start = (*e)->GetStaticMethodID(e, link, "start", "(Landroid/content/Context;)V");
    if (bad(e)) return 0;
    (*e)->CallStaticVoidMethod(e, link, start, context);
    bad(e);
    return 0;
}
