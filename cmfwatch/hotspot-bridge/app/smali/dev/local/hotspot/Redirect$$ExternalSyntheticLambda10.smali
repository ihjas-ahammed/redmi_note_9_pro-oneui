.class public final synthetic Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/Redirect;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Landroid/content/Context;

.field public final synthetic f$3:Ldev/local/hotspot/Dark$Session;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$0:Ldev/local/hotspot/Redirect;

    iput-object p2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$1:Ljava/lang/String;

    iput-object p3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$2:Landroid/content/Context;

    iput-object p4, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$3:Ldev/local/hotspot/Dark$Session;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 4

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$0:Ldev/local/hotspot/Redirect;

    iget-object v1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$1:Ljava/lang/String;

    iget-object v2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$2:Landroid/content/Context;

    iget-object v3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;->f$3:Ldev/local/hotspot/Dark$Session;

    invoke-virtual {v0, v1, v2, v3}, Ldev/local/hotspot/Redirect;->lambda$onPlaceCall$6$dev-local-hotspot-Redirect(Ljava/lang/String;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V

    return-void
.end method
