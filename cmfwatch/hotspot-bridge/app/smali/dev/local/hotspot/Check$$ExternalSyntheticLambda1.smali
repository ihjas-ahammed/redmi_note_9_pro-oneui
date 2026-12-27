.class public final synthetic Ldev/local/hotspot/Check$$ExternalSyntheticLambda1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/function/Consumer;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/Check;


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/Check;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/Check$$ExternalSyntheticLambda1;->f$0:Ldev/local/hotspot/Check;

    return-void
.end method


# virtual methods
.method public final accept(Ljava/lang/Object;)V
    .locals 1

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/Check$$ExternalSyntheticLambda1;->f$0:Ldev/local/hotspot/Check;

    check-cast p1, Ljava/lang/String;

    invoke-virtual {v0, p1}, Ldev/local/hotspot/Check;->lambda$onCreate$0$dev-local-hotspot-Check(Ljava/lang/String;)V

    return-void
.end method
