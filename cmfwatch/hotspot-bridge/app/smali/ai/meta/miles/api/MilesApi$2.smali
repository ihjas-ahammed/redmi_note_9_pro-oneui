.class Lai/meta/miles/api/MilesApi$2;
.super Landroid/database/ContentObserver;
.source "MilesApi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lai/meta/miles/api/MilesApi;->watchWatch(Landroid/content/Context;Ljava/lang/Runnable;)Landroid/database/ContentObserver;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$changed:Ljava/lang/Runnable;


# direct methods
.method constructor <init>(Landroid/os/Handler;Ljava/lang/Runnable;)V
    .locals 0

    .line 166
    iput-object p2, p0, Lai/meta/miles/api/MilesApi$2;->val$changed:Ljava/lang/Runnable;

    invoke-direct {p0, p1}, Landroid/database/ContentObserver;-><init>(Landroid/os/Handler;)V

    return-void
.end method


# virtual methods
.method public onChange(Z)V
    .locals 0

    .line 169
    iget-object p1, p0, Lai/meta/miles/api/MilesApi$2;->val$changed:Ljava/lang/Runnable;

    invoke-interface {p1}, Ljava/lang/Runnable;->run()V

    .line 170
    return-void
.end method
