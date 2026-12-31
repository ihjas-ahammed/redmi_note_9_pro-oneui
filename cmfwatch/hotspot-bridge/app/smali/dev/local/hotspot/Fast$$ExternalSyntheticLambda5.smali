.class public final synthetic Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;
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

.field public final synthetic f$5:Z

.field public final synthetic f$6:Landroid/content/Context;

.field public final synthetic f$7:Ljava/lang/String;

.field public final synthetic f$8:Ljava/lang/String;

.field public final synthetic f$9:[Ldev/local/hotspot/Dark$Session;


# direct methods
.method public synthetic constructor <init>(Ljava/util/concurrent/CountDownLatch;Ldev/local/hotspot/Redirect;JLjava/util/concurrent/FutureTask;Ljava/lang/Thread;ZLandroid/content/Context;Ljava/lang/String;Ljava/lang/String;[Ldev/local/hotspot/Dark$Session;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$0:Ljava/util/concurrent/CountDownLatch;

    iput-object p2, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$1:Ldev/local/hotspot/Redirect;

    iput-wide p3, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$2:J

    iput-object p5, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$3:Ljava/util/concurrent/FutureTask;

    iput-object p6, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$4:Ljava/lang/Thread;

    iput-boolean p7, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$5:Z

    iput-object p8, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$6:Landroid/content/Context;

    iput-object p9, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$7:Ljava/lang/String;

    iput-object p10, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$8:Ljava/lang/String;

    iput-object p11, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$9:[Ldev/local/hotspot/Dark$Session;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 11

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$0:Ljava/util/concurrent/CountDownLatch;

    iget-object v1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$1:Ldev/local/hotspot/Redirect;

    iget-wide v2, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$2:J

    iget-object v4, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$3:Ljava/util/concurrent/FutureTask;

    iget-object v5, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$4:Ljava/lang/Thread;

    iget-boolean v6, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$5:Z

    iget-object v7, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$6:Landroid/content/Context;

    iget-object v8, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$7:Ljava/lang/String;

    iget-object v9, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$8:Ljava/lang/String;

    iget-object v10, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$9:[Ldev/local/hotspot/Dark$Session;

    invoke-static/range {v0 .. v10}, Ldev/local/hotspot/Fast;->lambda$handle$4(Ljava/util/concurrent/CountDownLatch;Ldev/local/hotspot/Redirect;JLjava/util/concurrent/FutureTask;Ljava/lang/Thread;ZLandroid/content/Context;Ljava/lang/String;Ljava/lang/String;[Ldev/local/hotspot/Dark$Session;)V

    return-void
.end method
