.class public final synthetic Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/Redirect;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ldev/local/hotspot/Dark$Session;

.field public final synthetic f$3:J

.field public final synthetic f$4:Landroid/content/Context;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Ldev/local/hotspot/Dark$Session;JLandroid/content/Context;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$0:Ldev/local/hotspot/Redirect;

    iput-object p2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$1:Ljava/lang/String;

    iput-object p3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$2:Ldev/local/hotspot/Dark$Session;

    iput-wide p4, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$3:J

    iput-object p6, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$4:Landroid/content/Context;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 6

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$0:Ldev/local/hotspot/Redirect;

    iget-object v1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$1:Ljava/lang/String;

    iget-object v2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$2:Ldev/local/hotspot/Dark$Session;

    iget-wide v3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$3:J

    iget-object v5, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;->f$4:Landroid/content/Context;

    invoke-virtual/range {v0 .. v5}, Ldev/local/hotspot/Redirect;->lambda$onPlaceCall$8$dev-local-hotspot-Redirect(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;JLandroid/content/Context;)V

    return-void
.end method
