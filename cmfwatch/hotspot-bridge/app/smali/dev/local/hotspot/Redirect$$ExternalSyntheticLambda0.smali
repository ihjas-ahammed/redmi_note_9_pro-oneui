.class public final synthetic Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/Redirect;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/Redirect;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda0;->f$0:Ldev/local/hotspot/Redirect;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 1

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda0;->f$0:Ldev/local/hotspot/Redirect;

    invoke-virtual {v0}, Landroid/telecom/CallRedirectionService;->placeCallUnmodified()V

    return-void
.end method
