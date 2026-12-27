.class final Ldev/local/hotspot/Music$PlayerGain;
.super Ljava/lang/Object;
.source "Music.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Ldev/local/hotspot/Music;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "PlayerGain"
.end annotation


# instance fields
.field final clientMute:I

.field final config:Ljava/lang/Class;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/lang/Class<",
            "Landroid/media/AudioPlaybackConfiguration;",
            ">;"
        }
    .end annotation
.end field

.field final muted:Ljava/lang/reflect/Method;

.field final proxy:Ljava/lang/reflect/Method;

.field final started:I

.field final state:Ljava/lang/reflect/Method;

.field final uid:Ljava/lang/reflect/Method;

.field final volume:Ljava/lang/reflect/Method;


# direct methods
.method constructor <init>()V
    .locals 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/ReflectiveOperationException;
        }
    .end annotation

    .line 91
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 82
    const-class v0, Landroid/media/AudioPlaybackConfiguration;

    iput-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    .line 83
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    const/4 v1, 0x0

    new-array v2, v1, [Ljava/lang/Class;

    const-string v3, "getClientUid"

    invoke-virtual {v0, v3, v2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->uid:Ljava/lang/reflect/Method;

    .line 84
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    const-string v2, "getPlayerState"

    new-array v3, v1, [Ljava/lang/Class;

    invoke-virtual {v0, v2, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->state:Ljava/lang/reflect/Method;

    .line 85
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    const-string v2, "getMutedBy"

    new-array v3, v1, [Ljava/lang/Class;

    invoke-virtual {v0, v2, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->muted:Ljava/lang/reflect/Method;

    .line 86
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    const-string v2, "getPlayerProxy"

    new-array v1, v1, [Ljava/lang/Class;

    invoke-virtual {v0, v2, v1}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->proxy:Ljava/lang/reflect/Method;

    .line 87
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->proxy:Ljava/lang/reflect/Method;

    invoke-virtual {v0}, Ljava/lang/reflect/Method;->getReturnType()Ljava/lang/Class;

    move-result-object v0

    sget-object v1, Ljava/lang/Float;->TYPE:Ljava/lang/Class;

    filled-new-array {v1}, [Ljava/lang/Class;

    move-result-object v1

    const-string v2, "setVolume"

    invoke-virtual {v0, v2, v1}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->volume:Ljava/lang/reflect/Method;

    .line 88
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    const-string v1, "PLAYER_STATE_STARTED"

    invoke-virtual {v0, v1}, Ljava/lang/Class;->getField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v0

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Ljava/lang/reflect/Field;->getInt(Ljava/lang/Object;)I

    move-result v0

    iput v0, p0, Ldev/local/hotspot/Music$PlayerGain;->started:I

    .line 89
    iget-object v0, p0, Ldev/local/hotspot/Music$PlayerGain;->config:Ljava/lang/Class;

    const-string v2, "MUTED_BY_CLIENT_VOLUME"

    invoke-virtual {v0, v2}, Ljava/lang/Class;->getField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/reflect/Field;->getInt(Ljava/lang/Object;)I

    move-result v0

    iput v0, p0, Ldev/local/hotspot/Music$PlayerGain;->clientMute:I

    .line 91
    return-void
.end method


# virtual methods
.method check(Ldev/local/hotspot/Music;)V
    .locals 5
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 94
    iget-object v0, p1, Ldev/local/hotspot/Music;->audio:Landroid/media/AudioManager;

    invoke-virtual {v0}, Landroid/media/AudioManager;->getActivePlaybackConfigurations()Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_0
    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_3

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/media/AudioPlaybackConfiguration;

    .line 95
    iget-object v2, p0, Ldev/local/hotspot/Music$PlayerGain;->uid:Ljava/lang/reflect/Method;

    const/4 v3, 0x0

    new-array v4, v3, [Ljava/lang/Object;

    invoke-virtual {v2, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/Integer;

    invoke-virtual {v2}, Ljava/lang/Integer;->intValue()I

    move-result v2

    iget v4, p1, Ldev/local/hotspot/Music;->spotifyUid:I

    if-ne v2, v4, :cond_0

    iget-object v2, p0, Ldev/local/hotspot/Music$PlayerGain;->state:Ljava/lang/reflect/Method;

    new-array v4, v3, [Ljava/lang/Object;

    invoke-virtual {v2, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/Integer;

    invoke-virtual {v2}, Ljava/lang/Integer;->intValue()I

    move-result v2

    iget v4, p0, Ldev/local/hotspot/Music$PlayerGain;->started:I

    if-ne v2, v4, :cond_0

    .line 96
    invoke-virtual {v1}, Landroid/media/AudioPlaybackConfiguration;->getAudioAttributes()Landroid/media/AudioAttributes;

    move-result-object v2

    invoke-virtual {v2}, Landroid/media/AudioAttributes;->getUsage()I

    move-result v2

    const/4 v4, 0x1

    if-ne v2, v4, :cond_0

    iget-object v2, p0, Ldev/local/hotspot/Music$PlayerGain;->muted:Ljava/lang/reflect/Method;

    new-array v4, v3, [Ljava/lang/Object;

    .line 97
    invoke-virtual {v2, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/Integer;

    invoke-virtual {v2}, Ljava/lang/Integer;->intValue()I

    move-result v2

    iget v4, p0, Ldev/local/hotspot/Music$PlayerGain;->clientMute:I

    if-eq v2, v4, :cond_1

    goto :goto_0

    .line 98
    :cond_1
    iget-object v2, p0, Ldev/local/hotspot/Music$PlayerGain;->proxy:Ljava/lang/reflect/Method;

    new-array v3, v3, [Ljava/lang/Object;

    invoke-virtual {v2, v1, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    .line 99
    if-eqz v1, :cond_2

    invoke-virtual {p1}, Ldev/local/hotspot/Music;->routed()Z

    move-result v2

    if-eqz v2, :cond_2

    .line 100
    iget-object v2, p0, Ldev/local/hotspot/Music$PlayerGain;->volume:Ljava/lang/reflect/Method;

    const v3, 0x3f266666    # 0.65f

    invoke-static {v3}, Ljava/lang/Float;->valueOf(F)Ljava/lang/Float;

    move-result-object v3

    filled-new-array {v3}, [Ljava/lang/Object;

    move-result-object v3

    invoke-virtual {v2, v1, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 101
    const-string v1, "restored Spotify player gain on CMF"

    invoke-static {v1}, Ldev/local/hotspot/Music;->log(Ljava/lang/String;)V

    .line 103
    :cond_2
    goto :goto_0

    .line 104
    :cond_3
    return-void
.end method
