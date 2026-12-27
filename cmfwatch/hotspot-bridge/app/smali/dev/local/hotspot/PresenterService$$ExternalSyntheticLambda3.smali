.class public final synthetic Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/PresenterService;

.field public final synthetic f$1:Landroid/os/Messenger;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/PresenterService;Landroid/os/Messenger;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;->f$0:Ldev/local/hotspot/PresenterService;

    iput-object p2, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;->f$1:Landroid/os/Messenger;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 2

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;->f$0:Ldev/local/hotspot/PresenterService;

    iget-object v1, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;->f$1:Landroid/os/Messenger;

    invoke-static {v0, v1}, Ldev/local/hotspot/PresenterService;->lambda$attach$0(Ldev/local/hotspot/PresenterService;Landroid/os/Messenger;)V

    return-void
.end method
