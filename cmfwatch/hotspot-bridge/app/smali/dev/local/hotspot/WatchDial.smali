.class final enum Ldev/local/hotspot/WatchDial;
.super Ljava/lang/Enum;
.source "WatchDial.java"


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Ldev/local/hotspot/WatchDial;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Ldev/local/hotspot/WatchDial;

.field public static final enum MUSIC:Ldev/local/hotspot/WatchDial;

.field public static final enum SLIDES:Ldev/local/hotspot/WatchDial;


# instance fields
.field final label:Ljava/lang/String;

.field final prefix:Ljava/lang/String;

.field final service:Ljava/lang/String;


# direct methods
.method private static synthetic $values()[Ldev/local/hotspot/WatchDial;
    .locals 2

    .line 11
    sget-object v0, Ldev/local/hotspot/WatchDial;->MUSIC:Ldev/local/hotspot/WatchDial;

    sget-object v1, Ldev/local/hotspot/WatchDial;->SLIDES:Ldev/local/hotspot/WatchDial;

    filled-new-array {v0, v1}, [Ldev/local/hotspot/WatchDial;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 7

    .line 12
    new-instance v0, Ldev/local/hotspot/WatchDial;

    const-string v4, "music-"

    const-string v5, "MusicService"

    const-string v1, "MUSIC"

    const/4 v2, 0x0

    const-string v3, "Music"

    invoke-direct/range {v0 .. v5}, Ldev/local/hotspot/WatchDial;-><init>(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    sput-object v0, Ldev/local/hotspot/WatchDial;->MUSIC:Ldev/local/hotspot/WatchDial;

    .line 13
    new-instance v1, Ldev/local/hotspot/WatchDial;

    const-string v5, "slides-"

    const-string v6, "PresenterService"

    const-string v2, "SLIDES"

    const/4 v3, 0x1

    const-string v4, "Presenter"

    invoke-direct/range {v1 .. v6}, Ldev/local/hotspot/WatchDial;-><init>(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    sput-object v1, Ldev/local/hotspot/WatchDial;->SLIDES:Ldev/local/hotspot/WatchDial;

    .line 11
    invoke-static {}, Ldev/local/hotspot/WatchDial;->$values()[Ldev/local/hotspot/WatchDial;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/WatchDial;->$VALUES:[Ldev/local/hotspot/WatchDial;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000,
            0x1000,
            0x0,
            0x0,
            0x0
        }
        names = {
            null,
            null,
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ")V"
        }
    .end annotation

    .line 17
    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    .line 18
    iput-object p3, p0, Ldev/local/hotspot/WatchDial;->label:Ljava/lang/String;

    .line 19
    iput-object p4, p0, Ldev/local/hotspot/WatchDial;->prefix:Ljava/lang/String;

    .line 20
    iput-object p5, p0, Ldev/local/hotspot/WatchDial;->service:Ljava/lang/String;

    .line 21
    return-void
.end method

.method static forCode(Ljava/lang/String;)Ldev/local/hotspot/WatchDial;
    .locals 1

    .line 24
    const-string v0, "1"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    sget-object p0, Ldev/local/hotspot/WatchDial;->MUSIC:Ldev/local/hotspot/WatchDial;

    return-object p0

    .line 25
    :cond_0
    const-string v0, "8"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    sget-object p0, Ldev/local/hotspot/WatchDial;->SLIDES:Ldev/local/hotspot/WatchDial;

    return-object p0

    .line 26
    :cond_1
    const/4 p0, 0x0

    return-object p0
.end method

.method static synthetic lambda$connect$0(Ljava/lang/String;)V
    .locals 0

    .line 48
    invoke-static {p0}, Ldev/local/watchrecorder/LocalLink;->stop(Ljava/lang/String;)V

    return-void
.end method

.method private static now()J
    .locals 2

    .line 29
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    return-wide v0
.end method

.method public static valueOf(Ljava/lang/String;)Ldev/local/hotspot/WatchDial;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    .line 11
    const-class v0, Ldev/local/hotspot/WatchDial;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Ldev/local/hotspot/WatchDial;

    return-object p0
.end method

.method public static values()[Ldev/local/hotspot/WatchDial;
    .locals 1

    .line 11
    sget-object v0, Ldev/local/hotspot/WatchDial;->$VALUES:[Ldev/local/hotspot/WatchDial;

    invoke-virtual {v0}, [Ldev/local/hotspot/WatchDial;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Ldev/local/hotspot/WatchDial;

    return-object v0
.end method


# virtual methods
.method connect(Landroid/content/Context;)Ljava/lang/String;
    .locals 12
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 32
    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    .line 33
    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v1

    const-wide/16 v3, 0x157c

    add-long/2addr v1, v3

    const-wide/16 v3, 0x0

    move-wide v5, v3

    .line 34
    :goto_0
    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v7

    cmp-long v7, v7, v1

    const-wide/16 v8, 0x28a

    if-gez v7, :cond_4

    .line 35
    invoke-virtual {v0}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v7

    invoke-static {v7}, Ldev/local/hotspot/Music;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v7

    if-eqz v7, :cond_2

    invoke-virtual {v0}, Landroid/media/AudioManager;->getMode()I

    move-result v7

    const/4 v10, 0x2

    if-eq v7, v10, :cond_0

    goto :goto_1

    .line 36
    :cond_0
    cmp-long v7, v5, v3

    if-nez v7, :cond_1

    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v5

    goto :goto_2

    .line 37
    :cond_1
    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v10

    sub-long/2addr v10, v5

    cmp-long v7, v10, v8

    if-ltz v7, :cond_3

    goto :goto_3

    .line 35
    :cond_2
    :goto_1
    move-wide v5, v3

    .line 38
    :cond_3
    :goto_2
    const-wide/16 v7, 0x50

    invoke-static {v7, v8}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_0

    .line 40
    :cond_4
    :goto_3
    cmp-long v0, v5, v3

    if-eqz v0, :cond_a

    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v0

    sub-long/2addr v0, v5

    cmp-long v0, v0, v8

    if-gez v0, :cond_5

    goto/16 :goto_6

    .line 41
    :cond_5
    iget-object v0, p0, Ldev/local/hotspot/WatchDial;->prefix:Ljava/lang/String;

    invoke-static {}, Ljava/util/UUID;->randomUUID()Ljava/util/UUID;

    move-result-object v1

    invoke-static {v1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 42
    iget-object v1, p0, Ldev/local/hotspot/WatchDial;->service:Ljava/lang/String;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "am start-foreground-service --user 0 -n dev.local.hotspot/."

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, " --es token "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    const/16 v2, 0x1388

    invoke-static {v1, v2}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v1

    .line 43
    const-string v2, "Error"

    invoke-virtual {v1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, "Exception"

    invoke-virtual {v1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_6

    goto :goto_5

    .line 44
    :cond_6
    new-instance v1, Ljava/io/File;

    invoke-virtual {p1}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v2

    invoke-direct {v1, v2, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 45
    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v2

    const-wide/16 v4, 0x1964

    add-long/2addr v2, v4

    .line 46
    :goto_4
    invoke-virtual {v1}, Ljava/io/File;->exists()Z

    move-result v4

    if-nez v4, :cond_7

    invoke-static {}, Ldev/local/hotspot/WatchDial;->now()J

    move-result-wide v4

    cmp-long v4, v4, v2

    if-gez v4, :cond_7

    const-wide/16 v4, 0x3c

    invoke-static {v4, v5}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_4

    .line 47
    :cond_7
    invoke-virtual {v1}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_8

    const/4 p1, 0x0

    return-object p1

    .line 48
    :cond_8
    invoke-virtual {p1}, Landroid/content/Context;->getMainExecutor()Ljava/util/concurrent/Executor;

    move-result-object p1

    new-instance v1, Ldev/local/hotspot/WatchDial$$ExternalSyntheticLambda0;

    invoke-direct {v1, v0}, Ldev/local/hotspot/WatchDial$$ExternalSyntheticLambda0;-><init>(Ljava/lang/String;)V

    invoke-interface {p1, v1}, Ljava/util/concurrent/Executor;->execute(Ljava/lang/Runnable;)V

    .line 49
    iget-object p1, p0, Ldev/local/hotspot/WatchDial;->label:Ljava/lang/String;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, ": watch did not connect"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    return-object p1

    .line 43
    :cond_9
    :goto_5
    iget-object p1, p0, Ldev/local/hotspot/WatchDial;->label:Ljava/lang/String;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, ": cannot start watch controls"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    return-object p1

    .line 40
    :cond_a
    :goto_6
    iget-object p1, p0, Ldev/local/hotspot/WatchDial;->label:Ljava/lang/String;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, ": no CMF audio route"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    return-object p1
.end method
