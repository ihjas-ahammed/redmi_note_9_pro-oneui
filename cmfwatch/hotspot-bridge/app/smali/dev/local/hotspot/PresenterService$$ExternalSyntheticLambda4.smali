.class public final synthetic Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda4;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/function/BooleanSupplier;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/PresenterService;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/PresenterService;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda4;->f$0:Ldev/local/hotspot/PresenterService;

    return-void
.end method


# virtual methods
.method public final getAsBoolean()Z
    .locals 1

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda4;->f$0:Ldev/local/hotspot/PresenterService;

    invoke-virtual {v0}, Ldev/local/hotspot/PresenterService;->lambda$onStartCommand$0$dev-local-hotspot-PresenterService()Z

    move-result v0

    return v0
.end method
