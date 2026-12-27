.class final Ldev/local/hotspot/Hotspot;
.super Ljava/lang/Object;
.source "Hotspot.java"

# interfaces
.implements Landroid/net/TetheringManager$TetheringEventCallback;


# static fields
.field private static active:Ldev/local/hotspot/Hotspot;

.field static skipWriteCheck:Z


# instance fields
.field private final handler:Landroid/os/Handler;

.field private registered:Z

.field private final result:Ljava/util/function/Consumer;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/function/Consumer<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private target:Ljava/lang/Boolean;

.field private final tm:Landroid/net/TetheringManager;


# direct methods
.method static bridge synthetic -$$Nest$mfinish(Ldev/local/hotspot/Hotspot;Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0, p1}, Ldev/local/hotspot/Hotspot;->finish(Ljava/lang/String;)V

    return-void
.end method

.method private constructor <init>(Landroid/content/Context;Ljava/util/function/Consumer;)V
    .locals 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            "Ljava/util/function/Consumer<",
            "Ljava/lang/String;",
            ">;)V"
        }
    .end annotation

    .line 18
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 13
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Ldev/local/hotspot/Hotspot;->handler:Landroid/os/Handler;

    .line 19
    const-class v0, Landroid/net/TetheringManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/net/TetheringManager;

    iput-object p1, p0, Ldev/local/hotspot/Hotspot;->tm:Landroid/net/TetheringManager;

    .line 20
    iput-object p2, p0, Ldev/local/hotspot/Hotspot;->result:Ljava/util/function/Consumer;

    .line 21
    return-void
.end method

