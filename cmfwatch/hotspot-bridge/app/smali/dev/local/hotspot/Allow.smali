.class public final Ldev/local/hotspot/Allow;
.super Landroid/app/Activity;
.source "Allow.java"


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 13
    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    return-void
.end method

.method private done(Ljava/lang/String;)V
    .locals 1

    .line 29
    const/4 v0, 0x1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    invoke-virtual {p0}, Ldev/local/hotspot/Allow;->finish()V

    return-void
.end method


# virtual methods
.method synthetic lambda$onActivityResult$0$dev-local-hotspot-Allow(Ljava/lang/String;)V
    .locals 0

    .line 26
    invoke-direct {p0, p1}, Ldev/local/hotspot/Allow;->done(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$onActivityResult$1$dev-local-hotspot-Allow()V
    .locals 2

    .line 23
    :try_start_0
    invoke-static {p0}, Lai/meta/miles/api/MilesApi;->access(Landroid/content/Context;)Ljava/util/Set;

    move-result-object v0

    const-string v1, "control"

    invoke-interface {v0, v1}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    const-string v0, "Call Toggles may use the watch"

    goto :goto_0

    :cond_0
    const-string v0, "Not allowed: 00 cannot change the replies"
    :try_end_0
    .catch Lai/meta/miles/api/MilesApi$MilesException; {:try_start_0 .. :try_end_0} :catch_0

    .line 24
    :goto_0
    goto :goto_1

    :catch_0
    move-exception v0

    invoke-virtual {v0}, Lai/meta/miles/api/MilesApi$MilesException;->getMessage()Ljava/lang/String;

    move-result-object v0

    .line 25
    :goto_1
    nop

    .line 26
    new-instance v1, Ldev/local/hotspot/Allow$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, v0}, Ldev/local/hotspot/Allow$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/Allow;Ljava/lang/String;)V

    invoke-virtual {p0, v1}, Ldev/local/hotspot/Allow;->runOnUiThread(Ljava/lang/Runnable;)V

    .line 27
    return-void
.end method

.method protected onActivityResult(IILandroid/content/Intent;)V
    .locals 0

    .line 21
    new-instance p1, Ljava/lang/Thread;

    new-instance p2, Ldev/local/hotspot/Allow$$ExternalSyntheticLambda1;

    invoke-direct {p2, p0}, Ldev/local/hotspot/Allow$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/Allow;)V

    invoke-direct {p1, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 27
    invoke-virtual {p1}, Ljava/lang/Thread;->start()V

    .line 28
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 1

    .line 15
    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    .line 16
    if-eqz p1, :cond_0

    return-void

    .line 17
    :cond_0
    invoke-static {p0}, Lai/meta/miles/api/MilesApi;->isAvailable(Landroid/content/Context;)Z

    move-result p1

    if-eqz p1, :cond_1

    const-string p1, "read"

    const-string v0, "control"

    filled-new-array {p1, v0}, [Ljava/lang/String;

    move-result-object p1

    const/4 v0, 0x1

    invoke-static {p0, v0, p1}, Lai/meta/miles/api/MilesApi;->connect(Landroid/app/Activity;I[Ljava/lang/String;)V

    goto :goto_0

    .line 18
    :cond_1
    const-string p1, "Install the newest Miles first"

    invoke-direct {p0, p1}, Ldev/local/hotspot/Allow;->done(Ljava/lang/String;)V

    .line 19
    :goto_0
    return-void
.end method
