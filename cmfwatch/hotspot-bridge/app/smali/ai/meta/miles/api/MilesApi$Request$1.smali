.class Lai/meta/miles/api/MilesApi$Request$1;
.super Ljava/lang/Thread;
.source "MilesApi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lai/meta/miles/api/MilesApi$Request;->runAsync(Landroid/content/Context;Lai/meta/miles/api/MilesApi$Callback;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lai/meta/miles/api/MilesApi$Request;

.field final synthetic val$app:Landroid/content/Context;

.field final synthetic val$callback:Lai/meta/miles/api/MilesApi$Callback;


# direct methods
.method constructor <init>(Lai/meta/miles/api/MilesApi$Request;Ljava/lang/String;Landroid/content/Context;Lai/meta/miles/api/MilesApi$Callback;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x0,
            0x1010,
            0x1010
        }
        names = {
            null,
            null,
            null,
            null
        }
    .end annotation

    .line 337
    iput-object p1, p0, Lai/meta/miles/api/MilesApi$Request$1;->this$0:Lai/meta/miles/api/MilesApi$Request;

    iput-object p3, p0, Lai/meta/miles/api/MilesApi$Request$1;->val$app:Landroid/content/Context;

    iput-object p4, p0, Lai/meta/miles/api/MilesApi$Request$1;->val$callback:Lai/meta/miles/api/MilesApi$Callback;

    invoke-direct {p0, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 5

    .line 340
    nop

    .line 341
    nop

    .line 343
    const/4 v0, 0x0

    :try_start_0
    iget-object v1, p0, Lai/meta/miles/api/MilesApi$Request$1;->this$0:Lai/meta/miles/api/MilesApi$Request;

    iget-object v2, p0, Lai/meta/miles/api/MilesApi$Request$1;->val$app:Landroid/content/Context;

    invoke-virtual {v1, v2}, Lai/meta/miles/api/MilesApi$Request;->run(Landroid/content/Context;)Lai/meta/miles/api/MilesApi$Result;

    move-result-object v1
    :try_end_0
    .catch Lai/meta/miles/api/MilesApi$MilesException; {:try_start_0 .. :try_end_0} :catch_0

    .line 346
    move-object v4, v1

    move-object v1, v0

    move-object v0, v4

    goto :goto_0

    .line 344
    :catch_0
    move-exception v1

    .line 345
    nop

    .line 347
    :goto_0
    nop

    .line 348
    nop

    .line 349
    new-instance v2, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v3

    invoke-direct {v2, v3}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v3, Lai/meta/miles/api/MilesApi$Request$1$1;

    invoke-direct {v3, p0, v0, v1}, Lai/meta/miles/api/MilesApi$Request$1$1;-><init>(Lai/meta/miles/api/MilesApi$Request$1;Lai/meta/miles/api/MilesApi$Result;Lai/meta/miles/api/MilesApi$MilesException;)V

    .line 350
    invoke-virtual {v2, v3}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 357
    return-void
.end method