.method private begin()V
    .locals 4

    .line 31
    :try_start_0
    iget-object v0, p0, Ldev/local/hotspot/Hotspot;->handler:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0}, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/Hotspot;)V

    const-wide/16 v2, 0x3a98

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 32
    iget-object v0, p0, Ldev/local/hotspot/Hotspot;->tm:Landroid/net/TetheringManager;

    iget-object v1, p0, Ldev/local/hotspot/Hotspot;->handler:Landroid/os/Handler;

    invoke-static {v1}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v2, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda0;

    invoke-direct {v2, v1}, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda0;-><init>(Landroid/os/Handler;)V

    invoke-virtual {v0, v2, p0}, Landroid/net/TetheringManager;->registerTetheringEventCallback(Ljava/util/concurrent/Executor;Landroid/net/TetheringManager$TetheringEventCallback;)V

    .line 33
    const/4 v0, 0x1

    iput-boolean v0, p0, Ldev/local/hotspot/Hotspot;->registered:Z
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    .line 34
    goto :goto_0

    :catch_0
    move-exception v0

    invoke-virtual {v0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Class;->getSimpleName()Ljava/lang/String;

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "Hotspot unavailable: "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Ldev/local/hotspot/Hotspot;->finish(Ljava/lang/String;)V

    .line 35
    :goto_0
    return-void
.end method

.method private finish(Ljava/lang/String;)V
    .locals 2

    .line 57
    sget-object v0, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    if-eq v0, p0, :cond_0

    return-void

    .line 58
    :cond_0
    const/4 v0, 0x0

    sput-object v0, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    .line 59
    iget-boolean v1, p0, Ldev/local/hotspot/Hotspot;->registered:Z

    if-eqz v1, :cond_1

    iget-object v1, p0, Ldev/local/hotspot/Hotspot;->tm:Landroid/net/TetheringManager;

    invoke-virtual {v1, p0}, Landroid/net/TetheringManager;->unregisterTetheringEventCallback(Landroid/net/TetheringManager$TetheringEventCallback;)V

    .line 60
    :cond_1
    iget-object v1, p0, Ldev/local/hotspot/Hotspot;->handler:Landroid/os/Handler;

    invoke-virtual {v1, v0}, Landroid/os/Handler;->removeCallbacksAndMessages(Ljava/lang/Object;)V

    .line 61
    const-string v0, "Hotspot123"

    invoke-static {v0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 62
    iget-object v0, p0, Ldev/local/hotspot/Hotspot;->result:Ljava/util/function/Consumer;

    invoke-interface {v0, p1}, Ljava/util/function/Consumer;->accept(Ljava/lang/Object;)V

    .line 63
    return-void
.end method

.method static toggle(Landroid/content/Context;Ljava/util/function/Consumer;)V
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            "Ljava/util/function/Consumer<",
            "Ljava/lang/String;",
            ">;)V"
        }
    .end annotation

    .line 23
    invoke-static {p0}, Landroid/provider/Settings$System;->canWrite(Landroid/content/Context;)Z

    move-result v0

    sget-object v1, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    if-eqz v1, :cond_0

    const/4 v1, 0x1

    goto :goto_0

    :cond_0
    const/4 v1, 0x0

    :goto_0
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "toggle called, canWrite="

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, " active="

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "Hotspot123"

    invoke-static {v1, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 24
    sget-object v0, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    if-eqz v0, :cond_1

    return-void

    .line 25
    :cond_1
    sget-boolean v0, Ldev/local/hotspot/Hotspot;->skipWriteCheck:Z

    if-nez v0, :cond_2

    invoke-static {p0}, Landroid/provider/Settings$System;->canWrite(Landroid/content/Context;)Z

    move-result v0

    if-nez v0, :cond_2

    const-string p0, "Allow Hotspot 123 to modify system settings"

    invoke-interface {p1, p0}, Ljava/util/function/Consumer;->accept(Ljava/lang/Object;)V

    return-void

    .line 26
    :cond_2
    new-instance v0, Ldev/local/hotspot/Hotspot;

    invoke-direct {v0, p0, p1}, Ldev/local/hotspot/Hotspot;-><init>(Landroid/content/Context;Ljava/util/function/Consumer;)V

    sput-object v0, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    .line 27
    sget-object p0, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    invoke-direct {p0}, Ldev/local/hotspot/Hotspot;->begin()V

    .line 28
    return-void
.end method


# virtual methods
.method synthetic lambda$begin$0$dev-local-hotspot-Hotspot()V
    .locals 1

    .line 31
    const-string v0, "Hotspot change timed out"

    invoke-direct {p0, v0}, Ldev/local/hotspot/Hotspot;->finish(Ljava/lang/String;)V

    return-void
.end method

.method public onTetheredInterfacesChanged(Ljava/util/Set;)V
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Set<",
            "Landroid/net/TetheringInterface;",
            ">;)V"
        }
    .end annotation

    .line 37
    sget-object v0, Ldev/local/hotspot/Hotspot;->active:Ldev/local/hotspot/Hotspot;

    if-eq v0, p0, :cond_0

    return-void

    .line 38
    :cond_0
    nop

    .line 39
    invoke-interface {p1}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p1

    const/4 v0, 0x0

    move v1, v0

    :cond_1
    :goto_0
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_2

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/net/TetheringInterface;

    invoke-virtual {v2}, Landroid/net/TetheringInterface;->getType()I

    move-result v2

    if-nez v2, :cond_1

    const/4 v1, 0x1

    goto :goto_0

    .line 40
    :cond_2
    iget-object p1, p0, Ldev/local/hotspot/Hotspot;->target:Ljava/lang/Boolean;

    if-eqz p1, :cond_5

    .line 41
    iget-object p1, p0, Ldev/local/hotspot/Hotspot;->target:Ljava/lang/Boolean;

    invoke-virtual {p1}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1

    if-ne p1, v1, :cond_4

    if-eqz v1, :cond_3

    const-string p1, "Hotspot on"

    goto :goto_1

    :cond_3
    const-string p1, "Hotspot off"

    :goto_1
    invoke-direct {p0, p1}, Ldev/local/hotspot/Hotspot;->finish(Ljava/lang/String;)V

    .line 42
    :cond_4
    return-void

    .line 44
    :cond_5
    xor-int/lit8 p1, v1, 0x1

    invoke-static {p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p1

    iput-object p1, p0, Ldev/local/hotspot/Hotspot;->target:Ljava/lang/Boolean;

    .line 45
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "current on="

    invoke-virtual {p1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v2, ", toggling"

    invoke-virtual {p1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const-string v2, "Hotspot123"

    invoke-static {v2, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 47
    :try_start_0
    new-instance p1, Landroid/net/TetheringManager$TetheringRequest$Builder;

    invoke-direct {p1, v0}, Landroid/net/TetheringManager$TetheringRequest$Builder;-><init>(I)V

    invoke-virtual {p1}, Landroid/net/TetheringManager$TetheringRequest$Builder;->build()Landroid/net/TetheringManager$TetheringRequest;

    move-result-object p1

    .line 48
    if-eqz v1, :cond_6

    iget-object v0, p0, Ldev/local/hotspot/Hotspot;->tm:Landroid/net/TetheringManager;

    iget-object v1, p0, Ldev/local/hotspot/Hotspot;->handler:Landroid/os/Handler;

    invoke-static {v1}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v3, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda0;

    invoke-direct {v3, v1}, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda0;-><init>(Landroid/os/Handler;)V

    new-instance v1, Ldev/local/hotspot/Hotspot$1;

    invoke-direct {v1, p0}, Ldev/local/hotspot/Hotspot$1;-><init>(Ldev/local/hotspot/Hotspot;)V

    invoke-virtual {v0, p1, v3, v1}, Landroid/net/TetheringManager;->stopTethering(Landroid/net/TetheringManager$TetheringRequest;Ljava/util/concurrent/Executor;Landroid/net/TetheringManager$StopTetheringCallback;)V

    goto :goto_2

    .line 51
    :cond_6
    iget-object v0, p0, Ldev/local/hotspot/Hotspot;->tm:Landroid/net/TetheringManager;

    iget-object v1, p0, Ldev/local/hotspot/Hotspot;->handler:Landroid/os/Handler;

    invoke-static {v1}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v3, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda0;

    invoke-direct {v3, v1}, Ldev/local/hotspot/Hotspot$$ExternalSyntheticLambda0;-><init>(Landroid/os/Handler;)V

    new-instance v1, Ldev/local/hotspot/Hotspot$2;

    invoke-direct {v1, p0}, Ldev/local/hotspot/Hotspot$2;-><init>(Ldev/local/hotspot/Hotspot;)V

    invoke-virtual {v0, p1, v3, v1}, Landroid/net/TetheringManager;->startTethering(Landroid/net/TetheringManager$TetheringRequest;Ljava/util/concurrent/Executor;Landroid/net/TetheringManager$StartTetheringCallback;)V
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    .line 54
    :goto_2
    goto :goto_3

    :catch_0
    move-exception p1

    const-string v0, "fail"

    invoke-static {v2, v0, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    invoke-virtual {p1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/Class;->getSimpleName()Ljava/lang/String;

    move-result-object p1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Hotspot unavailable: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ldev/local/hotspot/Hotspot;->finish(Ljava/lang/String;)V

    .line 55
    :goto_3
    return-void
.end method
