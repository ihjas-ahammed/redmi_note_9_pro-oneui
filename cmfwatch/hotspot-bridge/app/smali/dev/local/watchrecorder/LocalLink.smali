.class public final Ldev/local/watchrecorder/LocalLink;
.super Landroid/telecom/ConnectionService;
.source "LocalLink.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Ldev/local/watchrecorder/LocalLink$Session;
    }
.end annotation


# static fields
.field private static volatile current:Ldev/local/watchrecorder/LocalLink$Session;

.field private static final main:Landroid/os/Handler;

.field private static pending:Ljava/lang/String;

.field private static pendingAddress:Ljava/lang/String;

.field private static pendingDisconnect:Ljava/util/function/BooleanSupplier;


# direct methods
.method static bridge synthetic -$$Nest$sfgetcurrent()Ldev/local/watchrecorder/LocalLink$Session;
    .locals 1

    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    return-object v0
.end method

.method static bridge synthetic -$$Nest$sfgetmain()Landroid/os/Handler;
    .locals 1

    sget-object v0, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    return-object v0
.end method

.method static bridge synthetic -$$Nest$sfputcurrent(Ldev/local/watchrecorder/LocalLink$Session;)V
    .locals 0

    sput-object p0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    return-void
.end method

.method static bridge synthetic -$$Nest$smmiles(Ljava/lang/String;)Z
    .locals 0

    invoke-static {p0}, Ldev/local/watchrecorder/LocalLink;->miles(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method static bridge synthetic -$$Nest$smselectWatch(Ldev/local/watchrecorder/LocalLink$Session;)V
    .locals 0

    invoke-static {p0}, Ldev/local/watchrecorder/LocalLink;->selectWatch(Ldev/local/watchrecorder/LocalLink$Session;)V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 2

    .line 29
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    sput-object v0, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    .line 14
    invoke-direct {p0}, Landroid/telecom/ConnectionService;-><init>()V

    return-void
.end method

.method public static begin(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 72
    invoke-static {p1}, Ldev/local/watchrecorder/LocalLink;->miles(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    const-string v0, "Miles"

    goto :goto_0

    :cond_0
    if-eqz p1, :cond_1

    const-string v0, "macro-"

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1

    const-string v0, "macro"

    goto :goto_0

    :cond_1
    const-string v0, "45"

    :goto_0
    invoke-static {p0, p1, v0}, Ldev/local/watchrecorder/LocalLink;->begin(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    .line 73
    return-void
.end method

.method static begin(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 76
    const/4 v0, 0x0

    invoke-static {p0, p1, p2, v0}, Ldev/local/watchrecorder/LocalLink;->begin(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/BooleanSupplier;)V

    .line 77
    return-void
.end method

.method public static begin(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/BooleanSupplier;)V
    .locals 5
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 82
    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    .line 83
    invoke-virtual {v0}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v1

    .line 84
    sget-object v2, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-nez v2, :cond_1

    sget-object v2, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    if-nez v2, :cond_1

    invoke-virtual {v0}, Landroid/media/AudioManager;->getMode()I

    move-result v0

    const/4 v2, 0x2

    if-ne v0, v2, :cond_1

    .line 85
    invoke-static {v1}, Ldev/local/watchrecorder/LocalLink;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v0

    if-eqz v0, :cond_1

    if-eqz p1, :cond_1

    const-string v0, "[a-zA-Z0-9-]+"

    invoke-virtual {p1, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1

    .line 87
    const-class v0, Landroid/telecom/TelecomManager;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/telecom/TelecomManager;

    .line 88
    new-instance v2, Landroid/telecom/PhoneAccountHandle;

    new-instance v3, Landroid/content/ComponentName;

    const-class v4, Ldev/local/watchrecorder/LocalLink;

    invoke-direct {v3, p0, v4}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {p1}, Ldev/local/watchrecorder/LocalLink;->miles(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_0

    const-string v4, "CMF-Miles"

    goto :goto_0

    :cond_0
    const-string v4, "CMF"

    :goto_0
    invoke-direct {v2, v3, v4}, Landroid/telecom/PhoneAccountHandle;-><init>(Landroid/content/ComponentName;Ljava/lang/String;)V

    .line 89
    invoke-static {p0, p1}, Ldev/local/watchrecorder/LocalLink;->displayName(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {v2, p0}, Landroid/telecom/PhoneAccount;->builder(Landroid/telecom/PhoneAccountHandle;Ljava/lang/CharSequence;)Landroid/telecom/PhoneAccount$Builder;

    move-result-object p0

    .line 90
    const/16 v3, 0x800

    invoke-virtual {p0, v3}, Landroid/telecom/PhoneAccount$Builder;->setCapabilities(I)Landroid/telecom/PhoneAccount$Builder;

    move-result-object p0

    const-string v3, "watchrec"

    invoke-virtual {p0, v3}, Landroid/telecom/PhoneAccount$Builder;->addSupportedUriScheme(Ljava/lang/String;)Landroid/telecom/PhoneAccount$Builder;

    move-result-object p0

    invoke-virtual {p0}, Landroid/telecom/PhoneAccount$Builder;->build()Landroid/telecom/PhoneAccount;

    move-result-object p0

    .line 89
    invoke-virtual {v0, p0}, Landroid/telecom/TelecomManager;->registerPhoneAccount(Landroid/telecom/PhoneAccount;)V

    .line 91
    new-instance p0, Landroid/os/Bundle;

    invoke-direct {p0}, Landroid/os/Bundle;-><init>()V

    .line 92
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "watchrec:"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {p2}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p2

    const-string v3, "android.telecom.extra.INCOMING_CALL_ADDRESS"

    invoke-virtual {p0, v3, p2}, Landroid/os/Bundle;->putParcelable(Ljava/lang/String;Landroid/os/Parcelable;)V

    .line 93
    invoke-virtual {v1}, Landroid/media/AudioDeviceInfo;->getAddress()Ljava/lang/String;

    move-result-object p2

    sput-object p2, Ldev/local/watchrecorder/LocalLink;->pendingAddress:Ljava/lang/String;

    .line 94
    sput-object p3, Ldev/local/watchrecorder/LocalLink;->pendingDisconnect:Ljava/util/function/BooleanSupplier;

    .line 95
    sput-object p1, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    .line 96
    sget-object p2, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    new-instance p3, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda1;

    invoke-direct {p3, p1}, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda1;-><init>(Ljava/lang/String;)V

    const-wide/16 v3, 0x1770

    invoke-virtual {p2, p3, v3, v4}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 97
    invoke-virtual {v0, v2, p0}, Landroid/telecom/TelecomManager;->addNewIncomingCall(Landroid/telecom/PhoneAccountHandle;Landroid/os/Bundle;)V

    .line 98
    return-void

    .line 86
    :cond_1
    new-instance p0, Ljava/io/IOException;

    const-string p1, "Dial from the CMF watch first"

    invoke-direct {p0, p1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method private static clearPending()V
    .locals 1

    .line 218
    const/4 v0, 0x0

    sput-object v0, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    .line 219
    sput-object v0, Ldev/local/watchrecorder/LocalLink;->pendingDisconnect:Ljava/util/function/BooleanSupplier;

    .line 220
    return-void
.end method

.method private static displayName(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    .line 68
    invoke-static {p1}, Ldev/local/watchrecorder/LocalLink;->miles(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_0

    const-string p0, "Miles"

    goto :goto_0

    :cond_0
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationInfo()Landroid/content/pm/ApplicationInfo;

    move-result-object p1

    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    invoke-virtual {p1, p0}, Landroid/content/pm/ApplicationInfo;->loadLabel(Landroid/content/pm/PackageManager;)Ljava/lang/CharSequence;

    move-result-object p0

    invoke-interface {p0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object p0

    :goto_0
    return-object p0
.end method

.method public static input(Landroid/media/AudioManager;)Landroid/media/AudioDeviceInfo;
    .locals 9
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 39
    invoke-virtual {p0}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object v0

    .line 40
    invoke-static {v0}, Ldev/local/watchrecorder/LocalLink;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v1

    if-eqz v1, :cond_7

    .line 41
    nop

    .line 42
    nop

    .line 43
    const/4 v1, 0x1

    invoke-virtual {p0, v1}, Landroid/media/AudioManager;->getDevices(I)[Landroid/media/AudioDeviceInfo;

    move-result-object p0

    array-length v2, p0

    const/4 v3, 0x0

    const/4 v4, 0x0

    move-object v5, v4

    move v4, v3

    :goto_0
    if-ge v3, v2, :cond_5

    aget-object v6, p0, v3

    .line 44
    invoke-virtual {v6}, Landroid/media/AudioDeviceInfo;->getType()I

    move-result v7

    const/4 v8, 0x7

    if-eq v7, v8, :cond_0

    goto :goto_1

    .line 45
    :cond_0
    add-int/lit8 v4, v4, 0x1

    .line 46
    invoke-virtual {v0}, Landroid/media/AudioDeviceInfo;->getAddress()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/String;->isEmpty()Z

    move-result v7

    if-nez v7, :cond_1

    invoke-virtual {v0}, Landroid/media/AudioDeviceInfo;->getAddress()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v6}, Landroid/media/AudioDeviceInfo;->getAddress()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v7, v8}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v7

    if-eqz v7, :cond_1

    return-object v6

    .line 47
    :cond_1
    invoke-virtual {v0}, Landroid/media/AudioDeviceInfo;->getAddress()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/String;->isEmpty()Z

    move-result v7

    if-nez v7, :cond_2

    invoke-virtual {v6}, Landroid/media/AudioDeviceInfo;->getAddress()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/String;->isEmpty()Z

    move-result v7

    if-eqz v7, :cond_4

    .line 48
    :cond_2
    invoke-static {v6}, Ldev/local/watchrecorder/LocalLink;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result v5

    if-eqz v5, :cond_3

    return-object v6

    .line 49
    :cond_3
    move-object v5, v6

    .line 43
    :cond_4
    :goto_1
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    .line 52
    :cond_5
    if-ne v4, v1, :cond_6

    if-eqz v5, :cond_6

    return-object v5

    .line 53
    :cond_6
    new-instance p0, Ljava/io/IOException;

    const-string v0, "Cannot identify watch mic"

    invoke-direct {p0, v0}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 40
    :cond_7
    new-instance p0, Ljava/io/IOException;

    const-string v0, "Watch output unavailable"

    invoke-direct {p0, v0}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method static synthetic lambda$begin$0(Ljava/lang/String;)V
    .locals 1

    .line 96
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-nez v0, :cond_0

    sget-object v0, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->clearPending()V

    :cond_0
    return-void
.end method

.method static synthetic lambda$onCreateIncomingConnection$0(Ldev/local/watchrecorder/LocalLink$Session;)V
    .locals 2

    .line 157
    new-instance v0, Landroid/telecom/DisconnectCause;

    const/4 v1, 0x2

    invoke-direct {v0, v1}, Landroid/telecom/DisconnectCause;-><init>(I)V

    invoke-virtual {p0, v0}, Ldev/local/watchrecorder/LocalLink$Session;->setDisconnected(Landroid/telecom/DisconnectCause;)V

    .line 158
    invoke-virtual {p0}, Ldev/local/watchrecorder/LocalLink$Session;->destroy()V

    .line 159
    return-void
.end method

.method static synthetic lambda$onCreateIncomingConnection$1(Ldev/local/watchrecorder/LocalLink$Session;)V
    .locals 1

    .line 162
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-eq v0, p0, :cond_0

    return-void

    .line 163
    :cond_0
    invoke-virtual {p0}, Ldev/local/watchrecorder/LocalLink$Session;->setActive()V

    .line 165
    invoke-static {p0}, Ldev/local/watchrecorder/LocalLink;->selectWatch(Ldev/local/watchrecorder/LocalLink$Session;)V

    .line 166
    return-void
.end method

.method static synthetic lambda$replaceMusic$0(Ldev/local/watchrecorder/LocalLink$Session;Ljava/lang/String;)V
    .locals 1

    .line 118
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-ne v0, p0, :cond_0

    sget-object p0, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    invoke-static {p1}, Ldev/local/watchrecorder/LocalLink;->stop(Ljava/lang/String;)V

    .line 119
    :cond_0
    return-void
.end method

.method private static miles(Ljava/lang/String;)Z
    .locals 1

    .line 64
    if-eqz p0, :cond_0

    const-string v0, "macro-note-"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method public static ready(Landroid/content/Context;)Z
    .locals 2

    .line 57
    const-class v0, Landroid/media/AudioManager;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/media/AudioManager;

    .line 58
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    .line 59
    if-eqz v0, :cond_0

    invoke-virtual {v0}, Landroid/telecom/Connection;->getState()I

    move-result v0

    const/4 v1, 0x4

    if-ne v0, v1, :cond_0

    .line 60
    invoke-virtual {p0}, Landroid/media/AudioManager;->getMode()I

    move-result v0

    const/4 v1, 0x3

    if-ne v0, v1, :cond_0

    invoke-virtual {p0}, Landroid/media/AudioManager;->getCommunicationDevice()Landroid/media/AudioDeviceInfo;

    move-result-object p0

    invoke-static {p0}, Ldev/local/watchrecorder/LocalLink;->watch(Landroid/media/AudioDeviceInfo;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    .line 59
    :goto_0
    return p0
.end method

.method public static ready(Landroid/content/Context;Ljava/lang/String;)Z
    .locals 2

    .line 208
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    .line 209
    if-eqz v0, :cond_0

    iget-object v1, v0, Ldev/local/watchrecorder/LocalLink$Session;->owner:Ljava/lang/String;

    invoke-virtual {p1, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_0

    invoke-static {p0}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;)Z

    move-result p0

    if-eqz p0, :cond_0

    sget-object p0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-ne v0, p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method public static replaceMusic(Landroid/content/Context;Ljava/lang/String;)V
    .locals 6

    .line 103
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    .line 104
    if-eqz v0, :cond_1

    iget-object v1, v0, Ldev/local/watchrecorder/LocalLink$Session;->deferDisconnect:Ljava/util/function/BooleanSupplier;

    if-eqz v1, :cond_1

    invoke-static {p0, p1}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_1

    sget-object v1, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    if-eqz v1, :cond_0

    goto :goto_1

    .line 105
    :cond_0
    sput-object p1, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    .line 106
    iget-object v1, v0, Ldev/local/watchrecorder/LocalLink$Session;->address:Ljava/lang/String;

    sput-object v1, Ldev/local/watchrecorder/LocalLink;->pendingAddress:Ljava/lang/String;

    .line 107
    iget-object v1, v0, Ldev/local/watchrecorder/LocalLink$Session;->deferDisconnect:Ljava/util/function/BooleanSupplier;

    sput-object v1, Ldev/local/watchrecorder/LocalLink;->pendingDisconnect:Ljava/util/function/BooleanSupplier;

    .line 108
    new-instance v1, Landroid/os/Bundle;

    invoke-direct {v1}, Landroid/os/Bundle;-><init>()V

    .line 109
    const-string v2, "watchrec:1"

    invoke-static {v2}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v2

    const-string v3, "android.telecom.extra.INCOMING_CALL_ADDRESS"

    invoke-virtual {v1, v3, v2}, Landroid/os/Bundle;->putParcelable(Ljava/lang/String;Landroid/os/Parcelable;)V

    .line 111
    :try_start_0
    const-class v2, Landroid/telecom/TelecomManager;

    invoke-virtual {p0, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/telecom/TelecomManager;

    new-instance v3, Landroid/telecom/PhoneAccountHandle;

    new-instance v4, Landroid/content/ComponentName;

    const-class v5, Ldev/local/watchrecorder/LocalLink;

    invoke-direct {v4, p0, v5}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string p0, "CMF"

    invoke-direct {v3, v4, p0}, Landroid/telecom/PhoneAccountHandle;-><init>(Landroid/content/ComponentName;Ljava/lang/String;)V

    invoke-virtual {v2, v3, v1}, Landroid/telecom/TelecomManager;->addNewIncomingCall(Landroid/telecom/PhoneAccountHandle;Landroid/os/Bundle;)V
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    .line 116
    goto :goto_0

    .line 113
    :catch_0
    move-exception p0

    .line 114
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->clearPending()V

    .line 115
    const/4 p0, 0x0

    invoke-virtual {v0, p0}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    .line 117
    :goto_0
    sget-object p0, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda0;

    invoke-direct {v1, v0, p1}, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda0;-><init>(Ldev/local/watchrecorder/LocalLink$Session;Ljava/lang/String;)V

    const-wide/16 v2, 0xbb8

    invoke-virtual {p0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 120
    return-void

    .line 104
    :cond_1
    :goto_1
    return-void
.end method

.method private static selectWatch(Ldev/local/watchrecorder/LocalLink$Session;)V
    .locals 4

    .line 196
    invoke-virtual {p0}, Ldev/local/watchrecorder/LocalLink$Session;->getCallAudioState()Landroid/telecom/CallAudioState;

    move-result-object v0

    .line 197
    if-nez v0, :cond_0

    return-void

    .line 198
    :cond_0
    invoke-virtual {v0}, Landroid/telecom/CallAudioState;->getSupportedBluetoothDevices()Ljava/util/Collection;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_2

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/bluetooth/BluetoothDevice;

    .line 199
    invoke-virtual {v1}, Landroid/bluetooth/BluetoothDevice;->getAddress()Ljava/lang/String;

    move-result-object v2

    iget-object v3, p0, Ldev/local/watchrecorder/LocalLink$Session;->address:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1

    .line 200
    invoke-virtual {p0, v1}, Ldev/local/watchrecorder/LocalLink$Session;->requestBluetoothAudio(Landroid/bluetooth/BluetoothDevice;)V

    .line 201
    return-void

    .line 203
    :cond_1
    goto :goto_0

    .line 204
    :cond_2
    return-void
.end method

.method public static stop()V
    .locals 2

    .line 223
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->clearPending()V

    .line 224
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-eqz v0, :cond_0

    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    .line 225
    :cond_0
    return-void
.end method

.method public static stop(Ljava/lang/String;)V
    .locals 1

    .line 213
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->clearPending()V

    .line 214
    :cond_0
    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    if-eqz v0, :cond_1

    sget-object v0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    iget-object v0, v0, Ldev/local/watchrecorder/LocalLink$Session;->owner:Ljava/lang/String;

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    sget-object p0, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    const/4 v0, 0x0

    invoke-virtual {p0, v0}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    .line 215
    :cond_1
    return-void
.end method

.method static watch(Landroid/media/AudioDeviceInfo;)Z
    .locals 2

    .line 32
    if-eqz p0, :cond_0

    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getType()I

    move-result v0

    const/4 v1, 0x7

    if-ne v0, v1, :cond_0

    .line 33
    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getProductName()Ljava/lang/CharSequence;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    const-string v0, "CMF Watch Pro 2"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    .line 32
    :goto_0
    return p0
.end method


# virtual methods
.method public onCreateIncomingConnection(Landroid/telecom/PhoneAccountHandle;Landroid/telecom/ConnectionRequest;)Landroid/telecom/Connection;
    .locals 6

    .line 123
    sget-object v5, Ldev/local/watchrecorder/LocalLink;->pending:Ljava/lang/String;

    .line 124
    sget-object p1, Ldev/local/watchrecorder/LocalLink;->pendingDisconnect:Ljava/util/function/BooleanSupplier;

    .line 125
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->clearPending()V

    .line 126
    sget-object v2, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    .line 127
    const/4 v0, 0x1

    if-eqz v5, :cond_3

    if-eqz v2, :cond_0

    if-eqz p1, :cond_3

    invoke-static {p0, v5}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_0

    goto :goto_1

    .line 129
    :cond_0
    new-instance v4, Ljava/io/File;

    invoke-virtual {p0}, Ldev/local/watchrecorder/LocalLink;->getFilesDir()Ljava/io/File;

    move-result-object v1

    invoke-direct {v4, v1, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 130
    new-instance v3, Ldev/local/watchrecorder/LocalLink$1;

    invoke-direct {v3, p0, v5, v4}, Ldev/local/watchrecorder/LocalLink$1;-><init>(Ldev/local/watchrecorder/LocalLink;Ljava/lang/String;Ljava/io/File;)V

    .line 142
    iput-object p1, v3, Ldev/local/watchrecorder/LocalLink$Session;->deferDisconnect:Ljava/util/function/BooleanSupplier;

    .line 143
    iput-object v5, v3, Ldev/local/watchrecorder/LocalLink$Session;->owner:Ljava/lang/String;

    .line 144
    sget-object p1, Ldev/local/watchrecorder/LocalLink;->pendingAddress:Ljava/lang/String;

    iput-object p1, v3, Ldev/local/watchrecorder/LocalLink$Session;->address:Ljava/lang/String;

    .line 145
    sput-object v3, Ldev/local/watchrecorder/LocalLink;->current:Ldev/local/watchrecorder/LocalLink$Session;

    .line 146
    const/16 p1, 0x80

    invoke-virtual {v3, p1}, Ldev/local/watchrecorder/LocalLink$Session;->setConnectionProperties(I)V

    .line 147
    const/16 p1, 0x40

    invoke-virtual {v3, p1}, Ldev/local/watchrecorder/LocalLink$Session;->setConnectionCapabilities(I)V

    .line 148
    invoke-virtual {v3, v0}, Ldev/local/watchrecorder/LocalLink$Session;->setAudioModeIsVoip(Z)V

    .line 149
    invoke-virtual {p2}, Landroid/telecom/ConnectionRequest;->getAddress()Landroid/net/Uri;

    move-result-object p1

    invoke-virtual {v3, p1, v0}, Ldev/local/watchrecorder/LocalLink$Session;->setAddress(Landroid/net/Uri;I)V

    .line 150
    invoke-static {p0, v5}, Ldev/local/watchrecorder/LocalLink;->displayName(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v3, p1, v0}, Ldev/local/watchrecorder/LocalLink$Session;->setCallerDisplayName(Ljava/lang/String;I)V

    .line 151
    invoke-virtual {v3}, Ldev/local/watchrecorder/LocalLink$Session;->setInitializing()V

    .line 154
    invoke-virtual {v3}, Ldev/local/watchrecorder/LocalLink$Session;->setRinging()V

    .line 155
    if-eqz v2, :cond_1

    .line 156
    sget-object p1, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    new-instance p2, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda2;

    invoke-direct {p2, v2}, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda2;-><init>(Ldev/local/watchrecorder/LocalLink$Session;)V

    const-wide/16 v0, 0x384

    invoke-virtual {p1, p2, v0, v1}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 161
    :cond_1
    sget-object p1, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    new-instance p2, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda3;

    invoke-direct {p2, v3}, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda3;-><init>(Ldev/local/watchrecorder/LocalLink$Session;)V

    .line 166
    if-nez v2, :cond_2

    const-wide/16 v0, 0x12c

    goto :goto_0

    :cond_2
    const-wide/16 v0, 0xc8

    .line 161
    :goto_0
    invoke-virtual {p1, p2, v0, v1}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 167
    sget-object p1, Ldev/local/watchrecorder/LocalLink;->main:Landroid/os/Handler;

    new-instance v0, Ldev/local/watchrecorder/LocalLink$2;

    move-object v1, p0

    invoke-direct/range {v0 .. v5}, Ldev/local/watchrecorder/LocalLink$2;-><init>(Ldev/local/watchrecorder/LocalLink;Ldev/local/watchrecorder/LocalLink$Session;Ldev/local/watchrecorder/LocalLink$Session;Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {p1, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 192
    return-object v3

    .line 128
    :cond_3
    :goto_1
    new-instance p1, Landroid/telecom/DisconnectCause;

    invoke-direct {p1, v0}, Landroid/telecom/DisconnectCause;-><init>(I)V

    invoke-static {p1}, Landroid/telecom/Connection;->createFailedConnection(Landroid/telecom/DisconnectCause;)Landroid/telecom/Connection;

    move-result-object p1

    return-object p1
.end method
