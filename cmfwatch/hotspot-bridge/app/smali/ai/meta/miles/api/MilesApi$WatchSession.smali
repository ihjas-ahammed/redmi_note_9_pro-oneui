.class public final Lai/meta/miles/api/MilesApi$WatchSession;
.super Ljava/lang/Object;
.source "MilesApi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lai/meta/miles/api/MilesApi;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "WatchSession"
.end annotation


# instance fields
.field public final base:[B

.field private final miles:Landroid/os/Messenger;


# direct methods
.method constructor <init>(Landroid/content/Context;Ljava/lang/String;Lai/meta/miles/api/MilesApi$WatchListener;)V
    .locals 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 212
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 213
    new-instance v0, Landroid/os/Messenger;

    new-instance v1, Lai/meta/miles/api/MilesApi$WatchSession$1;

    .line 215
    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v2

    invoke-direct {v1, p0, v2, p3}, Lai/meta/miles/api/MilesApi$WatchSession$1;-><init>(Lai/meta/miles/api/MilesApi$WatchSession;Landroid/os/Looper;Lai/meta/miles/api/MilesApi$WatchListener;)V

    invoke-direct {v0, v1}, Landroid/os/Messenger;-><init>(Landroid/os/Handler;)V

    .line 229
    new-instance p3, Landroid/os/Bundle;

    invoke-direct {p3}, Landroid/os/Bundle;-><init>()V

    .line 230
    const-string v1, "kind"

    invoke-virtual {p3, v1, p2}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    .line 231
    const-string p2, "client"

    invoke-virtual {v0}, Landroid/os/Messenger;->getBinder()Landroid/os/IBinder;

    move-result-object v0

    invoke-virtual {p3, p2, v0}, Landroid/os/Bundle;->putBinder(Ljava/lang/String;Landroid/os/IBinder;)V

    .line 232
    const-string p2, "watch_session"

    invoke-static {p1, p2, p3}, Lai/meta/miles/api/MilesApi;->-$$Nest$smcall(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p1

    .line 233
    const-string p2, "error"

    invoke-virtual {p1, p2}, Landroid/os/Bundle;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    .line 234
    if-nez p2, :cond_0

    .line 235
    new-instance p2, Landroid/os/Messenger;

    const-string p3, "session"

    invoke-virtual {p1, p3}, Landroid/os/Bundle;->getBinder(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object p3

    invoke-direct {p2, p3}, Landroid/os/Messenger;-><init>(Landroid/os/IBinder;)V

    iput-object p2, p0, Lai/meta/miles/api/MilesApi$WatchSession;->miles:Landroid/os/Messenger;

    .line 236
    const-string p2, "base"

    invoke-virtual {p1, p2}, Landroid/os/Bundle;->getByteArray(Ljava/lang/String;)[B

    move-result-object p1

    iput-object p1, p0, Lai/meta/miles/api/MilesApi$WatchSession;->base:[B

    .line 237
    return-void

    .line 234
    :cond_0
    new-instance p1, Lai/meta/miles/api/MilesApi$MilesException;

    const/4 p3, 0x0

    invoke-direct {p1, p2, p3}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p1
.end method

.method private send(ILandroid/os/Bundle;)V
    .locals 1

    .line 251
    const/4 v0, 0x0

    invoke-static {v0, p1}, Landroid/os/Message;->obtain(Landroid/os/Handler;I)Landroid/os/Message;

    move-result-object p1

    .line 252
    if-eqz p2, :cond_0

    invoke-virtual {p1, p2}, Landroid/os/Message;->setData(Landroid/os/Bundle;)V

    .line 254
    :cond_0
    :try_start_0
    iget-object p2, p0, Lai/meta/miles/api/MilesApi$WatchSession;->miles:Landroid/os/Messenger;

    invoke-virtual {p2, p1}, Landroid/os/Messenger;->send(Landroid/os/Message;)V
    :try_end_0
    .catch Landroid/os/RemoteException; {:try_start_0 .. :try_end_0} :catch_0

    .line 257
    goto :goto_0

    .line 255
    :catch_0
    move-exception p1

    .line 258
    :goto_0
    return-void
.end method


# virtual methods
.method public close()V
    .locals 2

    .line 247
    const/4 v0, 0x2

    const/4 v1, 0x0

    invoke-direct {p0, v0, v1}, Lai/meta/miles/api/MilesApi$WatchSession;->send(ILandroid/os/Bundle;)V

    .line 248
    return-void
.end method

.method public show([B)V
    .locals 2

    .line 241
    new-instance v0, Landroid/os/Bundle;

    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V

    .line 242
    const-string v1, "data"

    invoke-virtual {v0, v1, p1}, Landroid/os/Bundle;->putByteArray(Ljava/lang/String;[B)V

    .line 243
    const/4 p1, 0x1

    invoke-direct {p0, p1, v0}, Lai/meta/miles/api/MilesApi$WatchSession;->send(ILandroid/os/Bundle;)V

    .line 244
    return-void
.end method
