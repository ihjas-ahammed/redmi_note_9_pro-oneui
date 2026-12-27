.class final Ldev/local/hotspot/Chime;
.super Ljava/lang/Object;
.source "Chime.java"


# static fields
.field static final RATE:I = 0x5622


# direct methods
.method constructor <init>()V
    .locals 0

    .line 11
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static fail(Landroid/content/Context;)V
    .locals 4

    .line 15
    const/4 v0, 0x1

    new-array v0, v0, [D

    const-wide v1, 0x4068800000000000L    # 196.0

    const/4 v3, 0x0

    aput-wide v1, v0, v3

    const-wide/16 v1, 0x0

    invoke-static {p0, v0, v1, v2}, Ldev/local/hotspot/Chime;->play(Landroid/content/Context;[DD)V

    return-void
.end method

.method static ok(Landroid/content/Context;)V
    .locals 3

    .line 14
    const/4 v0, 0x2

    new-array v0, v0, [D

    fill-array-data v0, :array_0

    const-wide v1, 0x3fbc28f5c28f5c29L    # 0.11

    invoke-static {p0, v0, v1, v2}, Ldev/local/hotspot/Chime;->play(Landroid/content/Context;[DD)V

    return-void

    nop

    :array_0
    .array-data 8
        0x4088800000000000L    # 784.0
        0x40925c0000000000L    # 1175.0
    .end array-data
.end method

.method private static play(Landroid/content/Context;[DD)V
    .locals 21

    .line 23
    move-object/from16 v0, p1

    const-string v1, "Hotspot123"

    .line 24
    nop

    .line 25
    nop

    .line 27
    const/4 v2, 0x0

    :try_start_0
    const-string v5, "audio"

    move-object/from16 v6, p0

    invoke-virtual {v6, v5}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/media/AudioManager;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    .line 30
    const/4 v2, 0x0

    :goto_0
    const/16 v6, 0x32

    const/4 v7, 0x1

    if-ge v2, v6, :cond_1

    .line 31
    :try_start_1
    invoke-virtual {v5}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v6

    invoke-static {v6}, Ldev/local/hotspot/Chime;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v6

    if-eqz v6, :cond_0

    .line 32
    const-wide/16 v8, 0x28a

    invoke-static {v8, v9}, Ljava/lang/Thread;->sleep(J)V

    .line 33
    invoke-virtual {v5}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v6

    invoke-static {v6}, Ldev/local/hotspot/Chime;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v6

    if-eqz v6, :cond_0

    move v2, v7

    goto :goto_1

    .line 35
    :cond_0
    const-wide/16 v6, 0x64

    invoke-static {v6, v7}, Ljava/lang/Thread;->sleep(J)V

    .line 30
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    .line 66
    :catchall_0
    move-exception v0

    move-object v2, v5

    goto/16 :goto_5

    .line 30
    :cond_1
    const/4 v2, 0x0

    .line 37
    :goto_1
    if-nez v2, :cond_2

    const-string v0, "chime: watch unavailable"

    invoke-static {v1, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 68
    nop

    .line 37
    return-void

    .line 38
    :cond_2
    nop

    .line 39
    const-wide v8, 0x40bb900000000000L    # 7056.0

    double-to-int v2, v8

    const-wide v8, 0x40d5888000000000L    # 22050.0

    mul-double v10, p2, v8

    double-to-int v6, v10

    .line 40
    array-length v10, v0

    sub-int/2addr v10, v7

    mul-int/2addr v10, v6

    add-int/2addr v10, v2

    .line 41
    new-array v11, v10, [D

    .line 42
    const/4 v12, 0x0

    :goto_2
    array-length v13, v0

    if-ge v12, v13, :cond_4

    .line 43
    mul-int v13, v12, v6

    .line 44
    const/4 v14, 0x0

    :goto_3
    if-ge v14, v2, :cond_3

    .line 45
    move-wide v15, v8

    int-to-double v8, v14

    move-wide/from16 p2, v8

    div-double v7, p2, v15

    .line 46
    const-wide v17, 0x406089999999999aL    # 132.3

    div-double v3, p2, v17

    move/from16 p2, v10

    const-wide/high16 v9, 0x3ff0000000000000L    # 1.0

    invoke-static {v9, v10, v3, v4}, Ljava/lang/Math;->min(DD)D

    move-result-wide v3

    neg-double v9, v7

    const-wide/high16 v17, 0x4026000000000000L    # 11.0

    mul-double v9, v9, v17

    invoke-static {v9, v10}, Ljava/lang/Math;->exp(D)D

    move-result-wide v9

    mul-double/2addr v3, v9

    .line 47
    aget-wide v9, v0, v12

    const-wide v17, 0x401921fb54442d18L    # 6.283185307179586

    mul-double v9, v9, v17

    mul-double/2addr v9, v7

    invoke-static {v9, v10}, Ljava/lang/Math;->sin(D)D

    move-result-wide v9

    aget-wide v19, v0, v12

    mul-double v19, v19, v17

    const-wide/high16 v17, 0x4000000000000000L    # 2.0

    mul-double v19, v19, v17

    mul-double v19, v19, v7

    invoke-static/range {v19 .. v20}, Ljava/lang/Math;->sin(D)D

    move-result-wide v7

    const-wide/high16 v17, 0x3fd0000000000000L    # 0.25

    mul-double v7, v7, v17

    add-double/2addr v9, v7

    .line 48
    add-int v7, v13, v14

    aget-wide v17, v11, v7

    mul-double/2addr v9, v3

    add-double v17, v17, v9

    aput-wide v17, v11, v7

    .line 44
    add-int/lit8 v14, v14, 0x1

    move/from16 v10, p2

    move-wide v8, v15

    const/4 v7, 0x1

    goto :goto_3

    .line 42
    :cond_3
    move-wide v15, v8

    move/from16 p2, v10

    add-int/lit8 v12, v12, 0x1

    const/4 v7, 0x1

    goto :goto_2

    .line 51
    :cond_4
    move-wide v15, v8

    move/from16 p2, v10

    new-array v0, v10, [S

    .line 52
    const/4 v9, 0x0

    :goto_4
    if-ge v9, v10, :cond_5

    aget-wide v2, v11, v9

    const-wide v6, 0x40b2430000000000L    # 4675.0

    mul-double/2addr v2, v6

    const-wide v6, 0x40dfffc000000000L    # 32767.0

    invoke-static {v6, v7, v2, v3}, Ljava/lang/Math;->min(DD)D

    move-result-wide v2

    const-wide v6, -0x3f20004000000000L    # -32767.0

    invoke-static {v6, v7, v2, v3}, Ljava/lang/Math;->max(DD)D

    move-result-wide v2

    double-to-int v2, v2

    int-to-short v2, v2

    aput-short v2, v0, v9

    add-int/lit8 v9, v9, 0x1

    goto :goto_4

    .line 54
    :cond_5
    const/4 v9, 0x0

    invoke-virtual {v5, v9}, Landroid/media/AudioManager;->getStreamVolume(I)I

    move-result v4
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 55
    :try_start_2
    invoke-virtual {v5, v9}, Landroid/media/AudioManager;->getStreamMaxVolume(I)I

    move-result v2

    .line 56
    int-to-float v3, v2

    const v6, 0x3e4ccccd    # 0.2f

    mul-float/2addr v3, v6

    invoke-static {v3}, Ljava/lang/Math;->round(F)I

    move-result v3

    const/4 v6, 0x1

    invoke-static {v6, v3}, Ljava/lang/Math;->max(II)I

    move-result v3

    const/4 v9, 0x0

    invoke-virtual {v5, v9, v3, v9}, Landroid/media/AudioManager;->setStreamVolume(III)V

    .line 57
    invoke-virtual {v5, v9}, Landroid/media/AudioManager;->getStreamVolume(I)I

    move-result v3

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    const-string v7, "chime call volume "

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v6

    const-string v7, "/"

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v6, " -> "

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v1, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 58
    new-instance v2, Landroid/media/AudioTrack$Builder;

    invoke-direct {v2}, Landroid/media/AudioTrack$Builder;-><init>()V

    new-instance v3, Landroid/media/AudioAttributes$Builder;

    invoke-direct {v3}, Landroid/media/AudioAttributes$Builder;-><init>()V

    .line 59
    const/4 v6, 0x2

    invoke-virtual {v3, v6}, Landroid/media/AudioAttributes$Builder;->setUsage(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v3

    const/4 v7, 0x1

    invoke-virtual {v3, v7}, Landroid/media/AudioAttributes$Builder;->setContentType(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v3

    invoke-virtual {v3}, Landroid/media/AudioAttributes$Builder;->build()Landroid/media/AudioAttributes;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/media/AudioTrack$Builder;->setAudioAttributes(Landroid/media/AudioAttributes;)Landroid/media/AudioTrack$Builder;

    move-result-object v2

    new-instance v3, Landroid/media/AudioFormat$Builder;

    invoke-direct {v3}, Landroid/media/AudioFormat$Builder;-><init>()V

    .line 60
    invoke-virtual {v3, v6}, Landroid/media/AudioFormat$Builder;->setEncoding(I)Landroid/media/AudioFormat$Builder;

    move-result-object v3

    const/16 v6, 0x5622

    invoke-virtual {v3, v6}, Landroid/media/AudioFormat$Builder;->setSampleRate(I)Landroid/media/AudioFormat$Builder;

    move-result-object v3

    const/4 v6, 0x4

    invoke-virtual {v3, v6}, Landroid/media/AudioFormat$Builder;->setChannelMask(I)Landroid/media/AudioFormat$Builder;

    move-result-object v3

    invoke-virtual {v3}, Landroid/media/AudioFormat$Builder;->build()Landroid/media/AudioFormat;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/media/AudioTrack$Builder;->setAudioFormat(Landroid/media/AudioFormat;)Landroid/media/AudioTrack$Builder;

    move-result-object v2

    mul-int/lit8 v3, v10, 0x2

    .line 61
    invoke-virtual {v2, v3}, Landroid/media/AudioTrack$Builder;->setBufferSizeInBytes(I)Landroid/media/AudioTrack$Builder;

    move-result-object v2

    const/4 v9, 0x0

    invoke-virtual {v2, v9}, Landroid/media/AudioTrack$Builder;->setTransferMode(I)Landroid/media/AudioTrack$Builder;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/AudioTrack$Builder;->build()Landroid/media/AudioTrack;

    move-result-object v2

    .line 62
    invoke-virtual {v2, v0, v9, v10}, Landroid/media/AudioTrack;->write([SII)I

    .line 63
    invoke-virtual {v2}, Landroid/media/AudioTrack;->play()V

    .line 64
    const-wide v6, 0x408f400000000000L    # 1000.0

    int-to-double v10, v10

    mul-double/2addr v10, v6

    div-double/2addr v10, v15

    double-to-long v6, v10

    const-wide/16 v10, 0x96

    add-long/2addr v6, v10

    invoke-static {v6, v7}, Ljava/lang/Thread;->sleep(J)V

    .line 65
    invoke-virtual {v2}, Landroid/media/AudioTrack;->release()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    .line 68
    if-eqz v5, :cond_6

    if-ltz v4, :cond_6

    const/4 v9, 0x0

    :try_start_3
    invoke-virtual {v5, v9, v4, v9}, Landroid/media/AudioManager;->setStreamVolume(III)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_3

    goto :goto_7

    .line 66
    :catchall_1
    move-exception v0

    move-object v2, v5

    goto :goto_6

    :catchall_2
    move-exception v0

    :goto_5
    const/4 v4, -0x1

    :goto_6
    :try_start_4
    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "chime: "

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v1, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_4

    .line 68
    if-eqz v2, :cond_6

    if-ltz v4, :cond_6

    const/4 v9, 0x0

    :try_start_5
    invoke-virtual {v2, v9, v4, v9}, Landroid/media/AudioManager;->setStreamVolume(III)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_3

    goto :goto_7

    :catchall_3
    move-exception v0

    .line 69
    nop

    .line 70
    :cond_6
    :goto_7
    return-void

    .line 68
    :catchall_4
    move-exception v0

    move-object v1, v0

    if-eqz v2, :cond_7

    if-ltz v4, :cond_7

    const/4 v9, 0x0

    :try_start_6
    invoke-virtual {v2, v9, v4, v9}, Landroid/media/AudioManager;->setStreamVolume(III)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_5

    goto :goto_8

    :catchall_5
    move-exception v0

    .line 69
    :cond_7
    :goto_8
    throw v1
.end method

.method private static watch(Landroid/media/AudioDeviceInfo;)Z
    .locals 2

    .line 18
    if-eqz p0, :cond_0

    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getType()I

    move-result v0

    const/4 v1, 0x7

    if-ne v0, v1, :cond_0

    .line 19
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

    .line 18
    :goto_0
    return p0
.end method
