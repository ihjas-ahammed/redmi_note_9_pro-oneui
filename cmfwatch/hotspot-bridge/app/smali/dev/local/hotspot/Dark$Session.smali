.class final Ldev/local/hotspot/Dark$Session;
.super Ljava/lang/Object;
.source "Dark.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Ldev/local/hotspot/Dark;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Session"
.end annotation


# instance fields
.field final id:Ljava/lang/String;


# direct methods
.method constructor <init>()V
    .locals 2

    .line 30
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 31
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/Long;->toString(J)Ljava/lang/String;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/Dark$Session;->id:Ljava/lang/String;

    return-void
.end method

.method private signal(Ljava/lang/String;)V
    .locals 2

    .line 37
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Ldev/local/hotspot/Dark$Session$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, p1}, Ldev/local/hotspot/Dark$Session$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/Dark$Session;Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 40
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 41
    return-void
.end method


# virtual methods
.method abort()V
    .locals 1

    .line 35
    const-string v0, "abort"

    invoke-direct {p0, v0}, Ldev/local/hotspot/Dark$Session;->signal(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$signal$0$dev-local-hotspot-Dark$Session(Ljava/lang/String;)V
    .locals 3

    .line 38
    :try_start_0
    iget-object v0, p0, Ldev/local/hotspot/Dark$Session;->id:Ljava/lang/String;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "touch /data/local/tmp/dark-"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "."

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0x1f40

    invoke-static {v0, v1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 39
    goto :goto_0

    :catch_0
    move-exception v0

    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "dark "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v1, ": "

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const-string v0, "Hotspot123"

    invoke-static {v0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 40
    :goto_0
    return-void
.end method

.method recordedInBackground()V
    .locals 1

    .line 34
    const-string v0, "background"

    invoke-direct {p0, v0}, Ldev/local/hotspot/Dark$Session;->signal(Ljava/lang/String;)V

    return-void
.end method

.method release()V
    .locals 1

    .line 32
    const-string v0, "release"

    invoke-direct {p0, v0}, Ldev/local/hotspot/Dark$Session;->signal(Ljava/lang/String;)V

    return-void
.end method
