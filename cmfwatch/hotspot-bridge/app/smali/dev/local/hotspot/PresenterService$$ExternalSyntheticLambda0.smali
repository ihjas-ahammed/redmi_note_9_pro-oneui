.class public final synthetic Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/os/Handler$Callback;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/PresenterService;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/PresenterService;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda0;->f$0:Ldev/local/hotspot/PresenterService;

    return-void
.end method


# virtual methods
.method public final handleMessage(Landroid/os/Message;)Z
    .locals 1

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda0;->f$0:Ldev/local/hotspot/PresenterService;

    invoke-static {v0, p1}, Ldev/local/hotspot/PresenterService;->$r8$lambda$dkZU4GHRHM0LFAkGWN1cx53ONW8(Ldev/local/hotspot/PresenterService;Landroid/os/Message;)Z

    move-result p1

    return p1
.end method
