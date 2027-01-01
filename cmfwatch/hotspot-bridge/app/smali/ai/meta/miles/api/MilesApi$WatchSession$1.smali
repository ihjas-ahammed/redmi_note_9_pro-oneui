.class Lai/meta/miles/api/MilesApi$WatchSession$1;
.super Landroid/os/Handler;
.source "MilesApi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lai/meta/miles/api/MilesApi$WatchSession;-><init>(Landroid/content/Context;Ljava/lang/String;Lai/meta/miles/api/MilesApi$WatchListener;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field private over:Z

.field final synthetic this$0:Lai/meta/miles/api/MilesApi$WatchSession;

.field final synthetic val$listener:Lai/meta/miles/api/MilesApi$WatchListener;


# direct methods
.method constructor <init>(Lai/meta/miles/api/MilesApi$WatchSession;Landroid/os/Looper;Lai/meta/miles/api/MilesApi$WatchListener;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x0,
            0x1010
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    .line 215
    iput-object p1, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->this$0:Lai/meta/miles/api/MilesApi$WatchSession;

    iput-object p3, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->val$listener:Lai/meta/miles/api/MilesApi$WatchListener;

    invoke-direct {p0, p2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    return-void
.end method


# virtual methods
.method public handleMessage(Landroid/os/Message;)V
    .locals 3

    .line 220
    iget-boolean v0, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->over:Z

    if-eqz v0, :cond_0

    return-void

    .line 221
    :cond_0
    iget v0, p1, Landroid/os/Message;->what:I

    const/4 v1, 0x1

    if-ne v0, v1, :cond_1

    iget-object v0, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->val$listener:Lai/meta/miles/api/MilesApi$WatchListener;

    invoke-interface {v0}, Lai/meta/miles/api/MilesApi$WatchListener;->onStarted()V

    .line 222
    :cond_1
    iget v0, p1, Landroid/os/Message;->what:I

    const/4 v2, 0x2

    if-ne v0, v2, :cond_2

    iget-object v0, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->val$listener:Lai/meta/miles/api/MilesApi$WatchListener;

    iget v2, p1, Landroid/os/Message;->arg1:I

    invoke-interface {v0, v2}, Lai/meta/miles/api/MilesApi$WatchListener;->onKey(I)V

    .line 223
    :cond_2
    iget v0, p1, Landroid/os/Message;->what:I

    if-nez v0, :cond_3

    .line 224
    iput-boolean v1, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->over:Z

    .line 225
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$WatchSession$1;->val$listener:Lai/meta/miles/api/MilesApi$WatchListener;

    invoke-virtual {p1}, Landroid/os/Message;->getData()Landroid/os/Bundle;

    move-result-object p1

    const-string v1, "text"

    const-string v2, ""

    invoke-virtual {p1, v1, v2}, Landroid/os/Bundle;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-interface {v0, p1}, Lai/meta/miles/api/MilesApi$WatchListener;->onEnded(Ljava/lang/String;)V

    .line 227
    :cond_3
    return-void
.end method
