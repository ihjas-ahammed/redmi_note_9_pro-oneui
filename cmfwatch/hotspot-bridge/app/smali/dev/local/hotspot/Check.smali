.class public Ldev/local/hotspot/Check;
.super Landroid/app/Instrumentation;
.source "Check.java"


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 5
    invoke-direct {p0}, Landroid/app/Instrumentation;-><init>()V

    return-void
.end method


# virtual methods
.method done(Ljava/lang/String;)V
    .locals 5

    .line 7
    new-instance v0, Landroid/os/Bundle;

    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V

    .line 8
    const-string v1, "result"

    invoke-virtual {v0, v1, p1}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    .line 9
    invoke-virtual {p0}, Ldev/local/hotspot/Check;->getTargetContext()Landroid/content/Context;

    move-result-object v2

    const-string v3, "check"

    const/4 v4, 0x0

    invoke-virtual {v2, v3, v4}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v2

    invoke-interface {v2}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v2

    invoke-interface {v2, v1, p1}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->commit()Z

    .line 10
    invoke-virtual {p0, v4, v0}, Ldev/local/hotspot/Check;->finish(ILandroid/os/Bundle;)V

    .line 11
    return-void
.end method

.method synthetic lambda$onCreate$0$dev-local-hotspot-Check(Ljava/lang/String;)V
    .locals 4

    .line 18
    const-string v0, "Hotspot on"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_0

    invoke-virtual {p0, p1}, Ldev/local/hotspot/Check;->done(Ljava/lang/String;)V

    return-void

    .line 19
    :cond_0
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v1, Ldev/local/hotspot/Check$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, p1}, Ldev/local/hotspot/Check$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/Check;Ljava/lang/String;)V

    const-wide/16 v2, 0xdac

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 20
    return-void
.end method

.method synthetic lambda$onCreate$1$dev-local-hotspot-Check(Ljava/lang/String;)V
    .locals 2

    .line 19
    invoke-virtual {p0}, Ldev/local/hotspot/Check;->getTargetContext()Landroid/content/Context;

    move-result-object v0

    new-instance v1, Ldev/local/hotspot/Check$$ExternalSyntheticLambda2;

    invoke-direct {v1, p0, p1}, Ldev/local/hotspot/Check$$ExternalSyntheticLambda2;-><init>(Ldev/local/hotspot/Check;Ljava/lang/String;)V

    invoke-static {v0, v1}, Ldev/local/hotspot/Hotspot;->toggle(Landroid/content/Context;Ljava/util/function/Consumer;)V

    return-void
.end method

.method synthetic lambda$onCreate$2$dev-local-hotspot-Check(Ljava/lang/String;Ljava/lang/String;)V
    .locals 1

    .line 19
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, " then "

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ldev/local/hotspot/Check;->done(Ljava/lang/String;)V

    return-void
.end method

.method public onCreate(Landroid/os/Bundle;)V
    .locals 9

    .line 13
    const-string v0, "tel:3"

    invoke-static {v0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Redirect;->matches(Landroid/net/Uri;)Z

    move-result v0

    if-eqz v0, :cond_3

    .line 14
    const-string v7, "sip:3"

    const-string v8, "tel:3,1"

    const-string v1, "tel:112"

    const-string v2, "tel:123"

    const-string v3, "tel:33"

    const-string v4, "tel:+3"

    const-string v5, "tel:*3%23"

    const-string v6, "tel:03"

    filled-new-array/range {v1 .. v8}, [Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x0

    :goto_0
    const/16 v2, 0x8

    if-ge v1, v2, :cond_1

    aget-object v2, v0, v1

    .line 15
    invoke-static {v2}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v2

    invoke-static {v2}, Ldev/local/hotspot/Redirect;->matches(Landroid/net/Uri;)Z

    move-result v2

    if-nez v2, :cond_0

    .line 14
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    .line 15
    :cond_0
    new-instance p1, Ljava/lang/AssertionError;

    invoke-direct {p1}, Ljava/lang/AssertionError;-><init>()V

    throw p1

    .line 16
    :cond_1
    const-string v0, "live"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    const-string v0, "yes"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_2

    const-string p1, "matches passed"

    invoke-virtual {p0, p1}, Ldev/local/hotspot/Check;->done(Ljava/lang/String;)V

    return-void

    .line 17
    :cond_2
    invoke-virtual {p0}, Ldev/local/hotspot/Check;->getTargetContext()Landroid/content/Context;

    move-result-object p1

    new-instance v0, Ldev/local/hotspot/Check$$ExternalSyntheticLambda1;

    invoke-direct {v0, p0}, Ldev/local/hotspot/Check$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/Check;)V

    invoke-static {p1, v0}, Ldev/local/hotspot/Hotspot;->toggle(Landroid/content/Context;Ljava/util/function/Consumer;)V

    .line 21
    return-void

    .line 13
    :cond_3
    new-instance p1, Ljava/lang/AssertionError;

    invoke-direct {p1}, Ljava/lang/AssertionError;-><init>()V

    throw p1
.end method
