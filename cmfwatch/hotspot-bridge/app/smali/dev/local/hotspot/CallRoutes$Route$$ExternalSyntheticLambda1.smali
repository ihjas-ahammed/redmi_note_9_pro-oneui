.class public final synthetic Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/CallRoutes$Route;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/CallRoutes$Route;Ljava/lang/String;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;->f$0:Ldev/local/hotspot/CallRoutes$Route;

    iput-object p2, p0, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 2

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;->f$0:Ldev/local/hotspot/CallRoutes$Route;

    iget-object v1, p0, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;->f$1:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ldev/local/hotspot/CallRoutes$Route;->lambda$checkDial$1$dev-local-hotspot-CallRoutes$Route(Ljava/lang/String;)V

    return-void
.end method
