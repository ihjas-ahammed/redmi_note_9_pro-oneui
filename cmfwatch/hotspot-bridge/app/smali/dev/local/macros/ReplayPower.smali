.class final Ldev/local/macros/ReplayPower;
.super Ljava/lang/Object;
.source "ReplayPower.java"

# interfaces
.implements Ljava/lang/AutoCloseable;


# static fields
.field private static system:Landroid/content/Context;


# instance fields
.field private final lock:Landroid/os/PowerManager$WakeLock;


# direct methods
.method constructor <init>(Z)V
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 22
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 23
    invoke-static {}, Ldev/local/macros/ReplayPower;->context()Landroid/content/Context;

    move-result-object v0

    const-class v1, Landroid/os/PowerManager;

    invoke-virtual {v0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/PowerManager;

    .line 24
    if-eqz p1, :cond_0

    const/4 v1, 0x1

    goto :goto_0

    .line 25
    :cond_0
    const v1, 0x2000000a

    .line 26
    :goto_0
    if-eqz p1, :cond_1

    const-string p1, "TapMacros:WatchCapture"

    goto :goto_1

    :cond_1
    const-string p1, "TapMacros:Playback"

    :goto_1
    invoke-virtual {v0, v1, p1}, Landroid/os/PowerManager;->newWakeLock(ILjava/lang/String;)Landroid/os/PowerManager$WakeLock;

    move-result-object p1

    iput-object p1, p0, Ldev/local/macros/ReplayPower;->lock:Landroid/os/PowerManager$WakeLock;

    .line 27
    iget-object p1, p0, Ldev/local/macros/ReplayPower;->lock:Landroid/os/PowerManager$WakeLock;

    invoke-virtual {p1}, Landroid/os/PowerManager$WakeLock;->acquire()V

    .line 28
    return-void
.end method

.method static context()Landroid/content/Context;
    .locals 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 13
    sget-object v0, Ldev/local/macros/ReplayPower;->system:Landroid/content/Context;

    if-nez v0, :cond_0

    .line 14
    invoke-static {}, Landroid/os/Looper;->prepareMainLooper()V

    .line 15
    const-string v0, "android.app.ActivityThread"

    invoke-static {v0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    .line 16
    const-string v1, "initializeMainlineModules"

    const/4 v2, 0x0

    new-array v3, v2, [Ljava/lang/Class;

    invoke-virtual {v0, v1, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v3, v2, [Ljava/lang/Object;

    const/4 v4, 0x0

    invoke-virtual {v1, v4, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 17
    const-string v1, "getSystemContext"

    new-array v3, v2, [Ljava/lang/Class;

    invoke-virtual {v0, v1, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    const-string v3, "systemMain"

    new-array v5, v2, [Ljava/lang/Class;

    invoke-virtual {v0, v3, v5}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    new-array v3, v2, [Ljava/lang/Object;

    invoke-virtual {v0, v4, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    new-array v2, v2, [Ljava/lang/Object;

    invoke-virtual {v1, v0, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/content/Context;

    sput-object v0, Ldev/local/macros/ReplayPower;->system:Landroid/content/Context;

    .line 19
    :cond_0
    sget-object v0, Ldev/local/macros/ReplayPower;->system:Landroid/content/Context;

    return-object v0
.end method


# virtual methods
.method public close()V
    .locals 1

    .line 30
    iget-object v0, p0, Ldev/local/macros/ReplayPower;->lock:Landroid/os/PowerManager$WakeLock;

    invoke-virtual {v0}, Landroid/os/PowerManager$WakeLock;->release()V

    return-void
.end method
