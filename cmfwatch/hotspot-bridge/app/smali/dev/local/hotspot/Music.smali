.class public final Ldev/local/hotspot/Music;
.super Ljava/lang/Object;
.source "Music.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Ldev/local/hotspot/Music$PlayerGain;
    }
.end annotation


# static fields
.field static final HEARTBEAT_MS:I = 0x1388

.field static final HELPER_IDLE_MS:I = 0x4e20

.field static final MEDIA:Landroid/media/AudioAttributes;

.field static final PACKAGE:Ljava/lang/String; = "com.spotify.music"

.field static final TAG:Ljava/lang/String; = "Hotspot123"


# instance fields
.field final audio:Landroid/media/AudioManager;

.field final phones:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Landroid/telephony/TelephonyManager;",
            ">;"
        }
    .end annotation
.end field

.field final sessions:Landroid/media/session/MediaSessionManager;

.field final spotifyUid:I


# direct methods
.method static constructor <clinit>()V
    .locals 2

    .line 29
    new-instance v0, Landroid/media/AudioAttributes$Builder;

    invoke-direct {v0}, Landroid/media/AudioAttributes$Builder;-><init>()V

    .line 30
    const/4 v1, 0x1

    invoke-virtual {v0, v1}, Landroid/media/AudioAttributes$Builder;->setUsage(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v0

    invoke-virtual {v0}, Landroid/media/AudioAttributes$Builder;->build()Landroid/media/AudioAttributes;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/Music;->MEDIA:Landroid/media/AudioAttributes;

    .line 29
    return-void
.end method

.method constructor <init>(Landroid/content/Context;)V
    .locals 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 44
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 43
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Ldev/local/hotspot/Music;->phones:Ljava/util/List;

    .line 45
    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    iput-object v0, p0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    .line 46
    const-class v0, Landroid/media/session/MediaSessionManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/session/MediaSessionManager;

    iput-object v0, p0, Ldev/local/hotspot/Music;->sessions:Landroid/media/session/MediaSessionManager;

    .line 49
    const-class v0, Landroid/telephony/TelephonyManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/telephony/TelephonyManager;

    .line 50
    const-class v1, Landroid/telephony/SubscriptionManager;

    invoke-virtual {p1, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/telephony/SubscriptionManager;

    invoke-virtual {v1}, Landroid/telephony/SubscriptionManager;->getActiveSubscriptionInfoList()Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_0
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_0

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/telephony/SubscriptionInfo;

    .line 51
    iget-object v3, p0, Ldev/local/hotspot/Music;->phones:Ljava/util/List;

    invoke-virtual {v2}, Landroid/telephony/SubscriptionInfo;->getSubscriptionId()I

    move-result v2

    invoke-virtual {v0, v2}, Landroid/telephony/TelephonyManager;->createForSubscriptionId(I)Landroid/telephony/TelephonyManager;

    move-result-object v2

    invoke-interface {v3, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 52
    :cond_0
    invoke-virtual {p1}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p1

    const-string v0, "com.spotify.music"

    const/4 v1, 0x0

    invoke-virtual {p1, v0, v1}, Landroid/content/pm/PackageManager;->getApplicationInfo(Ljava/lang/String;I)Landroid/content/pm/ApplicationInfo;

    move-result-object p1

    iget p1, p1, Landroid/content/pm/ApplicationInfo;->uid:I

    iput p1, p0, Ldev/local/hotspot/Music;->spotifyUid:I

    .line 53
    return-void
.end method

.method static local(Landroid/media/session/MediaController;)Z
    .locals 1

    .line 108
    invoke-virtual {p0}, Landroid/media/session/MediaController;->getPlaybackInfo()Landroid/media/session/MediaController$PlaybackInfo;

    move-result-object p0

    .line 109
    if-eqz p0, :cond_0

    invoke-virtual {p0}, Landroid/media/session/MediaController$PlaybackInfo;->getPlaybackType()I

    move-result p0

    const/4 v0, 0x1

    if-ne p0, v0, :cond_0

    goto :goto_0

    :cond_0
    const/4 v0, 0x0

    :goto_0
    return v0
.end method

.method static log(Ljava/lang/String;)V
    .locals 2

    .line 31
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "music: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string v0, "Hotspot123"

    invoke-static {v0, p0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    return-void
.end method

.method public static main([Ljava/lang/String;)V
    .locals 7
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 278
    new-instance v0, Ljava/io/FileInputStream;

    const/4 v1, 0x1

    aget-object v1, p0, v1

    invoke-direct {v0, v1}, Ljava/io/FileInputStream;-><init>(Ljava/lang/String;)V

    .line 279
    const/16 v1, 0x3e8

    invoke-static {v1}, Landroid/system/Os;->setgid(I)V

    .line 280
    invoke-static {v1}, Landroid/system/Os;->setuid(I)V

    .line 281
    invoke-static {}, Landroid/os/Looper;->prepareMainLooper()V

    .line 282
    const-string v1, "android.app.ActivityThread"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1

    .line 283
    const/4 v2, 0x0

    new-array v3, v2, [Ljava/lang/Class;

    const-string v4, "initializeMainlineModules"

    invoke-virtual {v1, v4, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    new-array v4, v2, [Ljava/lang/Object;

    const/4 v5, 0x0

    invoke-virtual {v3, v5, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 284
    const-string v3, "getSystemContext"

    new-array v4, v2, [Ljava/lang/Class;

    invoke-virtual {v1, v3, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    const-string v4, "systemMain"

    new-array v6, v2, [Ljava/lang/Class;

    invoke-virtual {v1, v4, v6}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v4, v2, [Ljava/lang/Object;

    invoke-virtual {v1, v5, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    new-array v4, v2, [Ljava/lang/Object;

    invoke-virtual {v3, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/content/Context;

    .line 285
    nop

    .line 286
    :try_start_0
    sget-object v3, Ljava/lang/System;->out:Ljava/io/PrintStream;

    new-instance v4, Ldev/local/hotspot/Music;

    invoke-direct {v4, v1}, Ldev/local/hotspot/Music;-><init>(Landroid/content/Context;)V

    aget-object p0, p0, v2

    invoke-static {p0}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v5

    invoke-virtual {v4, v5, v6, v0}, Ldev/local/hotspot/Music;->play(JLjava/io/FileInputStream;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v3, p0}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 287
    :try_start_1
    invoke-virtual {v0}, Ljava/io/FileInputStream;->close()V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_0

    .line 290
    goto :goto_1

    .line 285
    :catchall_0
    move-exception p0

    :try_start_2
    invoke-virtual {v0}, Ljava/io/FileInputStream;->close()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_0

    :catchall_1
    move-exception v0

    :try_start_3
    invoke-virtual {p0, v0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :goto_0
    throw p0
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_3} :catch_0

    .line 287
    :catch_0
    move-exception p0

    .line 288
    const-string v0, "Hotspot123"

    const-string v1, "Spotify control failed"

    invoke-static {v0, v1, p0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 289
    sget-object p0, Ljava/lang/System;->out:Ljava/io/PrintStream;

    const-string v0, "Music: Spotify control failed"

    invoke-virtual {p0, v0}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V

    .line 291
    :goto_1
    invoke-static {v2}, Ljava/lang/System;->exit(I)V

    .line 292
    return-void
.end method

.method static run(Landroid/content/Context;Ljava/io/File;)Ljava/lang/String;
    .locals 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 34
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    const-wide/32 v2, 0x5265c00

    add-long/2addr v0, v2

    .line 35
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationInfo()Landroid/content/pm/ApplicationInfo;

    move-result-object p0

    iget-object p0, p0, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "CLASSPATH="

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v2, " app_process /system/bin dev.local.hotspot.Music "

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, " "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const/16 p1, 0x4e20

    invoke-static {p0, p1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static state(Landroid/media/session/MediaController;)I
    .locals 0

    .line 113
    if-nez p0, :cond_0

    const/4 p0, 0x0

    goto :goto_0

    :cond_0
    invoke-virtual {p0}, Landroid/media/session/MediaController;->getPlaybackState()Landroid/media/session/PlaybackState;

    move-result-object p0

    .line 114
    :goto_0
    if-nez p0, :cond_1

    const/4 p0, 0x0

    goto :goto_1

    :cond_1
    invoke-virtual {p0}, Landroid/media/session/PlaybackState;->getState()I

    move-result p0

    :goto_1
    return p0
.end method

.method static watch(Landroid/media/AudioDeviceInfo;)Z
    .locals 2

    .line 68
    if-eqz p0, :cond_0

    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getType()I

    move-result v0

    const/4 v1, 0x7

    if-ne v0, v1, :cond_0

    .line 69
    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getProductName()Ljava/lang/CharSequence;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    const-string v0, "CMF Watch Pro 2"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    .line 68
    :goto_0
    return p0
.end method


# virtual methods
.method cellularCall()Z
    .locals 2

    .line 56
    iget-object v0, p0, Ldev/local/hotspot/Music;->phones:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/telephony/TelephonyManager;

    .line 57
    invoke-virtual {v1}, Landroid/telephony/TelephonyManager;->getCallStateForSubscription()I

    move-result v1

    if-eqz v1, :cond_0

    const/4 v0, 0x1

    return v0

    .line 58
    :cond_1
    const/4 v0, 0x0

    return v0
.end method

.method play(JLjava/io/FileInputStream;)Ljava/lang/String;
    .locals 56
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 118
    move-object/from16 v0, p0

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v1

    .line 119
    nop

    .line 121
    const-wide/16 v3, 0x0

    move-wide v5, v3

    .line 122
    :goto_0
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v7

    sub-long/2addr v7, v1

    const-wide/16 v9, 0x157c

    cmp-long v7, v7, v9

    const-wide/16 v8, 0x64

    const-wide/16 v10, 0x28a

    if-gez v7, :cond_3

    .line 123
    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v7

    if-nez v7, :cond_0

    move-wide v5, v3

    goto :goto_1

    .line 124
    :cond_0
    cmp-long v7, v5, v3

    if-nez v7, :cond_1

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v5

    goto :goto_1

    .line 125
    :cond_1
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v12

    sub-long/2addr v12, v5

    cmp-long v7, v12, v10

    if-ltz v7, :cond_2

    goto :goto_2

    .line 126
    :cond_2
    :goto_1
    invoke-static {v8, v9}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_0

    .line 128
    :cond_3
    :goto_2
    iget-object v7, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v7}, Landroid/media/AudioManager;->getMode()I

    move-result v7

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v12

    iget-object v13, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    .line 129
    const/4 v14, 0x3

    invoke-virtual {v13, v14}, Landroid/media/AudioManager;->getStreamVolume(I)I

    move-result v13

    new-instance v15, Ljava/lang/StringBuilder;

    invoke-direct {v15}, Ljava/lang/StringBuilder;-><init>()V

    move-wide/from16 v16, v8

    const-string v8, "initial mode="

    invoke-virtual {v15, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v8

    invoke-virtual {v8, v7}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v7

    const-string v8, " watch="

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7, v12}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v7

    const-string v8, " volume="

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7, v13}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    .line 128
    invoke-static {v7}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 130
    invoke-virtual {v0}, Ldev/local/hotspot/Music;->cellularCall()Z

    move-result v7

    const-string v8, "Music: phone busy"

    if-eqz v7, :cond_4

    return-object v8

    .line 131
    :cond_4
    cmp-long v7, v5, v3

    if-eqz v7, :cond_3c

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v12

    sub-long/2addr v12, v5

    cmp-long v5, v12, v10

    if-ltz v5, :cond_3c

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v5

    if-nez v5, :cond_5

    goto/16 :goto_17

    .line 132
    :cond_5
    new-instance v5, Ldev/local/hotspot/Music$PlayerGain;

    invoke-direct {v5}, Ldev/local/hotspot/Music$PlayerGain;-><init>()V

    .line 133
    invoke-virtual {v0}, Ldev/local/hotspot/Music;->spotify()Landroid/media/session/MediaController;

    move-result-object v6

    .line 134
    invoke-static {v6}, Ldev/local/hotspot/Music;->state(Landroid/media/session/MediaController;)I

    move-result v7

    const-wide/16 v9, 0xc8

    const/4 v11, 0x0

    if-nez v7, :cond_6

    .line 135
    new-instance v7, Ljava/lang/ProcessBuilder;

    const-string v24, "-n"

    const-string v25, "com.spotify.music/.MainActivity"

    const-string v18, "/system/bin/am"

    const-string v19, "start"

    const-string v20, "-a"

    const-string v21, "android.intent.action.MAIN"

    const-string v22, "-c"

    const-string v23, "android.intent.category.LAUNCHER"

    filled-new-array/range {v18 .. v25}, [Ljava/lang/String;

    move-result-object v12

    invoke-direct {v7, v12}, Ljava/lang/ProcessBuilder;-><init>([Ljava/lang/String;)V

    .line 136
    invoke-virtual {v7}, Ljava/lang/ProcessBuilder;->start()Ljava/lang/Process;

    .line 137
    move v7, v11

    :goto_3
    const/16 v12, 0x3c

    if-ge v7, v12, :cond_6

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v12

    if-eqz v12, :cond_6

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->spotify()Landroid/media/session/MediaController;

    move-result-object v6

    invoke-static {v6}, Ldev/local/hotspot/Music;->state(Landroid/media/session/MediaController;)I

    move-result v12

    if-nez v12, :cond_6

    .line 138
    invoke-static {v9, v10}, Ljava/lang/Thread;->sleep(J)V

    .line 137
    add-int/lit8 v7, v7, 0x1

    goto :goto_3

    .line 140
    :cond_6
    if-eqz v6, :cond_3b

    invoke-static {v6}, Ldev/local/hotspot/Music;->state(Landroid/media/session/MediaController;)I

    move-result v7

    if-nez v7, :cond_7

    goto/16 :goto_16

    .line 141
    :cond_7
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v7

    if-nez v7, :cond_8

    const-string v0, "Music: Spotify is on another device"

    return-object v0

    .line 142
    :cond_8
    new-instance v7, Ldev/local/hotspot/MusicControls$Volume;

    invoke-direct {v7}, Ldev/local/hotspot/MusicControls$Volume;-><init>()V

    .line 143
    nop

    .line 144
    iget-object v12, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v12, v14}, Landroid/media/AudioManager;->getStreamMaxVolume(I)I

    move-result v12

    .line 145
    nop

    .line 146
    nop

    .line 147
    nop

    .line 148
    nop

    .line 149
    nop

    .line 150
    nop

    .line 151
    const/4 v13, -0x1

    move-wide/from16 v18, v1

    move-wide/from16 v20, v3

    move-wide/from16 v22, v20

    move-wide/from16 v24, v22

    move-wide/from16 v27, v24

    move-wide/from16 v31, v27

    move-wide/from16 v33, v31

    move-wide/from16 v35, v33

    move v15, v11

    move/from16 v26, v15

    move/from16 v29, v26

    move/from16 v30, v29

    .line 153
    :goto_4
    :try_start_0
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v37

    cmp-long v37, v37, p1

    if-gez v37, :cond_34

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v37

    if-eqz v37, :cond_34

    .line 154
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v37

    .line 157
    cmp-long v39, v37, v18

    const-wide/16 v40, 0x1388

    if-ltz v39, :cond_b

    .line 158
    sget-object v18, Ljava/lang/System;->out:Ljava/io/PrintStream;

    invoke-virtual/range {v18 .. v18}, Ljava/io/PrintStream;->println()V

    .line 159
    sget-object v18, Ljava/lang/System;->out:Ljava/io/PrintStream;

    invoke-virtual/range {v18 .. v18}, Ljava/io/PrintStream;->checkError()Z

    move-result v18

    if-eqz v18, :cond_a

    const-string v0, "Music: controller disconnected"
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    .line 270
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v1

    if-eqz v1, :cond_9

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_9
    invoke-static {v9, v10}, Ljava/lang/Thread;->sleep(J)V

    .line 159
    return-object v0

    .line 160
    :cond_a
    add-long v18, v37, v40

    .line 162
    :cond_b
    cmp-long v39, v37, v20

    if-ltz v39, :cond_e

    .line 163
    :try_start_1
    invoke-virtual {v0}, Ldev/local/hotspot/Music;->cellularCall()Z

    move-result v20
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_2

    if-eqz v20, :cond_d

    .line 270
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v0

    if-eqz v0, :cond_c

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v0

    invoke-virtual {v0}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_c
    invoke-static {v9, v10}, Ljava/lang/Thread;->sleep(J)V

    .line 163
    return-object v8

    .line 164
    :cond_d
    const-wide/16 v20, 0x2ee

    add-long v20, v37, v20

    .line 166
    :cond_e
    move-wide/from16 v42, v9

    :try_start_2
    iget-object v9, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v9, v14}, Landroid/media/AudioManager;->getStreamVolume(I)I

    move-result v9

    .line 167
    iget-object v10, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v10, v11}, Landroid/media/AudioManager;->getStreamVolume(I)I

    move-result v10

    iget-object v3, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    .line 168
    invoke-virtual {v3, v14}, Landroid/media/AudioManager;->isStreamMute(I)Z

    move-result v3

    .line 167
    invoke-virtual {v7, v10, v9, v12, v3}, Ldev/local/hotspot/MusicControls$Volume;->target(IIIZ)I

    move-result v3

    .line 169
    if-eq v3, v9, :cond_f

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v4

    if-eqz v4, :cond_f

    .line 170
    iget-object v4, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v4, v14, v3, v11}, Landroid/media/AudioManager;->setStreamVolume(III)V

    .line 171
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v9, "media volume="

    invoke-virtual {v4, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 173
    :cond_f
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getPlaybackState()Landroid/media/session/PlaybackState;

    move-result-object v3

    .line 174
    if-eqz v3, :cond_10

    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getState()I

    move-result v4

    if-nez v4, :cond_11

    .line 175
    :cond_10
    invoke-virtual {v0}, Ldev/local/hotspot/Music;->spotify()Landroid/media/session/MediaController;

    move-result-object v4
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    .line 176
    if-eqz v4, :cond_11

    .line 177
    nop

    .line 178
    :try_start_3
    invoke-virtual {v4}, Landroid/media/session/MediaController;->getPlaybackState()Landroid/media/session/PlaybackState;

    move-result-object v3
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    move-object v6, v4

    goto :goto_5

    .line 270
    :catchall_0
    move-exception v0

    move-object v6, v4

    goto/16 :goto_15

    .line 181
    :cond_11
    :goto_5
    if-nez v3, :cond_12

    move v4, v11

    goto :goto_6

    :cond_12
    :try_start_4
    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getState()I

    move-result v4

    .line 182
    :goto_6
    if-eqz v4, :cond_14

    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v9

    if-nez v9, :cond_14

    .line 183
    const-string v0, "Music: Spotify moved to another device"
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    .line 270
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v1

    if-eqz v1, :cond_13

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_13
    invoke-static/range {v42 .. v43}, Ljava/lang/Thread;->sleep(J)V

    .line 183
    return-object v0

    .line 184
    :cond_14
    if-ne v4, v13, :cond_16

    cmp-long v9, v37, v24

    if-ltz v9, :cond_15

    goto :goto_7

    :cond_15
    move-wide/from16 v46, v1

    move v1, v13

    move-wide/from16 v9, v24

    move v13, v12

    move/from16 v25, v15

    goto :goto_8

    .line 185
    :cond_16
    :goto_7
    :try_start_5
    iget-object v9, v0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v9}, Landroid/media/AudioManager;->isMusicActive()Z

    move-result v9

    move v13, v12

    sub-long v11, v37, v1

    move/from16 v25, v15

    sub-long v14, v22, v37

    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    move-wide/from16 v46, v1

    const-string v1, "Spotify state="

    invoke-virtual {v10, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, " active="

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, " elapsed="

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v11, v12}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, " untilEnd="

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v14, v15}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 187
    const-wide/16 v1, 0x7530

    add-long v1, v37, v1

    .line 188
    move-wide v9, v1

    move v1, v4

    .line 190
    :goto_8
    invoke-virtual/range {p3 .. p3}, Ljava/io/FileInputStream;->read()I

    move-result v2

    .line 191
    const/16 v11, 0x58

    if-ne v2, v11, :cond_17

    goto/16 :goto_13

    .line 192
    :cond_17
    if-ltz v2, :cond_1c

    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v14

    if-eqz v14, :cond_1c

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->routed()Z

    move-result v14

    if-eqz v14, :cond_1c

    invoke-virtual {v0}, Ldev/local/hotspot/Music;->cellularCall()Z

    move-result v14

    if-nez v14, :cond_1c

    .line 193
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v14

    .line 194
    int-to-char v15, v2

    const-wide/16 v48, 0x3e8

    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11}, Ljava/lang/StringBuilder;-><init>()V

    const-string v12, "watch button="

    invoke-virtual {v11, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-virtual {v11, v15}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-virtual {v11}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v11

    invoke-static {v11}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 195
    const/16 v11, 0x50

    if-ne v2, v11, :cond_19

    .line 196
    nop

    .line 197
    xor-int/lit8 v2, v26, 0x1

    if-nez v26, :cond_18

    invoke-virtual {v14}, Landroid/media/session/MediaController$TransportControls;->pause()V

    goto :goto_9

    .line 198
    :cond_18
    invoke-virtual {v14}, Landroid/media/session/MediaController$TransportControls;->play()V

    .line 206
    :goto_9
    move/from16 v26, v2

    goto :goto_a

    .line 199
    :cond_19
    const/16 v11, 0x4e

    if-ne v2, v11, :cond_1a

    .line 200
    invoke-virtual {v14}, Landroid/media/session/MediaController$TransportControls;->skipToNext()V

    goto :goto_a

    .line 201
    :cond_1a
    const/16 v11, 0x42

    if-ne v2, v11, :cond_1b

    .line 203
    const-wide/16 v11, 0x0

    invoke-virtual {v14, v11, v12}, Landroid/media/session/MediaController$TransportControls;->seekTo(J)V

    .line 204
    invoke-virtual {v14}, Landroid/media/session/MediaController$TransportControls;->skipToPrevious()V

    .line 206
    :cond_1b
    :goto_a
    nop

    .line 207
    nop

    .line 208
    xor-int/lit8 v29, v26, 0x1

    add-long v31, v37, v48

    .line 209
    nop

    .line 210
    move-wide/from16 v27, v37

    const-wide/16 v22, 0x0

    const/16 v30, 0x0

    const-wide/16 v33, 0x0

    const-wide/16 v35, 0x0

    goto :goto_b

    .line 192
    :cond_1c
    const-wide/16 v48, 0x3e8

    .line 212
    :goto_b
    if-eqz v26, :cond_1f

    .line 215
    const/4 v2, 0x3

    if-ne v4, v2, :cond_1d

    cmp-long v2, v37, v31

    if-ltz v2, :cond_1d

    .line 216
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 217
    add-long v31, v37, v48

    .line 219
    :cond_1d
    if-eqz v4, :cond_35

    const/4 v2, 0x7

    if-ne v4, v2, :cond_1e

    goto/16 :goto_13

    :cond_1e
    move/from16 v15, v25

    const/4 v12, 0x3

    const-wide/16 v44, 0x0

    goto/16 :goto_12

    .line 220
    :cond_1f
    const-wide/16 v14, 0xbb8

    const/4 v2, 0x2

    const-wide/16 v50, 0x3a98

    const/4 v11, 0x1

    if-eqz v29, :cond_24

    sub-long v52, v37, v27

    const-wide/16 v54, 0x384

    cmp-long v12, v52, v54

    if-ltz v12, :cond_20

    const/4 v12, 0x3

    if-eq v4, v12, :cond_24

    .line 221
    :cond_20
    cmp-long v3, v52, v50

    if-lez v3, :cond_21

    goto/16 :goto_13

    .line 222
    :cond_21
    cmp-long v3, v37, v31

    if-ltz v3, :cond_23

    if-eq v4, v2, :cond_22

    if-ne v4, v11, :cond_23

    .line 223
    :cond_22
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/session/MediaController$TransportControls;->play()V

    .line 224
    add-long v37, v37, v14

    move/from16 v15, v25

    move-wide/from16 v31, v37

    const/4 v12, 0x3

    const-wide/16 v44, 0x0

    goto/16 :goto_12

    .line 222
    :cond_23
    const/4 v12, 0x3

    const-wide/16 v44, 0x0

    goto/16 :goto_11

    .line 226
    :cond_24
    const/4 v12, 0x3

    if-ne v4, v12, :cond_28

    .line 227
    nop

    .line 228
    nop

    .line 229
    nop

    .line 230
    nop

    .line 231
    cmp-long v2, v37, v35

    if-ltz v2, :cond_27

    .line 232
    invoke-virtual {v5, v0}, Ldev/local/hotspot/Music$PlayerGain;->check(Ldev/local/hotspot/Music;)V

    .line 233
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getMetadata()Landroid/media/MediaMetadata;

    move-result-object v2

    .line 234
    if-nez v2, :cond_25

    const-wide/16 v14, 0x0

    goto :goto_c

    :cond_25
    const-string v4, "android.media.metadata.DURATION"

    invoke-virtual {v2, v4}, Landroid/media/MediaMetadata;->getLong(Ljava/lang/String;)J

    move-result-wide v14

    .line 235
    :goto_c
    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getLastPositionUpdateTime()J

    move-result-wide v22

    .line 236
    const-wide/16 v44, 0x0

    cmp-long v2, v14, v44

    if-lez v2, :cond_26

    cmp-long v2, v22, v44

    if-lez v2, :cond_26

    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getPlaybackSpeed()F

    move-result v2

    const/4 v4, 0x0

    cmpl-float v2, v2, v4

    if-lez v2, :cond_26

    .line 237
    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getPosition()J

    move-result-wide v24

    sub-long v14, v14, v24

    long-to-float v2, v14

    .line 238
    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getPlaybackSpeed()F

    move-result v3

    div-float/2addr v2, v3

    .line 237
    invoke-static {v2}, Ljava/lang/Math;->round(F)I

    move-result v2

    int-to-long v2, v2

    add-long v2, v22, v2

    goto :goto_d

    .line 238
    :cond_26
    const-wide/16 v2, 0x0

    .line 239
    :goto_d
    add-long v37, v37, v48

    .line 240
    move-wide/from16 v22, v2

    move v15, v11

    move-wide/from16 v35, v37

    const/16 v29, 0x0

    const/16 v30, 0x0

    const-wide/16 v33, 0x0

    const-wide/16 v44, 0x0

    goto/16 :goto_12

    .line 231
    :cond_27
    move v15, v11

    const/16 v29, 0x0

    const/16 v30, 0x0

    const-wide/16 v33, 0x0

    const-wide/16 v44, 0x0

    goto/16 :goto_12

    .line 241
    :cond_28
    if-eqz v25, :cond_30

    .line 242
    const-wide/16 v44, 0x0

    cmp-long v24, v33, v44

    if-nez v24, :cond_2a

    .line 243
    nop

    .line 244
    cmp-long v24, v22, v44

    if-lez v24, :cond_29

    sub-long v30, v37, v22

    invoke-static/range {v30 .. v31}, Ljava/lang/Math;->abs(J)J

    move-result-wide v30

    cmp-long v24, v30, v40

    if-gez v24, :cond_29

    move/from16 v30, v11

    goto :goto_e

    :cond_29
    const/16 v30, 0x0

    .line 245
    :goto_e
    const-wide/16 v31, 0x4b0

    add-long v31, v37, v31

    move-wide/from16 v33, v37

    .line 247
    :cond_2a
    sub-long v40, v37, v33

    .line 248
    if-eqz v30, :cond_2d

    .line 251
    cmp-long v24, v40, v50

    if-lez v24, :cond_2b

    goto/16 :goto_13

    .line 252
    :cond_2b
    cmp-long v24, v37, v31

    if-ltz v24, :cond_2f

    if-eq v4, v2, :cond_2c

    if-ne v4, v11, :cond_2f

    .line 253
    :cond_2c
    invoke-virtual {v3}, Landroid/media/session/PlaybackState;->getPosition()J

    move-result-wide v2

    cmp-long v2, v2, v48

    if-gtz v2, :cond_2f

    .line 254
    const-string v2, "resuming next track"

    invoke-static {v2}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 255
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/session/MediaController$TransportControls;->play()V

    .line 256
    add-long v31, v37, v14

    goto :goto_10

    .line 258
    :cond_2d
    if-ne v4, v2, :cond_2e

    const/16 v2, 0x5dc

    goto :goto_f

    :cond_2e
    const/16 v2, 0x2710

    :goto_f
    int-to-long v2, v2

    cmp-long v2, v40, v2

    if-lez v2, :cond_2f

    goto :goto_13

    .line 259
    :cond_2f
    :goto_10
    move/from16 v15, v25

    goto :goto_12

    :cond_30
    const-wide/16 v44, 0x0

    sub-long v2, v37, v46

    const-wide/16 v40, 0x4e20

    cmp-long v2, v2, v40

    if-lez v2, :cond_32

    .line 260
    const-string v0, "Music: Spotify did not start"
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_1

    .line 270
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v1

    if-eqz v1, :cond_31

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_31
    invoke-static/range {v42 .. v43}, Ljava/lang/Thread;->sleep(J)V

    .line 260
    return-object v0

    .line 261
    :cond_32
    cmp-long v2, v37, v31

    if-ltz v2, :cond_33

    .line 262
    :try_start_6
    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/session/MediaController$TransportControls;->play()V

    .line 263
    add-long v37, v37, v14

    move/from16 v15, v25

    move-wide/from16 v31, v37

    goto :goto_12

    .line 265
    :cond_33
    :goto_11
    move/from16 v15, v25

    :goto_12
    invoke-static/range {v16 .. v17}, Ljava/lang/Thread;->sleep(J)V

    .line 266
    move-wide/from16 v24, v9

    move v14, v12

    move v12, v13

    move-wide/from16 v9, v42

    move-wide/from16 v3, v44

    const/4 v11, 0x0

    move v13, v1

    move-wide/from16 v1, v46

    goto/16 :goto_4

    .line 153
    :cond_34
    move-wide/from16 v42, v9

    move/from16 v25, v15

    .line 267
    :cond_35
    :goto_13
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    cmp-long v0, v0, p1

    if-ltz v0, :cond_37

    const-string v0, "Music: dial 1 again to continue"
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_1

    .line 270
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v1

    if-eqz v1, :cond_36

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_36
    invoke-static/range {v42 .. v43}, Ljava/lang/Thread;->sleep(J)V

    .line 267
    return-object v0

    .line 268
    :cond_37
    if-eqz v25, :cond_38

    :try_start_7
    const-string v0, "Music stopped"

    goto :goto_14

    :cond_38
    const-string v0, "Music: watch disconnected"
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_1

    .line 270
    :goto_14
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v1

    if-eqz v1, :cond_39

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_39
    invoke-static/range {v42 .. v43}, Ljava/lang/Thread;->sleep(J)V

    .line 268
    return-object v0

    .line 270
    :catchall_1
    move-exception v0

    goto :goto_15

    :catchall_2
    move-exception v0

    move-wide/from16 v42, v9

    :goto_15
    invoke-static {v6}, Ldev/local/hotspot/Music;->local(Landroid/media/session/MediaController;)Z

    move-result v1

    if-eqz v1, :cond_3a

    invoke-virtual {v6}, Landroid/media/session/MediaController;->getTransportControls()Landroid/media/session/MediaController$TransportControls;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/session/MediaController$TransportControls;->pause()V

    .line 271
    :cond_3a
    invoke-static/range {v42 .. v43}, Ljava/lang/Thread;->sleep(J)V

    .line 272
    throw v0

    .line 140
    :cond_3b
    :goto_16
    const-string v0, "Music: open a track in Spotify first"

    return-object v0

    .line 131
    :cond_3c
    :goto_17
    const-string v0, "Music: no CMF audio route"

    return-object v0
.end method

.method routed()Z
    .locals 4

    .line 73
    iget-object v0, p0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v0}, Landroid/media/AudioManager;->getMode()I

    move-result v0

    const/4 v1, 0x3

    const/4 v2, 0x0

    if-ne v0, v1, :cond_2

    iget-object v0, p0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v0}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Music;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v0

    if-nez v0, :cond_0

    goto :goto_0

    .line 75
    :cond_0
    iget-object v0, p0, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    sget-object v1, Ldev/local/hotspot/Music;->MEDIA:Landroid/media/AudioAttributes;

    invoke-virtual {v0, v1}, Landroid/media/AudioManager;->getAudioDevicesForAttributes(Landroid/media/AudioAttributes;)Ljava/util/List;

    move-result-object v0

    .line 76
    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v1

    const/4 v3, 0x1

    if-ne v1, v3, :cond_1

    invoke-interface {v0, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioDeviceInfo;

    invoke-static {v0}, Ldev/local/hotspot/Music;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v0

    if-eqz v0, :cond_1

    move v2, v3

    :cond_1
    return v2

    .line 74
    :cond_2
    :goto_0
    return v2
.end method

.method spotify()Landroid/media/session/MediaController;
    .locals 5

    .line 62
    iget-object v0, p0, Ldev/local/hotspot/Music;->sessions:Landroid/media/session/MediaSessionManager;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/media/session/MediaSessionManager;->getActiveSessions(Landroid/content/ComponentName;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_1

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/media/session/MediaController;

    .line 63
    const-string v3, "com.spotify.music"

    invoke-virtual {v2}, Landroid/media/session/MediaController;->getPackageName()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_0

    return-object v2

    .line 64
    :cond_1
    return-object v1
.end method
