.class public final Ldev/local/macros/ProfileReset;
.super Ljava/lang/Object;
.source "ProfileReset.java"

# interfaces
.implements Landroid/bluetooth/BluetoothProfile$ServiceListener;


# static fields
.field private static final FILES:Ljava/lang/String; = "/data/data/dev.local.watchrecorder/files/"


# instance fields
.field private volatile headset:Landroid/bluetooth/BluetoothHeadset;

.field private final ready:Ljava/util/concurrent/CountDownLatch;


# direct methods
.method public constructor <init>()V
    .locals 2

    .line 16
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 18
    new-instance v0, Ljava/util/concurrent/CountDownLatch;

    const/4 v1, 0x1

    invoke-direct {v0, v1}, Ljava/util/concurrent/CountDownLatch;-><init>(I)V

    iput-object v0, p0, Ldev/local/macros/ProfileReset;->ready:Ljava/util/concurrent/CountDownLatch;

    return-void
.end method

.method public static command(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 39
    invoke-static {p1}, Ldev/local/macros/ProfileReset;->flag(Ljava/lang/String;)Ljava/io/File;

    .line 40
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "CLASSPATH="

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, " setsid nohup app_process /system/bin dev.local.macros.ProfileReset "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, " >/data/local/tmp/tm-profile-reset.log 2>&1 </dev/null & sleep 0.25"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static flag(Ljava/lang/String;)Ljava/io/File;
    .locals 2

    .line 28
    const-string v0, "music-"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_4

    const-string v0, "slides-"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_2

    .line 32
    :cond_0
    const-string v0, "macro-"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    .line 33
    const-string v1, "macro-note-"

    invoke-virtual {p0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_1

    const/16 v1, 0xb

    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    .line 34
    :cond_1
    if-eqz v0, :cond_2

    const/4 v1, 0x6

    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_2
    move-object v1, p0

    .line 33
    :goto_0
    invoke-static {v1}, Ljava/util/UUID;->fromString(Ljava/lang/String;)Ljava/util/UUID;

    .line 35
    new-instance v1, Ljava/io/File;

    if-eqz v0, :cond_3

    const-string v0, "/data/data/dev.local.macros/files/"

    goto :goto_1

    :cond_3
    const-string v0, "/data/data/dev.local.watchrecorder/files/"

    :goto_1
    invoke-direct {v1, v0, p0}, Ljava/io/File;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v1

    .line 29
    :cond_4
    :goto_2
    const/16 v0, 0x2d

    invoke-virtual {p0, v0}, Ljava/lang/String;->indexOf(I)I

    move-result v0

    add-int/lit8 v0, v0, 0x1

    invoke-virtual {p0, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Ljava/util/UUID;->fromString(Ljava/lang/String;)Ljava/util/UUID;

    .line 30
    new-instance v0, Ljava/io/File;

    const-string v1, "/data/data/dev.local.hotspot/files/"

    invoke-direct {v0, v1, p0}, Ljava/io/File;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0
.end method

.method private idle(Landroid/content/Context;)Z
    .locals 3

    .line 46
    const-class v0, Landroid/telecom/TelecomManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/telecom/TelecomManager;

    .line 47
    invoke-virtual {v0}, Landroid/telecom/TelecomManager;->isInCall()Z

    move-result v0

    const/4 v1, 0x0

    if-nez v0, :cond_3

    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    invoke-virtual {v0}, Landroid/media/AudioManager;->getMode()I

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_0

    .line 48
    :cond_0
    const-class v0, Landroid/telephony/TelephonyManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/telephony/TelephonyManager;

    .line 49
    const-class v2, Landroid/telephony/SubscriptionManager;

    invoke-virtual {p1, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/telephony/SubscriptionManager;

    invoke-virtual {p1}, Landroid/telephony/SubscriptionManager;->getActiveSubscriptionInfoList()Ljava/util/List;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :cond_1
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_2

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/telephony/SubscriptionInfo;

    .line 50
    invoke-virtual {v2}, Landroid/telephony/SubscriptionInfo;->getSubscriptionId()I

    move-result v2

    invoke-virtual {v0, v2}, Landroid/telephony/TelephonyManager;->createForSubscriptionId(I)Landroid/telephony/TelephonyManager;

    move-result-object v2

    invoke-virtual {v2}, Landroid/telephony/TelephonyManager;->getCallStateForSubscription()I

    move-result v2

    if-eqz v2, :cond_1

    return v1

    .line 51
    :cond_2
    const/4 p1, 0x1

    return p1

    .line 47
    :cond_3
    :goto_0
    return v1
.end method

.method static synthetic lambda$main$0(Landroid/content/Context;)V
    .locals 2

    .line 92
    const/4 v0, 0x0

    :try_start_0
    new-instance v1, Ldev/local/macros/ProfileReset;

    invoke-direct {v1}, Ldev/local/macros/ProfileReset;-><init>()V

    invoke-direct {v1, p0}, Ldev/local/macros/ProfileReset;->reset(Landroid/content/Context;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    .line 94
    :catchall_0
    move-exception p0

    goto :goto_1

    .line 93
    :catch_0
    move-exception p0

    :try_start_1
    invoke-virtual {p0}, Ljava/lang/Exception;->printStackTrace()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 94
    :goto_0
    invoke-static {v0}, Ljava/lang/System;->exit(I)V

    .line 95
    return-void

    .line 94
    :goto_1
    invoke-static {v0}, Ljava/lang/System;->exit(I)V

    throw p0
.end method

.method public static main([Ljava/lang/String;)V
    .locals 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 83
    const/4 v0, 0x0

    aget-object p0, p0, v0

    invoke-static {p0}, Ldev/local/macros/ProfileReset;->flag(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    .line 84
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    const-wide/32 v2, 0x5268310

    add-long/2addr v0, v2

    .line 85
    :goto_0
    invoke-virtual {p0}, Ljava/io/File;->exists()Z

    move-result v2

    if-eqz v2, :cond_1

    .line 86
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    cmp-long v2, v2, v0

    if-lez v2, :cond_0

    return-void

    .line 87
    :cond_0
    const-wide/16 v2, 0x12c

    invoke-static {v2, v3}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_0

    .line 89
    :cond_1
    const-wide/16 v0, 0x44c

    invoke-static {v0, v1}, Ljava/lang/Thread;->sleep(J)V

    .line 90
    invoke-static {}, Ldev/local/macros/ReplayPower;->context()Landroid/content/Context;

    move-result-object p0

    .line 91
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Ldev/local/macros/ProfileReset$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0}, Ldev/local/macros/ProfileReset$$ExternalSyntheticLambda0;-><init>(Landroid/content/Context;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 95
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 96
    invoke-static {}, Landroid/os/Looper;->loop()V

    .line 97
    return-void
.end method

.method private reset(Landroid/content/Context;)V
    .locals 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 55
    const-class v0, Landroid/bluetooth/BluetoothManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/bluetooth/BluetoothManager;

    invoke-virtual {v0}, Landroid/bluetooth/BluetoothManager;->getAdapter()Landroid/bluetooth/BluetoothAdapter;

    move-result-object v0

    .line 56
    const/4 v1, 0x1

    invoke-virtual {v0, p1, p0, v1}, Landroid/bluetooth/BluetoothAdapter;->getProfileProxy(Landroid/content/Context;Landroid/bluetooth/BluetoothProfile$ServiceListener;I)Z

    move-result v2

    if-eqz v2, :cond_c

    iget-object v2, p0, Ldev/local/macros/ProfileReset;->ready:Ljava/util/concurrent/CountDownLatch;

    const-wide/16 v3, 0x4

    sget-object v5, Ljava/util/concurrent/TimeUnit;->SECONDS:Ljava/util/concurrent/TimeUnit;

    invoke-virtual {v2, v3, v4, v5}, Ljava/util/concurrent/CountDownLatch;->await(JLjava/util/concurrent/TimeUnit;)Z

    move-result v2

    if-nez v2, :cond_0

    goto/16 :goto_4

    .line 57
    :cond_0
    iget-object v2, p0, Ldev/local/macros/ProfileReset;->headset:Landroid/bluetooth/BluetoothHeadset;

    .line 58
    if-nez v2, :cond_1

    return-void

    .line 60
    :cond_1
    nop

    .line 61
    :try_start_0
    invoke-virtual {v2}, Landroid/bluetooth/BluetoothHeadset;->getConnectedDevices()Ljava/util/List;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    const/4 v4, 0x0

    :goto_0
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_4

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/bluetooth/BluetoothDevice;

    .line 62
    invoke-virtual {v5}, Landroid/bluetooth/BluetoothDevice;->getName()Ljava/lang/String;

    move-result-object v6

    invoke-static {v6}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v6

    const-string v7, "CMF Watch Pro 2"

    invoke-virtual {v6, v7}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-nez v6, :cond_2

    goto :goto_0

    .line 63
    :cond_2
    if-eqz v4, :cond_3

    .line 79
    invoke-virtual {v0, v1, v2}, Landroid/bluetooth/BluetoothAdapter;->closeProfileProxy(ILandroid/bluetooth/BluetoothProfile;)V

    .line 63
    return-void

    .line 64
    :cond_3
    nop

    .line 65
    move-object v4, v5

    goto :goto_0

    .line 66
    :cond_4
    if-eqz v4, :cond_b

    :try_start_1
    invoke-direct {p0, p1}, Ldev/local/macros/ProfileReset;->idle(Landroid/content/Context;)Z

    move-result p1

    if-eqz p1, :cond_b

    invoke-virtual {v2, v4}, Landroid/bluetooth/BluetoothHeadset;->isAudioConnected(Landroid/bluetooth/BluetoothDevice;)Z

    move-result p1

    if-eqz p1, :cond_5

    goto/16 :goto_3

    .line 70
    :cond_5
    const-class p1, Landroid/bluetooth/BluetoothHeadset;

    const-string v3, "disconnect"

    const-class v5, Landroid/bluetooth/BluetoothDevice;

    filled-new-array {v5}, [Ljava/lang/Class;

    move-result-object v5

    invoke-virtual {p1, v3, v5}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p1

    filled-new-array {v4}, [Ljava/lang/Object;

    move-result-object v3

    invoke-virtual {p1, v2, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/Boolean;

    invoke-virtual {p1}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    if-nez p1, :cond_6

    .line 79
    invoke-virtual {v0, v1, v2}, Landroid/bluetooth/BluetoothAdapter;->closeProfileProxy(ILandroid/bluetooth/BluetoothProfile;)V

    .line 70
    return-void

    .line 71
    :cond_6
    const/4 p1, 0x0

    move v3, p1

    :goto_1
    const/16 v5, 0x28

    const-wide/16 v6, 0x64

    if-ge v3, v5, :cond_7

    :try_start_2
    invoke-virtual {v2, v4}, Landroid/bluetooth/BluetoothHeadset;->getConnectionState(Landroid/bluetooth/BluetoothDevice;)I

    move-result v5

    if-eqz v5, :cond_7

    .line 72
    invoke-static {v6, v7}, Ljava/lang/Thread;->sleep(J)V

    .line 71
    add-int/lit8 v3, v3, 0x1

    goto :goto_1

    .line 73
    :cond_7
    const-wide/16 v8, 0x514

    invoke-static {v8, v9}, Ljava/lang/Thread;->sleep(J)V

    .line 74
    invoke-virtual {v2, v4}, Landroid/bluetooth/BluetoothHeadset;->getConnectionState(Landroid/bluetooth/BluetoothDevice;)I

    move-result v3

    if-nez v3, :cond_8

    .line 75
    const-class v3, Landroid/bluetooth/BluetoothHeadset;

    const-string v5, "connect"

    const-class v8, Landroid/bluetooth/BluetoothDevice;

    filled-new-array {v8}, [Ljava/lang/Class;

    move-result-object v8

    invoke-virtual {v3, v5, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    filled-new-array {v4}, [Ljava/lang/Object;

    move-result-object v5

    invoke-virtual {v3, v2, v5}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 76
    :cond_8
    move v3, p1

    :goto_2
    const/16 v5, 0x50

    const/4 v8, 0x2

    if-ge v3, v5, :cond_9

    invoke-virtual {v2, v4}, Landroid/bluetooth/BluetoothHeadset;->getConnectionState(Landroid/bluetooth/BluetoothDevice;)I

    move-result v5

    if-eq v5, v8, :cond_9

    .line 77
    invoke-static {v6, v7}, Ljava/lang/Thread;->sleep(J)V

    .line 76
    add-int/lit8 v3, v3, 0x1

    goto :goto_2

    .line 78
    :cond_9
    sget-object v3, Ljava/lang/System;->out:Ljava/io/PrintStream;

    invoke-virtual {v2, v4}, Landroid/bluetooth/BluetoothHeadset;->getConnectionState(Landroid/bluetooth/BluetoothDevice;)I

    move-result v4

    if-ne v4, v8, :cond_a

    move p1, v1

    :cond_a
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "CMF Calls profile connected: "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v3, p1}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    .line 79
    invoke-virtual {v0, v1, v2}, Landroid/bluetooth/BluetoothAdapter;->closeProfileProxy(ILandroid/bluetooth/BluetoothProfile;)V

    .line 80
    return-void

    .line 67
    :cond_b
    :goto_3
    :try_start_3
    sget-object p1, Ljava/lang/System;->out:Ljava/io/PrintStream;

    const-string v3, "Skipped reset because watch is absent or phone busy"

    invoke-virtual {p1, v3}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    .line 79
    invoke-virtual {v0, v1, v2}, Landroid/bluetooth/BluetoothAdapter;->closeProfileProxy(ILandroid/bluetooth/BluetoothProfile;)V

    .line 68
    return-void

    .line 79
    :catchall_0
    move-exception p1

    invoke-virtual {v0, v1, v2}, Landroid/bluetooth/BluetoothAdapter;->closeProfileProxy(ILandroid/bluetooth/BluetoothProfile;)V

    throw p1

    .line 56
    :cond_c
    :goto_4
    return-void
.end method


# virtual methods
.method public onServiceConnected(ILandroid/bluetooth/BluetoothProfile;)V
    .locals 0

    .line 22
    check-cast p2, Landroid/bluetooth/BluetoothHeadset;

    iput-object p2, p0, Ldev/local/macros/ProfileReset;->headset:Landroid/bluetooth/BluetoothHeadset;

    .line 23
    iget-object p1, p0, Ldev/local/macros/ProfileReset;->ready:Ljava/util/concurrent/CountDownLatch;

    invoke-virtual {p1}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    .line 24
    return-void
.end method

.method public onServiceDisconnected(I)V
    .locals 0

    .line 25
    const/4 p1, 0x0

    iput-object p1, p0, Ldev/local/macros/ProfileReset;->headset:Landroid/bluetooth/BluetoothHeadset;

    return-void
.end method
