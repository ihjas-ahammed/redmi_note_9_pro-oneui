.class public final synthetic Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/Redirect;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ldev/local/hotspot/Dark$Session;

.field public final synthetic f$3:Landroid/content/Context;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Landroid/content/Context;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$0:Ldev/local/hotspot/Redirect;

    iput-object p2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$1:Ljava/lang/String;

    iput-object p3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$2:Ldev/local/hotspot/Dark$Session;

    iput-object p4, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$3:Landroid/content/Context;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 4

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$0:Ldev/local/hotspot/Redirect;

    iget-object v1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$1:Ljava/lang/String;

    iget-object v2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$2:Ldev/local/hotspot/Dark$Session;

    iget-object v3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;->f$3:Landroid/content/Context;

    invoke-virtual {v0, v1, v2, v3}, Ldev/local/hotspot/Redirect;->lambda$onPlaceCall$10$dev-local-hotspot-Redirect(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Landroid/content/Context;)V

    return-void
.end method
