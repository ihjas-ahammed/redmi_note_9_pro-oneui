.class public final Ldev/local/hotspot/MusicService;
.super Landroid/app/Service;
.source "MusicService.java"


# static fields
.field private static final CHANNEL:Ljava/lang/String; = "watch_music"

.field private static final ID:I = 0x65


# instance fields
.field private commands:Ljava/io/File;

.field private connected:Z

.field private cpu:Landroid/os/PowerManager$WakeLock;

.field private final main:Landroid/os/Handler;

.field private monitor:Z

.field private output:Ljava/io/FileOutputStream;

.field private pendingEnd:J

.field private volatile stopped:Z

.field private volatile switchingUntil:J

.field private token:Ljava/lang/String;

.field private voice:Landroid/media/AudioTrack;


# direct methods
.method public static synthetic $r8$lambda$0eyg5krleEUpsDV7NlLZazk6jKs(Ldev/local/hotspot/MusicService;)V
    .locals 0

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->run()V

    return-void
.end method

.method public static synthetic $r8$lambda$YCLAKLdKR_s9bcAC87vs3gkzVNA(Ldev/local/hotspot/MusicService;)Z
    .locals 0

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->hangup()Z

    move-result p0

    return p0
.end method

.method public static synthetic $r8$lambda$rUtcXQJXa6PlpBCNIrcd0Ob3ucE(Ldev/local/hotspot/MusicService;)V
    .locals 0

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->listen()V

    return-void
.end method

.method public constructor <init>()V
    .locals 2

    .line 17
    invoke-direct {p0}, Landroid/app/Service;-><init>()V

    .line 20
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    return-void
.end method

.method private finish()V
    .locals 3

    .line 219
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 220
    :cond_0
    const/4 v0, 0x1

    iput-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    .line 221
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->output:Ljava/io/FileOutputStream;

    if-eqz v1, :cond_3

    .line 222
    :try_start_0
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->output:Ljava/io/FileOutputStream;
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    const/16 v2, 0x58

    :try_start_1
    invoke-virtual {v1, v2}, Ljava/io/FileOutputStream;->write(I)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    if-eqz v1, :cond_2

    :try_start_2
    invoke-virtual {v1}, Ljava/io/FileOutputStream;->close()V
    :try_end_2
    .catch Ljava/io/IOException; {:try_start_2 .. :try_end_2} :catch_0

    goto :goto_1

    :catchall_0
    move-exception v2

    if-eqz v1, :cond_1

    :try_start_3
    invoke-virtual {v1}, Ljava/io/FileOutputStream;->close()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    goto :goto_0

    :catchall_1
    move-exception v1

    :try_start_4
    invoke-virtual {v2, v1}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_1
    :goto_0
    throw v2
    :try_end_4
    .catch Ljava/io/IOException; {:try_start_4 .. :try_end_4} :catch_0

    .line 223
    :catch_0
    move-exception v1

    :cond_2
    :goto_1
    nop

    .line 224
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->commands:Ljava/io/File;

    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    .line 226
    :cond_3
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {v1}, Ldev/local/watchrecorder/LocalLink;->stop(Ljava/lang/String;)V

    .line 227
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    if-eqz v1, :cond_4

    iget-object v1, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    invoke-virtual {v1}, Landroid/media/AudioTrack;->release()V

    .line 228
    :cond_4
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->cpu:Landroid/os/PowerManager$WakeLock;

    if-eqz v1, :cond_5

    iget-object v1, p0, Ldev/local/hotspot/MusicService;->cpu:Landroid/os/PowerManager$WakeLock;

    invoke-virtual {v1}, Landroid/os/PowerManager$WakeLock;->isHeld()Z

    move-result v1

    if-eqz v1, :cond_5

    iget-object v1, p0, Ldev/local/hotspot/MusicService;->cpu:Landroid/os/PowerManager$WakeLock;

    invoke-virtual {v1}, Landroid/os/PowerManager$WakeLock;->release()V

    .line 229
    :cond_5
    invoke-virtual {p0, v0}, Ldev/local/hotspot/MusicService;->stopForeground(I)V

    .line 230
    invoke-virtual {p0}, Ldev/local/hotspot/MusicService;->stopSelf()V

    .line 231
    return-void
.end method

