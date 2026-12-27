.class public final Ldev/local/hotspot/Dark;
.super Ljava/lang/Object;
.source "Dark.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Ldev/local/hotspot/Dark$Session;
    }
.end annotation


# static fields
.field static final DIR:Ljava/lang/String; = "/data/local/tmp/"

.field static final PID:Ljava/io/File;

.field private static ctx:Landroid/content/Context;

.field private static powerMode:Ljava/lang/reflect/Method;

.field private static token:Ljava/lang/Object;


# direct methods
.method static constructor <clinit>()V
    .locals 2

    .line 21
    new-instance v0, Ljava/io/File;

    const-string v1, "/data/local/tmp/dark.pid"

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    sput-object v0, Ldev/local/hotspot/Dark;->PID:Ljava/io/File;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    .line 19
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static begin(Landroid/content/Context;Z)Ldev/local/hotspot/Dark$Session;
    .locals 3

    .line 46
    const-class v0, Landroid/os/PowerManager;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/PowerManager;

    invoke-virtual {v0}, Landroid/os/PowerManager;->isInteractive()Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 p0, 0x0

    return-object p0

    .line 47
    :cond_0
    new-instance v0, Ldev/local/hotspot/Dark$Session;

    invoke-direct {v0}, Ldev/local/hotspot/Dark$Session;-><init>()V

    .line 48
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationInfo()Landroid/content/pm/ApplicationInfo;

    move-result-object p0

    iget-object p0, p0, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    .line 49
    new-instance v1, Ljava/lang/Thread;

    new-instance v2, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;

    invoke-direct {v2, p0, v0, p1}, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;-><init>(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Z)V

    invoke-direct {v1, v2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 55
    invoke-virtual {v1}, Ljava/lang/Thread;->start()V

    .line 56
    if-eqz p1, :cond_1

    const-string p0, "ui"

    goto :goto_0

    :cond_1
    const-string p0, "noui"

    :goto_0
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "dark: screen was off, "

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string p1, "Hotspot123"

    invoke-static {p1, p0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 57
    return-object v0
.end method

.method static busy()Z
    .locals 7

    .line 109
    new-instance v0, Ljava/io/File;

    const-string v1, "/data/data/dev.local.macros/files/"

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->list()[Ljava/lang/String;

    move-result-object v0

    .line 111
    const/4 v1, 0x0

    const/4 v2, 0x1

    if-eqz v0, :cond_1

    array-length v3, v0

    move v4, v1

    :goto_0
    if-ge v4, v3, :cond_1

    aget-object v5, v0, v4

    .line 112
    const-string v6, "macro-(note-)?[0-9a-f-]{36}"

    invoke-virtual {v5, v6}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_0

    return v2

    .line 111
    :cond_0
    add-int/lit8 v4, v4, 0x1

    goto :goto_0

    .line 113
    :cond_1
    new-instance v0, Ljava/io/File;

    const-string v3, "/data/data/dev.local.watchrecorder/files/"

    invoke-direct {v0, v3}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->list()[Ljava/lang/String;

    move-result-object v0

    .line 114
    if-eqz v0, :cond_3

    array-length v3, v0

    :goto_1
    if-ge v1, v3, :cond_3

    aget-object v4, v0, v1

    const-string v5, "[0-9a-f-]{36}"

    invoke-virtual {v4, v5}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_2

    return v2

    :cond_2
    add-int/lit8 v1, v1, 0x1

    goto :goto_1

    .line 115
    :cond_3
    const-string v0, "for p in $(pidof app_process app_process64); do tr \'\\0\' \' \' </proc/$p/cmdline; echo; done | grep \'dev.local.macros.Root\'"

    invoke-static {v0}, Ldev/local/hotspot/Dark;->sh(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    xor-int/2addr v0, v2

    return v0
.end method

.method static synthetic lambda$begin$0(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Z)V
    .locals 2

    .line 51
    :try_start_0
    iget-object p1, p1, Ldev/local/hotspot/Dark$Session;->id:Ljava/lang/String;

    .line 52
    if-eqz p2, :cond_0

    const-string p2, "ui"

    goto :goto_0

    :cond_0
    const-string p2, "noui"

    :goto_0
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "CLASSPATH="

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, " setsid nohup sh -c 'app_process /system/bin dev.local.hotspot.Dark "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, " "

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, " & p=$!; B=/sys/class/backlight/panel0-backlight/bl_power; i=0; while [ -d /proc/$p ] && [ $i -lt 200 ]; do read v <$B; [ $v = 4 ] || echo 4 >$B; i=$((i+1)); sleep 0.01; done; wait $p; case $(dumpsys power | grep -m1 mWakefulness=) in *Awake*) echo 0 >$B;; esac' >/data/local/tmp/dark.log 2>&1 </dev/null & sleep 0.4"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 51
    const/16 p1, 0x1f40

    invoke-static {p0, p1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 54
    goto :goto_1

    :catch_0
    move-exception p0

    invoke-static {p0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string p2, "dark start: "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string p1, "Hotspot123"

    invoke-static {p1, p0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 55
    :goto_1
    return-void
.end method

.method static log(Ljava/lang/String;)V
    .locals 4

    .line 66
    sget-object v0, Ljava/lang/System;->out:Ljava/io/PrintStream;

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v1

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, " "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V

    sget-object p0, Ljava/lang/System;->out:Ljava/io/PrintStream;

    invoke-virtual {p0}, Ljava/io/PrintStream;->flush()V

    return-void
.end method

.method public static main([Ljava/lang/String;)V
    .locals 34
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 119
    move-object/from16 v0, p0

    array-length v1, v0

    const/4 v2, 0x0

    const-string v3, "systemMain"

    const-string v4, "getSystemContext"

    const-string v5, "android.app.ActivityThread"

    const/4 v6, 0x0

    const/4 v7, 0x1

    if-ne v1, v7, :cond_0

    aget-object v1, v0, v6

    const-string v8, "probe"

    invoke-virtual {v1, v8}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_0

    .line 120
    invoke-static {}, Landroid/os/Looper;->prepareMainLooper()V

    .line 121
    invoke-static {v5}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1

    .line 122
    new-array v8, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v4, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v8

    new-array v9, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v3, v9}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v9, v6, [Ljava/lang/Object;

    invoke-virtual {v1, v2, v9}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    new-array v9, v6, [Ljava/lang/Object;

    invoke-virtual {v8, v1, v9}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/content/Context;

    sput-object v1, Ldev/local/hotspot/Dark;->ctx:Landroid/content/Context;

    .line 123
    sget-object v1, Ldev/local/hotspot/Dark;->ctx:Landroid/content/Context;

    const-class v8, Landroid/os/PowerManager;

    invoke-virtual {v1, v8}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/PowerManager;

    .line 124
    invoke-virtual {v1}, Landroid/os/PowerManager;->isInteractive()Z

    move-result v8

    invoke-static {v1}, Ldev/local/hotspot/Dark;->wakeReason(Landroid/os/PowerManager;)I

    move-result v1

    sget-object v9, Ldev/local/hotspot/Dark;->ctx:Landroid/content/Context;

    const-class v10, Landroid/hardware/display/DisplayManager;

    .line 125
    invoke-virtual {v9, v10}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v9

    check-cast v9, Landroid/hardware/display/DisplayManager;

    invoke-virtual {v9, v6}, Landroid/hardware/display/DisplayManager;->getDisplay(I)Landroid/view/Display;

    move-result-object v9

    invoke-virtual {v9}, Landroid/view/Display;->getState()I

    move-result v9

    invoke-static {}, Ldev/local/hotspot/Dark;->busy()Z

    move-result v10

    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11}, Ljava/lang/StringBuilder;-><init>()V

    const-string v12, "interactive="

    invoke-virtual {v11, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-virtual {v11, v8}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v8

    const-string v11, " wakeReason="

    invoke-virtual {v8, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v8

    invoke-virtual {v8, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v8, " displayState="

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v8, " busy="

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v10}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 124
    invoke-static {v1}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    .line 126
    invoke-static {v6}, Ljava/lang/System;->exit(I)V

    .line 128
    :cond_0
    aget-object v1, v0, v6

    .line 129
    aget-object v0, v0, v7

    const-string v8, "ui"

    invoke-virtual {v0, v8}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    .line 132
    :try_start_0
    new-instance v0, Ljava/lang/String;

    sget-object v10, Ldev/local/hotspot/Dark;->PID:Ljava/io/File;

    invoke-virtual {v10}, Ljava/io/File;->toPath()Ljava/nio/file/Path;

    move-result-object v10

    invoke-static {v10}, Ljava/nio/file/Files;->readAllBytes(Ljava/nio/file/Path;)[B

    move-result-object v10

    invoke-direct {v0, v10}, Ljava/lang/String;-><init>([B)V

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 133
    const-string v10, "[0-9]+"

    invoke-virtual {v0, v10}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v10

    if-eqz v10, :cond_1

    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "kill -9 "

    invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v10

    invoke-virtual {v10, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Dark;->sh(Ljava/lang/String;)Ljava/lang/String;
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    .line 134
    :catch_0
    move-exception v0

    :cond_1
    :goto_0
    nop

    .line 135
    new-instance v10, Ljava/io/FileWriter;

    sget-object v0, Ldev/local/hotspot/Dark;->PID:Ljava/io/File;

    invoke-direct {v10, v0}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V

    :try_start_1
    invoke-static {}, Landroid/os/Process;->myPid()I

    move-result v0

    invoke-static {v0}, Ljava/lang/Integer;->toString(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v10, v0}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    invoke-virtual {v10}, Ljava/io/FileWriter;->close()V

    .line 136
    new-instance v10, Ljava/io/File;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "/data/local/tmp/dark-"

    invoke-virtual {v0, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v12, ".release"

    invoke-virtual {v0, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v10, v0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    new-instance v12, Ljava/io/File;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v13, ".abort"

    invoke-virtual {v0, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v12, v0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 137
    new-instance v13, Ljava/io/File;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v11, ".background"

    invoke-virtual {v0, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v13, v0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 138
    if-eqz v9, :cond_2

    goto :goto_1

    :cond_2
    const-string v8, "noui"

    :goto_1
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "start "

    invoke-virtual {v0, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, " "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    .line 140
    invoke-static {}, Landroid/os/Looper;->prepareMainLooper()V

    .line 141
    invoke-static {v5}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    .line 142
    new-array v1, v6, [Ljava/lang/Class;

    invoke-virtual {v0, v4, v1}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v4, v6, [Ljava/lang/Class;

    invoke-virtual {v0, v3, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    new-array v3, v6, [Ljava/lang/Object;

    invoke-virtual {v0, v2, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    new-array v2, v6, [Ljava/lang/Object;

    invoke-virtual {v1, v0, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/content/Context;

    sput-object v0, Ldev/local/hotspot/Dark;->ctx:Landroid/content/Context;

    .line 143
    sget-object v0, Ldev/local/hotspot/Dark;->ctx:Landroid/content/Context;

    const-class v1, Landroid/os/PowerManager;

    invoke-virtual {v0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/PowerManager;

    .line 144
    sget-object v1, Ldev/local/hotspot/Dark;->ctx:Landroid/content/Context;

    const-class v2, Landroid/hardware/display/DisplayManager;

    invoke-virtual {v1, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/hardware/display/DisplayManager;

    invoke-virtual {v1, v6}, Landroid/hardware/display/DisplayManager;->getDisplay(I)Landroid/view/Display;

    move-result-object v1

    .line 146
    nop

    .line 147
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    const-wide/32 v4, 0x6ddd00

    add-long/2addr v2, v4

    .line 148
    const-wide/16 v4, -0x1

    move/from16 v16, v6

    move/from16 v17, v16

    move/from16 v18, v17

    move v11, v9

    const-wide/16 v19, 0x0

    move-wide v8, v4

    .line 150
    :goto_2
    :try_start_2
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v21
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    cmp-long v21, v21, v2

    const-string v22, "input keyevent KEYCODE_SLEEP"

    move/from16 v23, v6

    const-string v7, "done"

    const-wide/16 v24, 0x0

    const-string v14, "timeout"

    if-gez v21, :cond_11

    .line 151
    :try_start_3
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v26

    .line 152
    invoke-virtual {v0}, Landroid/os/PowerManager;->isInteractive()Z

    move-result v15

    .line 153
    invoke-virtual {v12}, Ljava/io/File;->exists()Z

    move-result v21

    if-eqz v21, :cond_3

    const-string v1, "abort (real call)"

    move-object/from16 v16, v0

    goto/16 :goto_7

    .line 154
    :cond_3
    const-wide/16 v28, 0x9c4

    if-eqz v15, :cond_6

    if-nez v16, :cond_6

    .line 155
    invoke-static {v0}, Ldev/local/hotspot/Dark;->wakeReason(Landroid/os/PowerManager;)I

    move-result v6

    .line 156
    invoke-static {v6}, Ldev/local/hotspot/Dark;->userWake(I)Z

    move-result v21

    if-eqz v21, :cond_4

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "user wake (reason "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, ")"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    move-object/from16 v16, v0

    goto/16 :goto_7

    .line 157
    :cond_4
    nop

    .line 158
    cmp-long v6, v4, v24

    if-lez v6, :cond_5

    sub-long v30, v26, v4

    cmp-long v6, v30, v28

    if-gez v6, :cond_5

    const-string v6, "re-woken right after sleep: stay awake, panel off"

    invoke-static {v6}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    move/from16 v17, v23

    const/16 v18, 0x1

    goto :goto_3

    .line 160
    :cond_5
    move/from16 v17, v23

    :cond_6
    :goto_3
    if-nez v15, :cond_8

    if-eqz v16, :cond_8

    cmp-long v6, v4, v24

    if-ltz v6, :cond_7

    sub-long v30, v26, v4

    const-wide/16 v32, 0xbb8

    cmp-long v6, v30, v32

    if-lez v6, :cond_8

    :cond_7
    const-string v1, "user or timeout sleep"

    move-object/from16 v16, v0

    goto/16 :goto_7

    .line 161
    :cond_8
    if-eqz v15, :cond_a

    if-nez v17, :cond_a

    invoke-virtual {v1}, Landroid/view/Display;->getState()I

    move-result v6

    move-object/from16 v16, v0

    const/4 v0, 0x2

    if-ne v6, v0, :cond_b

    .line 162
    const-wide/16 v30, 0x28

    invoke-static/range {v30 .. v31}, Ljava/lang/Thread;->sleep(J)V

    .line 163
    invoke-static/range {v23 .. v23}, Ldev/local/hotspot/Dark;->panel(I)V

    .line 164
    nop

    .line 165
    const-string v0, "panel off"

    invoke-static {v0}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    .line 166
    if-nez v11, :cond_9

    if-nez v18, :cond_9

    invoke-static/range {v22 .. v22}, Ldev/local/hotspot/Dark;->sh(Ljava/lang/String;)Ljava/lang/String;

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v4

    const-string v0, "sleep (no UI needed)"

    invoke-static {v0}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    const/16 v17, 0x1

    goto :goto_4

    .line 168
    :cond_9
    const/16 v17, 0x1

    goto :goto_4

    .line 161
    :cond_a
    move-object/from16 v16, v0

    .line 168
    :cond_b
    :goto_4
    invoke-virtual {v13}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_c

    cmp-long v0, v8, v24

    if-gez v0, :cond_c

    const-string v0, "background recording"

    invoke-static {v0}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    move/from16 v11, v23

    move-wide/from16 v8, v26

    .line 169
    :cond_c
    invoke-virtual {v10}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_d

    cmp-long v0, v8, v24

    if-gez v0, :cond_d

    const-string v0, "released"

    invoke-static {v0}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    move-wide/from16 v8, v26

    .line 171
    :cond_d
    cmp-long v0, v8, v24

    if-lez v0, :cond_10

    sub-long v30, v26, v8

    cmp-long v0, v30, v28

    if-lez v0, :cond_10

    cmp-long v0, v26, v19

    if-ltz v0, :cond_10

    .line 172
    if-eqz v11, :cond_f

    invoke-static {}, Ldev/local/hotspot/Dark;->busy()Z

    move-result v0

    if-nez v0, :cond_e

    goto :goto_5

    .line 173
    :cond_e
    const-wide/16 v6, 0x1f4

    add-long v19, v26, v6

    goto :goto_6

    .line 172
    :cond_f
    :goto_5
    move-object v1, v7

    goto :goto_7

    .line 175
    :cond_10
    :goto_6
    nop

    .line 176
    const-wide/16 v6, 0x19

    invoke-static {v6, v7}, Ljava/lang/Thread;->sleep(J)V

    .line 177
    move-object/from16 v0, v16

    move/from16 v6, v23

    const/4 v7, 0x1

    move/from16 v16, v15

    goto/16 :goto_2

    .line 150
    :cond_11
    move-object/from16 v16, v0

    move-object v1, v14

    .line 178
    :goto_7
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "end: "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Dark;->log(Ljava/lang/String;)V

    .line 179
    invoke-virtual {v1, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_13

    invoke-virtual {v1, v14}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_12

    goto :goto_8

    .line 181
    :cond_12
    invoke-virtual/range {v16 .. v16}, Landroid/os/PowerManager;->isInteractive()Z

    move-result v0

    if-eqz v0, :cond_14

    if-eqz v17, :cond_14

    const/4 v0, 0x2

    invoke-static {v0}, Ldev/local/hotspot/Dark;->panel(I)V

    goto :goto_9

    .line 180
    :cond_13
    :goto_8
    invoke-virtual/range {v16 .. v16}, Landroid/os/PowerManager;->isInteractive()Z

    move-result v0

    if-eqz v0, :cond_14

    invoke-static/range {v22 .. v22}, Ldev/local/hotspot/Dark;->sh(Ljava/lang/String;)Ljava/lang/String;

    const-wide/16 v0, 0x190

    invoke-static {v0, v1}, Ljava/lang/Thread;->sleep(J)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    .line 183
    :cond_14
    :goto_9
    invoke-virtual {v13}, Ljava/io/File;->delete()Z

    .line 184
    invoke-virtual {v10}, Ljava/io/File;->delete()Z

    .line 185
    invoke-virtual {v12}, Ljava/io/File;->delete()Z

    .line 186
    sget-object v0, Ldev/local/hotspot/Dark;->PID:Ljava/io/File;

    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    .line 187
    nop

    .line 188
    invoke-static/range {v23 .. v23}, Ljava/lang/System;->exit(I)V

    .line 189
    return-void

    .line 183
    :catchall_0
    move-exception v0

    invoke-virtual {v13}, Ljava/io/File;->delete()Z

    .line 184
    invoke-virtual {v10}, Ljava/io/File;->delete()Z

    .line 185
    invoke-virtual {v12}, Ljava/io/File;->delete()Z

    .line 186
    sget-object v1, Ldev/local/hotspot/Dark;->PID:Ljava/io/File;

    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    .line 187
    throw v0

    .line 135
    :catchall_1
    move-exception v0

    move-object v1, v0

    :try_start_4
    invoke-virtual {v10}, Ljava/io/FileWriter;->close()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_2

    goto :goto_a

    :catchall_2
    move-exception v0

    invoke-virtual {v1, v0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :goto_a
    throw v1
.end method

.method static panel(I)V
    .locals 12
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 79
    sget-object v0, Ldev/local/hotspot/Dark;->token:Ljava/lang/Object;

    const/4 v1, 0x0

    if-nez v0, :cond_0

    .line 80
    const-string v0, "android.view.SurfaceControl"

    invoke-static {v0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v2

    .line 82
    const/4 v3, 0x0

    :try_start_0
    const-string v0, "getInternalDisplayToken"

    new-array v4, v3, [Ljava/lang/Class;

    invoke-virtual {v2, v0, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    new-array v4, v3, [Ljava/lang/Object;

    invoke-virtual {v0, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/Dark;->token:Ljava/lang/Object;
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 94
    goto/16 :goto_0

    .line 83
    :catch_0
    move-exception v0

    .line 84
    const-string v0, "com.android.internal.os.ClassLoaderFactory"

    invoke-static {v0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    const-class v4, Ljava/lang/String;

    const-class v5, Ljava/lang/String;

    const-class v6, Ljava/lang/String;

    const-class v7, Ljava/lang/ClassLoader;

    sget-object v8, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    sget-object v9, Ljava/lang/Boolean;->TYPE:Ljava/lang/Class;

    const-class v10, Ljava/lang/String;

    filled-new-array/range {v4 .. v10}, [Ljava/lang/Class;

    move-result-object v4

    .line 85
    const-string v5, "createClassLoader"

    invoke-virtual {v0, v5, v4}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    .line 87
    invoke-static {}, Ljava/lang/ClassLoader;->getSystemClassLoader()Ljava/lang/ClassLoader;

    move-result-object v7

    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v8

    const/4 v11, 0x1

    invoke-static {v11}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v9

    const/4 v10, 0x0

    const-string v4, "/system/framework/services.jar"

    const/4 v5, 0x0

    const/4 v6, 0x0

    filled-new-array/range {v4 .. v10}, [Ljava/lang/Object;

    move-result-object v4

    invoke-virtual {v0, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/ClassLoader;

    .line 88
    const-string v4, "com.android.server.display.DisplayControl"

    invoke-virtual {v0, v4}, Ljava/lang/ClassLoader;->loadClass(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    .line 89
    const-class v4, Ljava/lang/Runtime;

    const-class v5, Ljava/lang/Class;

    const-class v6, Ljava/lang/String;

    filled-new-array {v5, v6}, [Ljava/lang/Class;

    move-result-object v5

    const-string v6, "loadLibrary0"

    invoke-virtual {v4, v6, v5}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v4

    .line 90
    invoke-virtual {v4, v11}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 91
    invoke-static {}, Ljava/lang/Runtime;->getRuntime()Ljava/lang/Runtime;

    move-result-object v5

    const-string v6, "android_servers"

    filled-new-array {v0, v6}, [Ljava/lang/Object;

    move-result-object v6

    invoke-virtual {v4, v5, v6}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 92
    const-string v4, "getPhysicalDisplayIds"

    new-array v5, v3, [Ljava/lang/Class;

    invoke-virtual {v0, v4, v5}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v4

    new-array v5, v3, [Ljava/lang/Object;

    invoke-virtual {v4, v1, v5}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, [J

    .line 93
    sget-object v5, Ljava/lang/Long;->TYPE:Ljava/lang/Class;

    filled-new-array {v5}, [Ljava/lang/Class;

    move-result-object v5

    const-string v6, "getPhysicalDisplayToken"

    invoke-virtual {v0, v6, v5}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    aget-wide v3, v4, v3

    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    filled-new-array {v3}, [Ljava/lang/Object;

    move-result-object v3

    invoke-virtual {v0, v1, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/Dark;->token:Ljava/lang/Object;

    .line 95
    :goto_0
    const-class v0, Landroid/os/IBinder;

    sget-object v3, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    filled-new-array {v0, v3}, [Ljava/lang/Class;

    move-result-object v0

    const-string v3, "setDisplayPowerMode"

    invoke-virtual {v2, v3, v0}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/Dark;->powerMode:Ljava/lang/reflect/Method;

    .line 97
    :cond_0
    sget-object v0, Ldev/local/hotspot/Dark;->powerMode:Ljava/lang/reflect/Method;

    sget-object v2, Ldev/local/hotspot/Dark;->token:Ljava/lang/Object;

    invoke-static {p0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    filled-new-array {v2, p0}, [Ljava/lang/Object;

    move-result-object p0

    invoke-virtual {v0, v1, p0}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 98
    return-void
.end method

.method static sh(Ljava/lang/String;)Ljava/lang/String;
    .locals 3

    .line 70
    :try_start_0
    new-instance v0, Ljava/lang/ProcessBuilder;

    const-string v1, "sh"

    const-string v2, "-c"

    filled-new-array {v1, v2, p0}, [Ljava/lang/String;

    move-result-object p0

    invoke-direct {v0, p0}, Ljava/lang/ProcessBuilder;-><init>([Ljava/lang/String;)V

    const/4 p0, 0x1

    invoke-virtual {v0, p0}, Ljava/lang/ProcessBuilder;->redirectErrorStream(Z)Ljava/lang/ProcessBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/ProcessBuilder;->start()Ljava/lang/Process;

    move-result-object p0

    .line 71
    new-instance v0, Ljava/lang/String;

    invoke-virtual {p0}, Ljava/lang/Process;->getInputStream()Ljava/io/InputStream;

    move-result-object v1

    invoke-virtual {v1}, Ljava/io/InputStream;->readAllBytes()[B

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/lang/String;-><init>([B)V

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 72
    invoke-virtual {p0}, Ljava/lang/Process;->waitFor()I
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 73
    return-object v0

    .line 74
    :catch_0
    move-exception p0

    const-string p0, ""

    return-object p0
.end method

.method static userWake(I)Z
    .locals 1

    .line 25
    if-lez p0, :cond_0

    const/4 v0, 0x2

    if-eq p0, v0, :cond_0

    const/4 v0, 0x6

    if-eq p0, v0, :cond_0

    const/16 v0, 0x13

    if-eq p0, v0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method static wakeReason(Landroid/os/PowerManager;)I
    .locals 1

    .line 102
    const-string p0, "dumpsys power | grep -m1 \'mLastWakeUpReason:\'"

    invoke-static {p0}, Ldev/local/hotspot/Dark;->sh(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 103
    const-string v0, "mLastWakeUpReason: *([0-9]+)"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 104
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    invoke-virtual {p0, v0}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    goto :goto_0

    :cond_0
    const/4 p0, -0x1

    :goto_0
    return p0
.end method
