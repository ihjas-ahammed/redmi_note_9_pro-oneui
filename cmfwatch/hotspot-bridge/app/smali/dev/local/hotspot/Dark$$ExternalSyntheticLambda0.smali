.class public final synthetic Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/lang/String;

.field public final synthetic f$1:Ldev/local/hotspot/Dark$Session;

.field public final synthetic f$2:Z


# direct methods
.method public synthetic constructor <init>(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Z)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;->f$0:Ljava/lang/String;

    iput-object p2, p0, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;->f$1:Ldev/local/hotspot/Dark$Session;

    iput-boolean p3, p0, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;->f$2:Z

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 3

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;->f$0:Ljava/lang/String;

    iget-object v1, p0, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;->f$1:Ldev/local/hotspot/Dark$Session;

    iget-boolean v2, p0, Ldev/local/hotspot/Dark$$ExternalSyntheticLambda0;->f$2:Z

    invoke-static {v0, v1, v2}, Ldev/local/hotspot/Dark;->lambda$begin$0(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Z)V

    return-void
.end method
