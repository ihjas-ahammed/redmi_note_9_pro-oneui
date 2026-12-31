.class public final synthetic Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:[Ldev/local/hotspot/Dark$Session;

.field public final synthetic f$1:Landroid/content/Context;

.field public final synthetic f$2:Z

.field public final synthetic f$3:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>([Ldev/local/hotspot/Dark$Session;Landroid/content/Context;ZLjava/lang/String;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$0:[Ldev/local/hotspot/Dark$Session;

    iput-object p2, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$1:Landroid/content/Context;

    iput-boolean p3, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$2:Z

    iput-object p4, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$3:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 4

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$0:[Ldev/local/hotspot/Dark$Session;

    iget-object v1, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$1:Landroid/content/Context;

    iget-boolean v2, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$2:Z

    iget-object v3, p0, Ldev/local/hotspot/Fast$$ExternalSyntheticLambda5;->f$3:Ljava/lang/String;

    invoke-static {v0, v1, v2, v3}, Ldev/local/hotspot/Fast;->lambda$handle$3([Ldev/local/hotspot/Dark$Session;Landroid/content/Context;ZLjava/lang/String;)V

    return-void
.end method
