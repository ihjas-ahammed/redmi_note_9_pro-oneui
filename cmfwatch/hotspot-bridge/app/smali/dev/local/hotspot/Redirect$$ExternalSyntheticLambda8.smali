.class public final synthetic Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/Redirect;

.field public final synthetic f$1:Landroid/content/Context;

.field public final synthetic f$2:Ldev/local/hotspot/Dark$Session;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/Redirect;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;->f$0:Ldev/local/hotspot/Redirect;

    iput-object p2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;->f$1:Landroid/content/Context;

    iput-object p3, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;->f$2:Ldev/local/hotspot/Dark$Session;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 3

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;->f$0:Ldev/local/hotspot/Redirect;

    iget-object v1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;->f$1:Landroid/content/Context;

    iget-object v2, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;->f$2:Ldev/local/hotspot/Dark$Session;

    invoke-virtual {v0, v1, v2}, Ldev/local/hotspot/Redirect;->lambda$onPlaceCall$4$dev-local-hotspot-Redirect(Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V

    return-void
.end method
