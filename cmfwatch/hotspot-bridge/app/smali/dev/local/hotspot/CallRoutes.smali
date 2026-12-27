.class public final Ldev/local/hotspot/CallRoutes;
.super Landroid/telecom/InCallService;
.source "CallRoutes.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Ldev/local/hotspot/CallRoutes$Route;
    }
.end annotation


# static fields
.field private static final TAG:Ljava/lang/String; = "CmfCalls"


# instance fields
.field private available:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Landroid/telecom/CallEndpoint;",
            ">;"
        }
    .end annotation
.end field

.field private final main:Landroid/os/Handler;

.field private final routes:Ljava/util/IdentityHashMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/IdentityHashMap<",
            "Landroid/telecom/Call;",
            "Ldev/local/hotspot/CallRoutes$Route;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method static bridge synthetic -$$Nest$fgetavailable(Ldev/local/hotspot/CallRoutes;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Ldev/local/hotspot/CallRoutes;->available:Ljava/util/List;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgetmain(Ldev/local/hotspot/CallRoutes;)Landroid/os/Handler;
    .locals 0

    iget-object p0, p0, Ldev/local/hotspot/CallRoutes;->main:Landroid/os/Handler;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgetroutes(Ldev/local/hotspot/CallRoutes;)Ljava/util/IdentityHashMap;
    .locals 0

    iget-object p0, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smexcluded(Landroid/telecom/Call$Details;)Z
    .locals 0

    invoke-static {p0}, Ldev/local/hotspot/CallRoutes;->excluded(Landroid/telecom/Call$Details;)Z

    move-result p0

    return p0
.end method

.method static bridge synthetic -$$Nest$smheadphones(Landroid/bluetooth/BluetoothDevice;)Z
    .locals 0

    invoke-static {p0}, Ldev/local/hotspot/CallRoutes;->headphones(Landroid/bluetooth/BluetoothDevice;)Z

    move-result p0

    return p0
.end method

.method public constructor <init>()V
    .locals 2

    .line 19
    invoke-direct {p0}, Landroid/telecom/InCallService;-><init>()V

    .line 21
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Ldev/local/hotspot/CallRoutes;->main:Landroid/os/Handler;

    .line 22
    invoke-static {}, Ljava/util/Collections;->emptyList()Ljava/util/List;

    move-result-object v0

    iput-object v0, p0, Ldev/local/hotspot/CallRoutes;->available:Ljava/util/List;

    .line 23
    new-instance v0, Ljava/util/IdentityHashMap;

    invoke-direct {v0}, Ljava/util/IdentityHashMap;-><init>()V

    iput-object v0, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    return-void
.end method

.method private static excluded(Landroid/telecom/Call$Details;)Z
    .locals 0

    .line 52
    invoke-virtual {p0}, Landroid/telecom/Call$Details;->getCallProperties()I

    move-result p0

    and-int/lit16 p0, p0, 0x845

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method private static headphones(Landroid/bluetooth/BluetoothDevice;)Z
    .locals 1

    .line 240
    invoke-virtual {p0}, Landroid/bluetooth/BluetoothDevice;->getBluetoothClass()Landroid/bluetooth/BluetoothClass;

    move-result-object p0

    .line 241
    const/4 v0, 0x0

    if-nez p0, :cond_0

    return v0

    .line 242
    :cond_0
    invoke-virtual {p0}, Landroid/bluetooth/BluetoothClass;->getDeviceClass()I

    move-result p0

    sparse-switch p0, :sswitch_data_0

    .line 247
    return v0

    .line 246
    :sswitch_0
    const/4 p0, 0x1

    return p0

    :sswitch_data_0
    .sparse-switch
        0x404 -> :sswitch_0
        0x408 -> :sswitch_0
        0x418 -> :sswitch_0
    .end sparse-switch
.end method

.method private static localLink(Landroid/telecom/Call$Details;)Z
    .locals 3

    .line 59
    invoke-virtual {p0}, Landroid/telecom/Call$Details;->getAccountHandle()Landroid/telecom/PhoneAccountHandle;

    move-result-object v0

    const/4 v1, 0x0

    if-nez v0, :cond_0

    return v1

    .line 60
    :cond_0
    invoke-virtual {p0}, Landroid/telecom/Call$Details;->getAccountHandle()Landroid/telecom/PhoneAccountHandle;

    move-result-object p0

    invoke-virtual {p0}, Landroid/telecom/PhoneAccountHandle;->getComponentName()Landroid/content/ComponentName;

    move-result-object p0

    .line 61
    const-string v0, "dev.local.watchrecorder.LocalLink"

    invoke-virtual {p0}, Landroid/content/ComponentName;->getClassName()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_2

    .line 62
    invoke-virtual {p0}, Landroid/content/ComponentName;->getPackageName()Ljava/lang/String;

    move-result-object v0

    const-string v2, "dev.local.watchrecorder"

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1

    .line 63
    invoke-virtual {p0}, Landroid/content/ComponentName;->getPackageName()Ljava/lang/String;

    move-result-object v0

    const-string v2, "dev.local.macros"

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1

    .line 64
    invoke-virtual {p0}, Landroid/content/ComponentName;->getPackageName()Ljava/lang/String;

    move-result-object p0

    const-string v0, "dev.local.hotspot"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_2

    :cond_1
    const/4 v1, 0x1

    goto :goto_0

    :cond_2
    nop

    .line 61
    :goto_0
    return v1
