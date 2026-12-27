.class abstract Ldev/local/watchrecorder/LocalLink$Session;
.super Landroid/telecom/Connection;
.source "LocalLink.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Ldev/local/watchrecorder/LocalLink;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x40a
    name = "Session"
.end annotation


# instance fields
.field address:Ljava/lang/String;

.field deferDisconnect:Ljava/util/function/BooleanSupplier;

.field owner:Ljava/lang/String;


# direct methods
.method private constructor <init>()V
    .locals 0

    .line 16
    invoke-direct {p0}, Landroid/telecom/Connection;-><init>()V

    return-void
.end method

.method synthetic constructor <init>(Ldev/local/watchrecorder/LocalLink-IA;)V
    .locals 0

    invoke-direct {p0}, Ldev/local/watchrecorder/LocalLink$Session;-><init>()V

    return-void
.end method


# virtual methods
.method abstract finish(Z)V
.end method

.method public onAbort()V
    .locals 1

    .line 25
    const/4 v0, 0x0

    invoke-virtual {p0, v0}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    return-void
.end method

.method public onDisconnect()V
    .locals 1

    .line 21
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$sfgetcurrent()Ldev/local/watchrecorder/LocalLink$Session;

    move-result-object v0

    if-eq v0, p0, :cond_0

    return-void

    .line 22
    :cond_0
    iget-object v0, p0, Ldev/local/watchrecorder/LocalLink$Session;->deferDisconnect:Ljava/util/function/BooleanSupplier;

    if-eqz v0, :cond_1

    iget-object v0, p0, Ldev/local/watchrecorder/LocalLink$Session;->deferDisconnect:Ljava/util/function/BooleanSupplier;

    invoke-interface {v0}, Ljava/util/function/BooleanSupplier;->getAsBoolean()Z

    move-result v0

    if-nez v0, :cond_2

    :cond_1
    const/4 v0, 0x1

    invoke-virtual {p0, v0}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    .line 23
    :cond_2
    return-void
.end method

.method public onReject()V
    .locals 1

    .line 24
    const/4 v0, 0x0

    invoke-virtual {p0, v0}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    return-void
.end method
