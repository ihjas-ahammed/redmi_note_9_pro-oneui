.class Lai/meta/miles/api/MilesApi$Request$1$1;
.super Ljava/lang/Object;
.source "MilesApi.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lai/meta/miles/api/MilesApi$Request$1;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$1:Lai/meta/miles/api/MilesApi$Request$1;

.field final synthetic val$error:Lai/meta/miles/api/MilesApi$MilesException;

.field final synthetic val$result:Lai/meta/miles/api/MilesApi$Result;


# direct methods
.method constructor <init>(Lai/meta/miles/api/MilesApi$Request$1;Lai/meta/miles/api/MilesApi$Result;Lai/meta/miles/api/MilesApi$MilesException;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010,
            0x1010
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 351
    iput-object p1, p0, Lai/meta/miles/api/MilesApi$Request$1$1;->this$1:Lai/meta/miles/api/MilesApi$Request$1;

    iput-object p2, p0, Lai/meta/miles/api/MilesApi$Request$1$1;->val$result:Lai/meta/miles/api/MilesApi$Result;

    iput-object p3, p0, Lai/meta/miles/api/MilesApi$Request$1$1;->val$error:Lai/meta/miles/api/MilesApi$MilesException;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 3

    .line 354
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$Request$1$1;->this$1:Lai/meta/miles/api/MilesApi$Request$1;

    iget-object v0, v0, Lai/meta/miles/api/MilesApi$Request$1;->val$callback:Lai/meta/miles/api/MilesApi$Callback;

    iget-object v1, p0, Lai/meta/miles/api/MilesApi$Request$1$1;->val$result:Lai/meta/miles/api/MilesApi$Result;

    iget-object v2, p0, Lai/meta/miles/api/MilesApi$Request$1$1;->val$error:Lai/meta/miles/api/MilesApi$MilesException;

    invoke-interface {v0, v1, v2}, Lai/meta/miles/api/MilesApi$Callback;->onResult(Lai/meta/miles/api/MilesApi$Result;Lai/meta/miles/api/MilesApi$MilesException;)V

    .line 355
    return-void
.end method