.end method


# virtual methods
.method public onAvailableCallEndpointsChanged(Ljava/util/List;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Landroid/telecom/CallEndpoint;",
            ">;)V"
        }
    .end annotation

    .line 80
    iput-object p1, p0, Ldev/local/hotspot/CallRoutes;->available:Ljava/util/List;

    .line 81
    return-void
.end method

.method public onCallAdded(Landroid/telecom/Call;)V
    .locals 9

    .line 26
    invoke-virtual {p1}, Landroid/telecom/Call;->getDetails()Landroid/telecom/Call$Details;

    move-result-object v0

    .line 27
    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getState()I

    move-result v1

    .line 28
    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->localLink(Landroid/telecom/Call$Details;)Z

    move-result v2

    .line 29
    const/4 v3, 0x0

    const/4 v4, 0x1

    if-nez v2, :cond_0

    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getCallDirection()I

    move-result v5

    if-nez v5, :cond_0

    move v5, v4

    goto :goto_0

    :cond_0
    move v5, v3

    .line 30
    :goto_0
    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->excluded(Landroid/telecom/Call$Details;)Z

    move-result v6

    if-nez v6, :cond_b

    iget-object v6, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    invoke-virtual {v6, p1}, Ljava/util/IdentityHashMap;->containsKey(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_1

    goto/16 :goto_5

    .line 31
    :cond_1
    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getHandle()Landroid/net/Uri;

    move-result-object v6

    if-eqz v6, :cond_2

    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getHandle()Landroid/net/Uri;

    move-result-object v6

    invoke-virtual {v6}, Landroid/net/Uri;->getScheme()Ljava/lang/String;

    move-result-object v6

    const-string v7, "tel"

    invoke-virtual {v7, v6}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_2

    move v6, v4

    goto :goto_1

    :cond_2
    move v6, v3

    .line 32
    :goto_1
    if-nez v5, :cond_4

    if-nez v2, :cond_4

    if-eqz v6, :cond_4

    .line 34
    :try_start_0
    const-class v7, Landroid/telephony/TelephonyManager;

    invoke-virtual {p0, v7}, Ldev/local/hotspot/CallRoutes;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Landroid/telephony/TelephonyManager;

    .line 35
    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getHandle()Landroid/net/Uri;

    move-result-object v8

    invoke-virtual {v8}, Landroid/net/Uri;->getSchemeSpecificPart()Ljava/lang/String;

    move-result-object v8

    .line 34
    invoke-virtual {v7, v8}, Landroid/telephony/TelephonyManager;->isEmergencyNumber(Ljava/lang/String;)Z

    move-result v7
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    if-eqz v7, :cond_3

    .line 35
    return-void

    .line 36
    :cond_3
    goto :goto_2

    :catch_0
    move-exception p1

    return-void

    .line 38
    :cond_4
    :goto_2
    if-nez v2, :cond_6

    if-eqz v6, :cond_6

    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getCallDirection()I

    move-result v6

    if-ne v6, v4, :cond_6

    const/16 v6, 0x9

    if-eq v1, v6, :cond_5

    if-eq v1, v4, :cond_5

    const/16 v6, 0x8

    if-eq v1, v6, :cond_5

    if-nez v1, :cond_6

    :cond_5
    move v6, v4

    goto :goto_3

    :cond_6
    move v6, v3

    .line 41
    :goto_3
    new-instance v7, Ldev/local/hotspot/CallRoutes$Route;

    invoke-direct {v7, p0, p1, v5, v2}, Ldev/local/hotspot/CallRoutes$Route;-><init>(Ldev/local/hotspot/CallRoutes;Landroid/telecom/Call;ZZ)V

    .line 42
    iget-object v8, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    invoke-virtual {v8, p1, v7}, Ljava/util/IdentityHashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 43
    iget-object v8, p0, Ldev/local/hotspot/CallRoutes;->main:Landroid/os/Handler;

    invoke-virtual {p1, v7, v8}, Landroid/telecom/Call;->registerCallback(Landroid/telecom/Call$Callback;Landroid/os/Handler;)V

    .line 45
    const/4 p1, 0x4

    if-eq v1, p1, :cond_7

    const/4 p1, 0x3

    if-eq v1, p1, :cond_7

    if-eqz v5, :cond_8

    const/4 p1, 0x2

    if-eq v1, p1, :cond_8

    const/16 p1, 0xd

    if-eq v1, p1, :cond_8

    :cond_7
    move v3, v4

    :cond_8
    iput-boolean v3, v7, Ldev/local/hotspot/CallRoutes$Route;->answered:Z

    .line 47
    if-eqz v2, :cond_9

    invoke-virtual {v7}, Ldev/local/hotspot/CallRoutes$Route;->start()V

    goto :goto_4

    .line 48
    :cond_9
    if-eqz v6, :cond_a

    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getCreationTimeMillis()J

    move-result-wide v0

    invoke-virtual {v7, v0, v1}, Ldev/local/hotspot/CallRoutes$Route;->checkDial(J)V

    .line 49
    :cond_a
    :goto_4
    return-void

    .line 30
    :cond_b
    :goto_5
    return-void
.end method

.method public onCallAudioStateChanged(Landroid/telecom/CallAudioState;)V
    .locals 3

    .line 76
    iget-object p1, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    invoke-virtual {p1}, Ljava/util/IdentityHashMap;->values()Ljava/util/Collection;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_0
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ldev/local/hotspot/CallRoutes$Route;

    const-wide/16 v1, 0x0

    invoke-virtual {v0, v1, v2}, Ldev/local/hotspot/CallRoutes$Route;->schedule(J)V

    goto :goto_0

    .line 77
    :cond_0
    return-void
.end method

.method public onCallEndpointRequested(Landroid/telecom/CallEndpoint;)V
    .locals 5

    .line 86
    nop

    .line 87
    invoke-virtual {p0}, Ldev/local/hotspot/CallRoutes;->getCalls()Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    const/4 v1, 0x0

    :cond_0
    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_4

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/telecom/Call;

    .line 88
    invoke-virtual {v2}, Landroid/telecom/Call;->getDetails()Landroid/telecom/Call$Details;

    move-result-object v3

    invoke-virtual {v3}, Landroid/telecom/Call$Details;->getState()I

    move-result v3

    .line 89
    const/4 v4, 0x3

    if-eq v3, v4, :cond_0

    const/4 v4, 0x7

    if-eq v3, v4, :cond_0

    const/16 v4, 0xa

    if-ne v3, v4, :cond_1

    .line 90
    goto :goto_0

    .line 91
    :cond_1
    if-nez v1, :cond_3

    iget-object v1, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    invoke-virtual {v1, v2}, Ljava/util/IdentityHashMap;->containsKey(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_2

    goto :goto_1

    .line 92
    :cond_2
    iget-object v1, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    invoke-virtual {v1, v2}, Ljava/util/IdentityHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ldev/local/hotspot/CallRoutes$Route;

    .line 93
    goto :goto_0

    .line 91
    :cond_3
    :goto_1
    return-void

    .line 94
    :cond_4
    if-eqz v1, :cond_6

    iget-boolean v0, v1, Ldev/local/hotspot/CallRoutes$Route;->local:Z

    if-nez v0, :cond_6

    if-nez p1, :cond_5

    goto :goto_2

    .line 95
    :cond_5
    iput-object p1, v1, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    .line 96
    invoke-virtual {v1}, Ldev/local/hotspot/CallRoutes$Route;->start()V

    .line 97
    invoke-virtual {p1}, Landroid/telecom/CallEndpoint;->getEndpointType()I

    move-result p1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Manual output type="

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const-string v0, "CmfCalls"

    invoke-static {v0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 98
    return-void

    .line 94
    :cond_6
    :goto_2
    return-void
.end method

.method public onCallRemoved(Landroid/telecom/Call;)V
    .locals 2

    .line 68
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes;->routes:Ljava/util/IdentityHashMap;

    invoke-virtual {v0, p1}, Ljava/util/IdentityHashMap;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ldev/local/hotspot/CallRoutes$Route;

    .line 69
    if-eqz v0, :cond_0

    .line 70
    iget-object v1, p0, Ldev/local/hotspot/CallRoutes;->main:Landroid/os/Handler;

    invoke-virtual {v1, v0}, Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V

    .line 71
    invoke-virtual {p1, v0}, Landroid/telecom/Call;->unregisterCallback(Landroid/telecom/Call$Callback;)V

    .line 73
    :cond_0
    return-void
.end method