.method private hangup()Z
    .locals 6

    .line 142
    iget-wide v0, p0, Ldev/local/hotspot/MusicService;->pendingEnd:J

    const-wide/16 v2, 0x0

    cmp-long v0, v0, v2

    if-nez v0, :cond_1

    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->connected:Z

    if-eqz v0, :cond_1

    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v0, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, v0}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_0

    goto :goto_0

    .line 146
    :cond_0
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    iput-wide v0, p0, Ldev/local/hotspot/MusicService;->pendingEnd:J

    .line 147
    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v2

    const-wide/16 v4, 0xfa0

    add-long/2addr v2, v4

    iput-wide v2, p0, Ldev/local/hotspot/MusicService;->switchingUntil:J

    .line 150
    iget-object v2, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v3, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;

    invoke-direct {v3, p0, v0, v1}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;-><init>(Ldev/local/hotspot/MusicService;J)V

    const-wide/16 v4, 0xdac

    invoke-virtual {v2, v3, v4, v5}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 151
    iget-object v2, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v3, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda4;

    invoke-direct {v3, p0, v0, v1}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda4;-><init>(Ldev/local/hotspot/MusicService;J)V

    const-wide/16 v0, 0x44c

    invoke-virtual {v2, v3, v0, v1}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 175
    const/4 v0, 0x1

    return v0

    .line 143
    :cond_1
    :goto_0
    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 144
    const/4 v0, 0x0

    return v0
.end method

