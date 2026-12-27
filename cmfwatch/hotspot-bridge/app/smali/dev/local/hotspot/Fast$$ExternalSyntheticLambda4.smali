.class public final synthetic Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/util/concurrent/CountDownLatch;

.field public final synthetic f$1:Ldev/local/hotspot/Redirect;

.field public final synthetic f$2:J

.field public final synthetic f$3:Ljava/util/concurrent/FutureTask;

.field public final synthetic f$4:Ljava/lang/Thread;

.field public final synthetic f$5:Landroid/content/Context;

.field public final synthetic f$6:Ljava/lang/String;

.field public final synthetic f$7:Ljava/lang/String;

.field public final synthetic f$8:[Ldev/local/hotspot/Dark$Session;


# direct methods
.method public synthetic constructor <init>(Ljava/util/concurrent/CountDownLatch;Ldev/local/hotspot/Redirect;JLjava/util/concurrent/FutureTask;Ljava/lang/Thread;Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;[Ldev/local/hotspot/Dark$Session;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$0:Ljava/util/concurrent/CountDownLatch;

    iput-object p2, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$1:Ldev/local/hotspot/Redirect;

    iput-wide p3, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$2:J

    iput-object p5, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$3:Ljava/util/concurrent/FutureTask;

    iput-object p6, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$4:Ljava/lang/Thread;

    iput-object p7, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$5:Landroid/content/Context;

    iput-object p8, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$6:Ljava/lang/String;

    iput-object p9, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$7:Ljava/lang/String;

    iput-object p10, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$8:[Ldev/local/hotspot/Dark$Session;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 10

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$0:Ljava/util/concurrent/CountDownLatch;

    iget-object v1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$1:Ldev/local/hotspot/Redirect;

    iget-wide v2, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$2:J

    iget-object v4, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$3:Ljava/util/concurrent/FutureTask;

    iget-object v5, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$4:Ljava/lang/Thread;

    iget-object v6, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$5:Landroid/content/Context;

    iget-object v7, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$6:Ljava/lang/String;

    iget-object v8, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$7:Ljava/lang/String;

    iget-object v9, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda4;->f$8:[Ldev/local/hotspot/Dark$Session;

    invoke-static/range {v0 .. v9}, Ldev/local/hotspot/Fast;->lambda$handle$4(Ljava/util/concurrent/CountDownLatch;Ldev/local/hotspot/Redirect;JLjava/util/concurrent/FutureTask;Ljava/lang/Thread;Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;[Ldev/local/hotspot/Dark$Session;)V

    return-void
.end method
