.class public final synthetic Ldev/local/hotspot/Fast$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/util/concurrent/FutureTask;


# direct methods
.method public synthetic constructor <init>(Ljava/util/concurrent/FutureTask;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda0;->f$0:Ljava/util/concurrent/FutureTask;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 1

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda0;->f$0:Ljava/util/concurrent/FutureTask;

    invoke-static {v0}, Ldev/local/hotspot/Fast;->lambda$handle$4(Ljava/util/concurrent/FutureTask;)V

    return-void
.end method
