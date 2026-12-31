.class public final Ldev/local/hotspot/ShortcutStatus;
.super Landroid/content/ContentProvider;
.source "ShortcutStatus.java"


# static fields
.field private static volatile last:Landroid/os/Bundle;


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 12
    invoke-direct {p0}, Landroid/content/ContentProvider;-><init>()V

    return-void
.end method

.method static accepted(Ljava/lang/String;J)V
    .locals 3

    .line 16
    new-instance v0, Landroid/os/Bundle;

    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V

    .line 17
    const-string v1, "code"

    invoke-virtual {v0, v1, p0}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    .line 18
    const-string p0, "time"

    invoke-virtual {v0, p0, p1, p2}, Landroid/os/Bundle;->putLong(Ljava/lang/String;J)V

    .line 19
    sput-object v0, Ldev/local/hotspot/ShortcutStatus;->last:Landroid/os/Bundle;

    .line 20
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v1

    sub-long/2addr v1, p1

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    const-string p1, "Accepted after "

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, "ms"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string p1, "ShortcutUI"

    invoke-static {p1, p0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 21
    new-instance p0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object p1

    invoke-direct {p0, p1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance p1, Ldev/local/hotspot/ShortcutStatus$$ExternalSyntheticLambda0;

    invoke-direct {p1, v0}, Ldev/local/hotspot/ShortcutStatus$$ExternalSyntheticLambda0;-><init>(Landroid/os/Bundle;)V

    const-wide/16 v0, 0xbb8

    invoke-virtual {p0, p1, v0, v1}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 24
    return-void
.end method

.method static synthetic lambda$accepted$0(Landroid/os/Bundle;)V
    .locals 1

    .line 22
    sget-object v0, Ldev/local/hotspot/ShortcutStatus;->last:Landroid/os/Bundle;

    if-ne v0, p0, :cond_0

    const/4 p0, 0x0

    sput-object p0, Ldev/local/hotspot/ShortcutStatus;->last:Landroid/os/Bundle;

    .line 23
    :cond_0
    return-void
.end method


# virtual methods
.method public call(Ljava/lang/String;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;
    .locals 2

    invoke-virtual {p0}, Ldev/local/hotspot/ShortcutStatus;->getContext()Landroid/content/Context;

    move-result-object v0

    invoke-static {v0, p1, p2, p3}, Ldev/local/hotspot/Fast;->gate(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object v0

    if-eqz v0, :not_gate

    return-object v0

    :not_gate

    .line 27
    invoke-static {}, Landroid/os/Binder;->getCallingUid()I

    move-result p2

    const/16 v0, 0x3ea

    if-ne p2, v0, :cond_0

    const-string p2, "presenter"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_0

    if-eqz p3, :cond_0

    .line 28
    const-string p1, "control"

    const-class p2, Landroid/os/Messenger;

    invoke-virtual {p3, p1, p2}, Landroid/os/Bundle;->getParcelable(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/os/Messenger;

    invoke-static {p1}, Ldev/local/hotspot/PresenterService;->attach(Landroid/os/Messenger;)V

    .line 29
    sget-object p1, Landroid/os/Bundle;->EMPTY:Landroid/os/Bundle;

    return-object p1

    .line 31
    :cond_0
    invoke-static {}, Landroid/os/Binder;->getCallingUid()I

    move-result p2

    const/16 p3, 0x3e9

    if-ne p2, p3, :cond_4

    const-string p2, "accepted"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_4

    .line 33
    sget-object p1, Ldev/local/hotspot/ShortcutStatus;->last:Landroid/os/Bundle;

    .line 34
    if-nez p1, :cond_1

    const-string p2, "Waiting for acknowledgement"

    goto :goto_0

    :cond_1
    const-string p2, "Acknowledgement delivered"

    :goto_0
    const-string p3, "ShortcutUI"

    invoke-static {p3, p2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 35
    if-eqz p1, :cond_3

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide p2

    const-string v0, "time"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getLong(Ljava/lang/String;)J

    move-result-wide v0

    sub-long/2addr p2, v0

    const-wide/16 v0, 0xbb8

    cmp-long p2, p2, v0

    if-lez p2, :cond_2

    goto :goto_1

    .line 36
    :cond_2
    new-instance p2, Landroid/os/Bundle;

    invoke-direct {p2, p1}, Landroid/os/Bundle;-><init>(Landroid/os/Bundle;)V

    invoke-static {}, Ldev/local/hotspot/Fast;->delivered()V

    return-object p2

    .line 35
    :cond_3
    :goto_1
    sget-object p1, Landroid/os/Bundle;->EMPTY:Landroid/os/Bundle;

    return-object p1

    .line 32
    :cond_4
    new-instance p1, Ljava/lang/SecurityException;

    const-string p2, "Phone only"

    invoke-direct {p1, p2}, Ljava/lang/SecurityException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method public delete(Landroid/net/Uri;Ljava/lang/String;[Ljava/lang/String;)I
    .locals 0

    .line 41
    const/4 p1, 0x0

    return p1
.end method

.method public getType(Landroid/net/Uri;)Ljava/lang/String;
    .locals 0

    .line 44
    const/4 p1, 0x0

    return-object p1
.end method

.method public insert(Landroid/net/Uri;Landroid/content/ContentValues;)Landroid/net/Uri;
    .locals 0

    .line 43
    const/4 p1, 0x0

    return-object p1
.end method

.method public onCreate()Z
    .locals 1

    invoke-virtual {p0}, Ldev/local/hotspot/ShortcutStatus;->getContext()Landroid/content/Context;

    move-result-object v0

    invoke-static {v0}, Ldev/local/hotspot/Fast;->refresh(Landroid/content/Context;)V

    .line 39
    const/4 v0, 0x1

    return v0
.end method

.method public query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;
    .locals 0

    .line 40
    const/4 p1, 0x0

    return-object p1
.end method

.method public update(Landroid/net/Uri;Landroid/content/ContentValues;Ljava/lang/String;[Ljava/lang/String;)I
    .locals 0

    .line 42
    const/4 p1, 0x0

    return p1
.end method
