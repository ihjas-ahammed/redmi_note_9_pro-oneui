.class Ldev/local/hotspot/CallRoutes$Route$1;
.super Ljava/lang/Object;
.source "CallRoutes.java"

# interfaces
.implements Landroid/os/OutcomeReceiver;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Ldev/local/hotspot/CallRoutes$Route;->retrySelection(J)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Object;",
        "Landroid/os/OutcomeReceiver<",
        "Ljava/lang/Void;",
        "Landroid/telecom/CallEndpointException;",
        ">;"
    }
.end annotation


# instance fields
.field final synthetic this$1:Ldev/local/hotspot/CallRoutes$Route;


# direct methods
.method constructor <init>(Ldev/local/hotspot/CallRoutes$Route;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010
        }
        names = {
            null
        }
    .end annotation

    .line 206
    iput-object p1, p0, Ldev/local/hotspot/CallRoutes$Route$1;->this$1:Ldev/local/hotspot/CallRoutes$Route;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onError(Landroid/telecom/CallEndpointException;)V
    .locals 2

    .line 209
    invoke-virtual {p1}, Landroid/telecom/CallEndpointException;->getCode()I

    move-result p1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Endpoint change failed code="

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const-string v0, "CmfCalls"

    invoke-static {v0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 210
    return-void
.end method

.method public bridge synthetic onError(Ljava/lang/Throwable;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    .line 206
    check-cast p1, Landroid/telecom/CallEndpointException;

    invoke-virtual {p0, p1}, Ldev/local/hotspot/CallRoutes$Route$1;->onError(Landroid/telecom/CallEndpointException;)V

    return-void
.end method

.method public bridge synthetic onResult(Ljava/lang/Object;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    .line 206
    check-cast p1, Ljava/lang/Void;

    invoke-virtual {p0, p1}, Ldev/local/hotspot/CallRoutes$Route$1;->onResult(Ljava/lang/Void;)V

    return-void
.end method

.method public onResult(Ljava/lang/Void;)V
    .locals 0

    .line 207
    return-void
.end method