.method private listen()V
    .locals 9

    .line 179
    nop

    .line 181
    const-wide/16 v0, 0x3b6

    const/4 v2, 0x0

    :try_start_0
    invoke-static {v0, v1}, Ljava/lang/Thread;->sleep(J)V

    .line 182
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v0, :cond_a

    iget-object v0, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, v0}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_0

    goto/16 :goto_2

    .line 183
    :cond_0
    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p0, v0}, Ldev/local/hotspot/MusicService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    invoke-static {v0}, Ldev/local/watchrecorder/LocalLink;->input(Landroid/media/AudioManager;)Landroid/media/AudioDeviceInfo;

    move-result-object v0

    .line 184
    new-instance v3, Landroid/media/AudioRecord;

    const/4 v7, 0x2

    const/16 v8, 0x3e80

    const/4 v4, 0x6

    const/16 v5, 0x3e80

    const/16 v6, 0x10

    invoke-direct/range {v3 .. v8}, Landroid/media/AudioRecord;-><init>(IIIII)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_1
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    .line 186
    :try_start_1
    invoke-virtual {v3, v0}, Landroid/media/AudioRecord;->setPreferredDevice(Landroid/media/AudioDeviceInfo;)Z

    move-result v1

    if-eqz v1, :cond_9

    .line 187
    invoke-virtual {v3}, Landroid/media/AudioRecord;->startRecording()V

    .line 188
    new-instance v1, Ldev/local/hotspot/MusicControls$Mic;

    invoke-direct {v1}, Ldev/local/hotspot/MusicControls$Mic;-><init>()V

    .line 189
    const/16 v2, 0x280

    new-array v4, v2, [B

    .line 190
    :goto_0
    iget-boolean v5, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v5, :cond_8

    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v5

    iget-wide v7, p0, Ldev/local/hotspot/MusicService;->switchingUntil:J

    cmp-long v5, v5, v7

    if-ltz v5, :cond_1

    iget-object v5, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, v5}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_8

    .line 191
    :cond_1
    const/4 v5, 0x0

    invoke-virtual {v3, v4, v5, v2}, Landroid/media/AudioRecord;->read([BII)I

    move-result v5

    .line 192
    invoke-virtual {v3}, Landroid/media/AudioRecord;->getRoutedDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v6

    .line 193
    invoke-virtual {v3}, Landroid/media/AudioRecord;->getActiveRecordingConfiguration()Landroid/media/AudioRecordingConfiguration;

    move-result-object v7

    .line 194
    if-lez v5, :cond_7

    if-eqz v6, :cond_7

    invoke-virtual {v6}, Landroid/media/AudioDeviceInfo;->getId()I

    move-result v6

    invoke-virtual {v0}, Landroid/media/AudioDeviceInfo;->getId()I

    move-result v8

    if-ne v6, v8, :cond_7

    if-eqz v7, :cond_2

    .line 195
    invoke-virtual {v7}, Landroid/media/AudioRecordingConfiguration;->isClientSilenced()Z

    move-result v6

    if-nez v6, :cond_7

    .line 196
    :cond_2
    if-ne v5, v2, :cond_6

    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v5

    iget-wide v7, p0, Ldev/local/hotspot/MusicService;->switchingUntil:J

    cmp-long v5, v5, v7

    if-gez v5, :cond_3

    goto :goto_1

    .line 200
    :cond_3
    invoke-virtual {v1, v4}, Ldev/local/hotspot/MusicControls$Mic;->frame([B)I

    move-result v5

    .line 201
    if-eqz v5, :cond_4

    iget v6, v1, Ldev/local/hotspot/MusicControls$Mic;->gestureMs:I

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v8, "Mute gesture ms="

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-static {v6}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 202
    :cond_4
    if-eqz v5, :cond_5

    iget-object v6, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v7, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda1;

    invoke-direct {v7, p0, v5}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/MusicService;I)V

    invoke-virtual {v6, v7}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 205
    :cond_5
    goto :goto_0

    .line 197
    :cond_6
    :goto_1
    const/16 v5, 0x64

    invoke-virtual {v1, v5}, Ldev/local/hotspot/MusicControls$Mic;->reset(I)V

    .line 198
    goto :goto_0

    .line 195
    :cond_7
    new-instance v0, Ljava/io/IOException;

    const-string v1, "Watch mic lost"

    invoke-direct {v0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_0
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 214
    :cond_8
    invoke-virtual {v3}, Landroid/media/AudioRecord;->release()V

    goto :goto_4

    .line 186
    :cond_9
    :try_start_2
    new-instance v0, Ljava/io/IOException;

    const-string v1, "Watch mic unavailable"

    invoke-direct {v0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_0
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    .line 214
    :catchall_0
    move-exception v0

    move-object v2, v3

    goto :goto_5

    .line 206
    :catch_0
    move-exception v0

    move-object v2, v3

    goto :goto_3

    .line 214
    :cond_a
    :goto_2
    nop

    .line 182
    return-void

    .line 214
    :catchall_1
    move-exception v0

    goto :goto_5

    .line 206
    :catch_1
    move-exception v0

    .line 207
    :goto_3
    :try_start_3
    const-string v1, "Hotspot123"

    const-string v3, "Mute controls unavailable"

    invoke-static {v1, v3, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 208
    iget-object v0, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda2;

    invoke-direct {v1, p0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda2;-><init>(Ldev/local/hotspot/MusicService;)V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    .line 214
    if-eqz v2, :cond_b

    invoke-virtual {v2}, Landroid/media/AudioRecord;->release()V

    .line 216
    :cond_b
    :goto_4
    return-void

    .line 214
    :goto_5
    if-eqz v2, :cond_c

    invoke-virtual {v2}, Landroid/media/AudioRecord;->release()V

    .line 215
    :cond_c
    throw v0
.end method

.method private notice()Landroid/app/Notification;
    .locals 5

    .line 36
    new-instance v0, Landroid/content/Intent;

    const-class v1, Ldev/local/hotspot/MusicService;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string v1, "stop"

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    iget-object v1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "music:"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 37
    invoke-static {v1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setData(Landroid/net/Uri;)Landroid/content/Intent;

    move-result-object v0

    const-string v1, "token"

    iget-object v2, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    .line 38
    new-instance v1, Landroid/app/Notification$Builder;

    const-string v2, "watch_music"

    invoke-direct {v1, p0, v2}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    .line 39
    const v2, 0x1080024

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setSmallIcon(I)Landroid/app/Notification$Builder;

    move-result-object v1

    const-string v2, "Spotify on CMF"

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setContentTitle(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 40
    iget-boolean v2, p0, Ldev/local/hotspot/MusicService;->monitor:Z

    if-eqz v2, :cond_0

    const-string v2, "Checking watch mic for Mute taps. No audio saved."

    goto :goto_0

    .line 41
    :cond_0
    const-string v2, "Watch mic unavailable. Use Spotify to pause."

    .line 40
    :goto_0
    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setContentText(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 42
    const/4 v2, 0x1

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setOngoing(Z)Landroid/app/Notification$Builder;

    move-result-object v1

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setOnlyAlertOnce(Z)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 43
    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setForegroundServiceBehavior(I)Landroid/app/Notification$Builder;

    move-result-object v1

    new-instance v2, Landroid/app/Notification$Action$Builder;

    .line 45
    const/4 v3, 0x0

    const/high16 v4, 0x4000000

    invoke-static {p0, v3, v0, v4}, Landroid/app/PendingIntent;->getService(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object v0

    const/4 v3, 0x0

    const-string v4, "Stop"

    invoke-direct {v2, v3, v4, v0}, Landroid/app/Notification$Action$Builder;-><init>(Landroid/graphics/drawable/Icon;Ljava/lang/CharSequence;Landroid/app/PendingIntent;)V

    invoke-virtual {v2}, Landroid/app/Notification$Action$Builder;->build()Landroid/app/Notification$Action;

    move-result-object v0

    .line 44
    invoke-virtual {v1, v0}, Landroid/app/Notification$Builder;->addAction(Landroid/app/Notification$Action;)Landroid/app/Notification$Builder;

    move-result-object v0

    .line 46
    invoke-virtual {v0}, Landroid/app/Notification$Builder;->build()Landroid/app/Notification;

    move-result-object v0

    .line 38
    return-object v0
.end method

.method private static now()J
    .locals 2

    .line 31
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    return-wide v0
.end method

.method private openVoiceOutput()V
    .locals 5
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 115
    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p0, v0}, Ldev/local/hotspot/MusicService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    invoke-virtual {v0}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v0

    .line 116
    invoke-static {v0}, Ldev/local/hotspot/Music;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v1

    if-nez v1, :cond_0

    return-void

    .line 117
    :cond_0
    new-instance v1, Landroid/media/AudioTrack$Builder;

    invoke-direct {v1}, Landroid/media/AudioTrack$Builder;-><init>()V

    new-instance v2, Landroid/media/AudioAttributes$Builder;

    invoke-direct {v2}, Landroid/media/AudioAttributes$Builder;-><init>()V

    .line 119
    const/4 v3, 0x2

    invoke-virtual {v2, v3}, Landroid/media/AudioAttributes$Builder;->setUsage(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v2

    .line 120
    const/4 v4, 0x1

    invoke-virtual {v2, v4}, Landroid/media/AudioAttributes$Builder;->setContentType(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/AudioAttributes$Builder;->build()Landroid/media/AudioAttributes;

    move-result-object v2

    .line 118
    invoke-virtual {v1, v2}, Landroid/media/AudioTrack$Builder;->setAudioAttributes(Landroid/media/AudioAttributes;)Landroid/media/AudioTrack$Builder;

    move-result-object v1

    new-instance v2, Landroid/media/AudioFormat$Builder;

    invoke-direct {v2}, Landroid/media/AudioFormat$Builder;-><init>()V

    .line 121
    const/16 v4, 0x3e80

    invoke-virtual {v2, v4}, Landroid/media/AudioFormat$Builder;->setSampleRate(I)Landroid/media/AudioFormat$Builder;

    move-result-object v2

    .line 122
    invoke-virtual {v2, v3}, Landroid/media/AudioFormat$Builder;->setEncoding(I)Landroid/media/AudioFormat$Builder;

    move-result-object v2

    .line 123
    const/4 v3, 0x4

    invoke-virtual {v2, v3}, Landroid/media/AudioFormat$Builder;->setChannelMask(I)Landroid/media/AudioFormat$Builder;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/AudioFormat$Builder;->build()Landroid/media/AudioFormat;

    move-result-object v2

    .line 121
    invoke-virtual {v1, v2}, Landroid/media/AudioTrack$Builder;->setAudioFormat(Landroid/media/AudioFormat;)Landroid/media/AudioTrack$Builder;

    move-result-object v1

    .line 124
    const/4 v2, 0x0

    invoke-virtual {v1, v2}, Landroid/media/AudioTrack$Builder;->setTransferMode(I)Landroid/media/AudioTrack$Builder;

    move-result-object v1

    invoke-virtual {v1, v4}, Landroid/media/AudioTrack$Builder;->setBufferSizeInBytes(I)Landroid/media/AudioTrack$Builder;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/AudioTrack$Builder;->build()Landroid/media/AudioTrack;

    move-result-object v1

    iput-object v1, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    .line 125
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    invoke-virtual {v1, v0}, Landroid/media/AudioTrack;->setPreferredDevice(Landroid/media/AudioDeviceInfo;)Z

    move-result v0

    if-eqz v0, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    new-array v1, v4, [B

    invoke-virtual {v0, v1, v2, v4}, Landroid/media/AudioTrack;->write([BII)I

    move-result v0

    if-ne v0, v4, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    .line 126
    const/16 v1, 0x1f40

    const/4 v3, -0x1

    invoke-virtual {v0, v2, v1, v3}, Landroid/media/AudioTrack;->setLoopPoints(III)I

    move-result v0

    if-nez v0, :cond_1

    .line 128
    iget-object v0, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    invoke-virtual {v0}, Landroid/media/AudioTrack;->play()V

    .line 129
    iget-object v0, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda5;

    invoke-direct {v1, p0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda5;-><init>(Ldev/local/hotspot/MusicService;)V

    const-wide/16 v2, 0x320

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 132
    return-void

    .line 127
    :cond_1
    new-instance v0, Ljava/io/IOException;

    const-string v1, "CMF voice path failed"

    invoke-direct {v0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0
.end method

.method private run()V
    .locals 6

    .line 82
    const-string v0, "Music stopped"

    .line 84
    :try_start_0
    new-instance v1, Ljava/io/File;

    invoke-virtual {p0}, Ldev/local/hotspot/MusicService;->getFilesDir()Ljava/io/File;

    move-result-object v2

    iget-object v3, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-direct {v1, v2, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 85
    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v2

    const-wide/16 v4, 0x1964

    add-long/2addr v2, v4

    .line 86
    :goto_0
    iget-boolean v4, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v4, :cond_0

    invoke-virtual {v1}, Ljava/io/File;->exists()Z

    move-result v4

    if-nez v4, :cond_0

    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v4

    cmp-long v4, v4, v2

    if-gez v4, :cond_0

    const-wide/16 v4, 0x3c

    invoke-static {v4, v5}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_0

    .line 87
    :cond_0
    iget-boolean v2, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v2, :cond_4

    invoke-virtual {v1}, Ljava/io/File;->exists()Z

    move-result v1

    if-nez v1, :cond_1

    goto :goto_2

    .line 88
    :cond_1
    invoke-virtual {p0}, Ldev/local/hotspot/MusicService;->getApplicationInfo()Landroid/content/pm/ApplicationInfo;

    move-result-object v1

    iget-object v1, v1, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    iget-object v2, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {v1, v2}, Ldev/local/macros/ProfileReset;->command(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    const/16 v2, 0xfa0

    invoke-static {v1, v2}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    .line 89
    iget-boolean v1, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v1, :cond_3

    iget-object v1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, v1}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_2

    goto :goto_1

    .line 90
    :cond_2
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda7;

    invoke-direct {v2, p0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda7;-><init>(Ldev/local/hotspot/MusicService;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 97
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->commands:Ljava/io/File;

    invoke-static {p0, v1}, Ldev/local/hotspot/Music;->run(Landroid/content/Context;Ljava/io/File;)Ljava/lang/String;

    move-result-object v0
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 102
    nop

    .line 103
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;

    invoke-direct {v2, p0, v0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/MusicService;Ljava/lang/String;)V

    goto :goto_3

    .line 102
    :cond_3
    :goto_1
    nop

    .line 103
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;

    invoke-direct {v2, p0, v0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/MusicService;Ljava/lang/String;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 89
    return-void

    .line 102
    :cond_4
    :goto_2
    nop

    .line 103
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;

    invoke-direct {v2, p0, v0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/MusicService;Ljava/lang/String;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 87
    return-void

    .line 102
    :catchall_0
    move-exception v1

    goto :goto_4

    .line 98
    :catch_0
    move-exception v1

    .line 99
    :try_start_1
    const-string v2, "Hotspot123"

    const-string v3, "Music helper failed"

    invoke-static {v2, v3, v1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 100
    const-string v0, "Music: controller unavailable"
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 102
    nop

    .line 103
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;

    invoke-direct {v2, p0, v0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/MusicService;Ljava/lang/String;)V

    :goto_3
    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 109
    nop

    .line 110
    return-void

    .line 103
    :goto_4
    iget-object v2, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v3, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;

    invoke-direct {v3, p0, v0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/MusicService;Ljava/lang/String;)V

    invoke-virtual {v2, v3}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 109
    throw v1
.end method

.method private send(I)V
    .locals 1

    .line 136
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 137
    :cond_0
    :try_start_0
    iget-object v0, p0, Ldev/local/hotspot/MusicService;->output:Ljava/io/FileOutputStream;

    invoke-virtual {v0, p1}, Ljava/io/FileOutputStream;->write(I)V
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    .line 138
    goto :goto_0

    :catch_0
    move-exception p1

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 139
    :goto_0
    return-void
.end method


# virtual methods
.method synthetic lambda$hangup$0$dev-local-hotspot-MusicService(J)V
    .locals 2

    .line 150
    iget-wide v0, p0, Ldev/local/hotspot/MusicService;->pendingEnd:J

    cmp-long p1, v0, p1

    if-nez p1, :cond_0

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    :cond_0
    return-void
.end method

.method synthetic lambda$hangup$1$dev-local-hotspot-MusicService(J)V
    .locals 2

    .line 152
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 153
    :cond_0
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, p1, p2}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/MusicService;J)V

    const-string p1, "music-end"

    invoke-direct {v0, v1, p1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 173
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 174
    return-void
.end method

.method synthetic lambda$hangup$2$dev-local-hotspot-MusicService(J)V
    .locals 2

    .line 154
    nop

    .line 156
    :try_start_0
    const-string v0, "dumpsys bluetooth_manager | grep -E \'^[0-9-]+ [0-9:.]+--HFSI-processHangupCall : \' | tail -12"

    const/16 v1, 0x7d0

    invoke-static {v0, v1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v0

    .line 158
    invoke-static {v0, p1, p2}, Ldev/local/hotspot/MusicControls;->singleEnd(Ljava/lang/String;J)Z

    move-result p1
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    .line 159
    goto :goto_0

    :catch_0
    move-exception p1

    const-string p1, "End count unavailable"

    invoke-static {p1}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    const/4 p1, 0x0

    .line 160
    :goto_0
    nop

    .line 161
    iget-object p2, p0, Ldev/local/hotspot/MusicService;->main:Landroid/os/Handler;

    new-instance v0, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda8;

    invoke-direct {v0, p0, p1}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda8;-><init>(Ldev/local/hotspot/MusicService;Z)V

    invoke-virtual {p2, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 173
    return-void
.end method

.method synthetic lambda$hangup$3$dev-local-hotspot-MusicService(Z)V
    .locals 4

    .line 162
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 163
    :cond_0
    if-eqz p1, :cond_2

    iget-object p1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, p1}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_1

    goto :goto_0

    .line 168
    :cond_1
    const-wide/16 v0, 0x0

    iput-wide v0, p0, Ldev/local/hotspot/MusicService;->pendingEnd:J

    .line 169
    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v0

    const-wide/16 v2, 0x4b0

    add-long/2addr v0, v2

    iput-wide v0, p0, Ldev/local/hotspot/MusicService;->switchingUntil:J

    .line 170
    iget-object p1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, p1}, Ldev/local/watchrecorder/LocalLink;->replaceMusic(Landroid/content/Context;Ljava/lang/String;)V

    .line 171
    const/16 p1, 0x42

    invoke-direct {p0, p1}, Ldev/local/hotspot/MusicService;->send(I)V

    .line 172
    return-void

    .line 164
    :cond_2
    :goto_0
    const-string p1, "End stop"

    invoke-static {p1}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 165
    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 166
    return-void
.end method

.method synthetic lambda$listen$0$dev-local-hotspot-MusicService(I)V
    .locals 4

    .line 203
    invoke-static {}, Ldev/local/hotspot/MusicService;->now()J

    move-result-wide v0

    iget-wide v2, p0, Ldev/local/hotspot/MusicService;->switchingUntil:J

    cmp-long v0, v0, v2

    if-ltz v0, :cond_0

    iget-object v0, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-static {p0, v0}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-direct {p0, p1}, Ldev/local/hotspot/MusicService;->send(I)V

    .line 204
    :cond_0
    return-void
.end method

.method synthetic lambda$listen$1$dev-local-hotspot-MusicService()V
    .locals 3

    .line 209
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 210
    :cond_0
    const/4 v0, 0x0

    iput-boolean v0, p0, Ldev/local/hotspot/MusicService;->monitor:Z

    .line 211
    const-class v0, Landroid/app/NotificationManager;

    invoke-virtual {p0, v0}, Ldev/local/hotspot/MusicService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/NotificationManager;

    const/16 v1, 0x65

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->notice()Landroid/app/Notification;

    move-result-object v2

    invoke-virtual {v0, v1, v2}, Landroid/app/NotificationManager;->notify(ILandroid/app/Notification;)V

    .line 212
    return-void
.end method

.method synthetic lambda$openVoiceOutput$0$dev-local-hotspot-MusicService()V
    .locals 3

    .line 130
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v0, :cond_0

    iget-object v0, p0, Ldev/local/hotspot/MusicService;->voice:Landroid/media/AudioTrack;

    invoke-virtual {v0}, Landroid/media/AudioTrack;->getRoutedDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Music;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "voice on watch="

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 131
    :cond_0
    return-void
.end method

.method synthetic lambda$run$0$dev-local-hotspot-MusicService()V
    .locals 3

    .line 91
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 92
    :cond_0
    const/4 v0, 0x1

    iput-boolean v0, p0, Ldev/local/hotspot/MusicService;->connected:Z

    .line 93
    :try_start_0
    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->openVoiceOutput()V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 94
    goto :goto_0

    :catch_0
    move-exception v0

    const-string v1, "Hotspot123"

    const-string v2, "Watch voice output unavailable"

    invoke-static {v1, v2, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 95
    :goto_0
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->monitor:Z

    if-eqz v0, :cond_1

    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda9;

    invoke-direct {v1, p0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda9;-><init>(Ldev/local/hotspot/MusicService;)V

    const-string v2, "music-mute"

    invoke-direct {v0, v1, v2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 96
    :cond_1
    return-void
.end method

.method synthetic lambda$run$1$dev-local-hotspot-MusicService(Ljava/lang/String;)V
    .locals 1

    .line 104
    iget-boolean v0, p0, Ldev/local/hotspot/MusicService;->stopped:Z

    if-nez v0, :cond_0

    const-string v0, "Music:"

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    .line 105
    const/4 v0, 0x1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 106
    :cond_0
    invoke-static {p1}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 107
    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 108
    return-void
.end method

.method public onBind(Landroid/content/Intent;)Landroid/os/IBinder;
    .locals 0

    .line 33
    const/4 p1, 0x0

    return-object p1
.end method

.method public onDestroy()V
    .locals 1

    .line 234
    iget-object v0, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    if-eqz v0, :cond_0

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 235
    :cond_0
    invoke-super {p0}, Landroid/app/Service;->onDestroy()V

    .line 236
    return-void
.end method

.method public onStartCommand(Landroid/content/Intent;II)I
    .locals 3

    .line 50
    const-string p2, "watch_music"

    if-nez p1, :cond_0

    const/4 v0, 0x0

    goto :goto_0

    :cond_0
    const-string v0, "token"

    invoke-virtual {p1, v0}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 51
    :goto_0
    iget-object v1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    const/4 v2, 0x2

    if-eqz v1, :cond_2

    .line 52
    iget-object p2, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    invoke-virtual {p2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_1

    const-string p2, "stop"

    invoke-virtual {p1}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_1

    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 53
    :cond_1
    return v2

    .line 55
    :cond_2
    if-eqz v0, :cond_6

    const-string v1, "music-[a-f0-9-]{36}"

    invoke-virtual {v0, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_6

    invoke-virtual {p1}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p1

    if-eqz p1, :cond_3

    goto/16 :goto_3

    .line 59
    :cond_3
    iput-object v0, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    .line 61
    :try_start_0
    const-class p1, Landroid/app/NotificationManager;

    invoke-virtual {p0, p1}, Ldev/local/hotspot/MusicService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/app/NotificationManager;

    .line 62
    new-instance p3, Landroid/app/NotificationChannel;

    const-string v0, "Watch music"

    invoke-direct {p3, p2, v0, v2}, Landroid/app/NotificationChannel;-><init>(Ljava/lang/String;Ljava/lang/CharSequence;I)V

    invoke-virtual {p1, p3}, Landroid/app/NotificationManager;->createNotificationChannel(Landroid/app/NotificationChannel;)V

    .line 63
    const-string p3, "android.permission.RECORD_AUDIO"

    invoke-virtual {p0, p3}, Ldev/local/hotspot/MusicService;->checkSelfPermission(Ljava/lang/String;)I

    move-result p3

    const/4 v0, 0x1

    const/4 v1, 0x0

    if-nez p3, :cond_4

    .line 64
    invoke-virtual {p1}, Landroid/app/NotificationManager;->areNotificationsEnabled()Z

    move-result p3

    if-eqz p3, :cond_4

    .line 65
    invoke-virtual {p1, p2}, Landroid/app/NotificationManager;->getNotificationChannel(Ljava/lang/String;)Landroid/app/NotificationChannel;

    move-result-object p1

    invoke-virtual {p1}, Landroid/app/NotificationChannel;->getImportance()I

    move-result p1

    if-eqz p1, :cond_4

    move p1, v0

    goto :goto_1

    :cond_4
    move p1, v1

    :goto_1
    iput-boolean p1, p0, Ldev/local/hotspot/MusicService;->monitor:Z

    .line 66
    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->notice()Landroid/app/Notification;

    move-result-object p1

    .line 67
    iget-boolean p2, p0, Ldev/local/hotspot/MusicService;->monitor:Z

    if-eqz p2, :cond_5

    const/16 v1, 0x80

    :cond_5
    const/4 p2, 0x4

    or-int/2addr p2, v1

    .line 66
    const/16 p3, 0x65

    invoke-virtual {p0, p3, p1, p2}, Ldev/local/hotspot/MusicService;->startForeground(ILandroid/app/Notification;I)V

    .line 68
    const-class p1, Landroid/os/PowerManager;

    invoke-virtual {p0, p1}, Ldev/local/hotspot/MusicService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/os/PowerManager;

    const-string p2, "CMF:Music"

    invoke-virtual {p1, v0, p2}, Landroid/os/PowerManager;->newWakeLock(ILjava/lang/String;)Landroid/os/PowerManager$WakeLock;

    move-result-object p1

    iput-object p1, p0, Ldev/local/hotspot/MusicService;->cpu:Landroid/os/PowerManager$WakeLock;

    .line 69
    iget-object p1, p0, Ldev/local/hotspot/MusicService;->cpu:Landroid/os/PowerManager$WakeLock;

    const-wide/32 p2, 0x5268310

    invoke-virtual {p1, p2, p3}, Landroid/os/PowerManager$WakeLock;->acquire(J)V

    .line 70
    new-instance p1, Ljava/io/File;

    invoke-virtual {p0}, Ldev/local/hotspot/MusicService;->getFilesDir()Ljava/io/File;

    move-result-object p2

    iget-object p3, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    const-string v0, ".buttons"

    invoke-virtual {p3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-direct {p1, p2, p3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    iput-object p1, p0, Ldev/local/hotspot/MusicService;->commands:Ljava/io/File;

    .line 71
    new-instance p1, Ljava/io/FileOutputStream;

    iget-object p2, p0, Ldev/local/hotspot/MusicService;->commands:Ljava/io/File;

    invoke-direct {p1, p2}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    iput-object p1, p0, Ldev/local/hotspot/MusicService;->output:Ljava/io/FileOutputStream;

    .line 72
    iget-object p1, p0, Ldev/local/hotspot/MusicService;->token:Ljava/lang/String;

    const-string p2, "1"

    new-instance p3, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda10;

    invoke-direct {p3, p0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda10;-><init>(Ldev/local/hotspot/MusicService;)V

    invoke-static {p0, p1, p2, p3}, Ldev/local/watchrecorder/LocalLink;->begin(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/BooleanSupplier;)V

    .line 73
    new-instance p1, Ljava/lang/Thread;

    new-instance p2, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda11;

    invoke-direct {p2, p0}, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda11;-><init>(Ldev/local/hotspot/MusicService;)V

    const-string p3, "watch-music"

    invoke-direct {p1, p2, p3}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Thread;->start()V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 77
    goto :goto_2

    .line 74
    :catch_0
    move-exception p1

    .line 75
    const-string p2, "Hotspot123"

    const-string p3, "Music setup failed"

    invoke-static {p2, p3, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 76
    invoke-direct {p0}, Ldev/local/hotspot/MusicService;->finish()V

    .line 78
    :goto_2
    return v2

    .line 56
    :cond_6
    :goto_3
    invoke-virtual {p0, p3}, Ldev/local/hotspot/MusicService;->stopSelf(I)V

    .line 57
    return v2
.end method
