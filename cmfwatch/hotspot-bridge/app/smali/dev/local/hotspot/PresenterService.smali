.class public final Ldev/local/hotspot/PresenterService;
.super Landroid/app/Service;
.source "PresenterService.java"


# static fields
.field private static final TAG:Ljava/lang/String; = "CmfPresenter"

.field private static volatile current:Ldev/local/hotspot/PresenterService;


# instance fields
.field private volatile control:Landroid/os/Messenger;

.field private final events:Landroid/os/Messenger;

.field private keyguard:Landroid/app/KeyguardManager;

.field private lastStep:J

.field private final main:Landroid/os/Handler;

.field private pending:I

.field private power:Landroid/os/PowerManager;

.field private final queue:Ljava/lang/Object;

.field private volatile stopped:Z

.field private token:Ljava/lang/String;


# direct methods
.method public static synthetic $r8$lambda$82B4rw2EnbOGAThZffUDdKmrMhg(Ldev/local/hotspot/PresenterService;)V
    .locals 0

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    return-void
.end method

.method public static synthetic $r8$lambda$9FYpig8OJzbHilBOXaQTWNKn-Og(Ldev/local/hotspot/PresenterService;)V
    .locals 0

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->heartbeat()V

    return-void
.end method

.method public static synthetic $r8$lambda$d3yL9qQJZyLstSFrHakvoPvgrk4(Ldev/local/hotspot/PresenterService;)V
    .locals 0

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->run()V

    return-void
.end method

.method public static synthetic $r8$lambda$dkZU4GHRHM0LFAkGWN1cx53ONW8(Ldev/local/hotspot/PresenterService;Landroid/os/Message;)Z
    .locals 0

    invoke-direct {p0, p1}, Ldev/local/hotspot/PresenterService;->event(Landroid/os/Message;)Z

    move-result p0

    return p0
.end method

.method public constructor <init>()V
    .locals 4

    .line 17
    invoke-direct {p0}, Landroid/app/Service;-><init>()V

    .line 20
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    .line 21
    new-instance v0, Landroid/os/Messenger;

    new-instance v1, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v2

    new-instance v3, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda0;

    invoke-direct {v3, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/PresenterService;)V

    invoke-direct {v1, v2, v3}, Landroid/os/Handler;-><init>(Landroid/os/Looper;Landroid/os/Handler$Callback;)V

    invoke-direct {v0, v1}, Landroid/os/Messenger;-><init>(Landroid/os/Handler;)V

    iput-object v0, p0, Ldev/local/hotspot/PresenterService;->events:Landroid/os/Messenger;

    .line 23
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    iput-object v0, p0, Ldev/local/hotspot/PresenterService;->queue:Ljava/lang/Object;

    return-void
.end method

.method static attach(Landroid/os/Messenger;)V
    .locals 3

    .line 85
    sget-object v0, Ldev/local/hotspot/PresenterService;->current:Ldev/local/hotspot/PresenterService;

    .line 86
    if-eqz v0, :cond_1

    if-nez p0, :cond_0

    goto :goto_0

    .line 87
    :cond_0
    iget-object v1, v0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;

    invoke-direct {v2, v0, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda3;-><init>(Ldev/local/hotspot/PresenterService;Landroid/os/Messenger;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 92
    return-void

    .line 86
    :cond_1
    :goto_0
    return-void
.end method

.method private event(Landroid/os/Message;)Z
    .locals 6

    .line 105
    iget v0, p1, Landroid/os/Message;->sendingUid:I

    const/16 v1, 0x3ea

    const/4 v2, 0x1

    if-ne v0, v1, :cond_2

    iget v0, p1, Landroid/os/Message;->what:I

    const/4 v1, 0x2

    if-ne v0, v1, :cond_2

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v0

    if-eqz v0, :cond_2

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->visible()Z

    move-result v0

    if-nez v0, :cond_0

    goto :goto_0

    .line 106
    :cond_0
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->queue:Ljava/lang/Object;

    monitor-enter v0

    .line 107
    :try_start_0
    iget p1, p1, Landroid/os/Message;->arg1:I

    const/4 v1, 0x3

    invoke-static {v1, p1}, Ljava/lang/Math;->min(II)I

    move-result p1

    const/4 v3, -0x3

    invoke-static {v3, p1}, Ljava/lang/Math;->max(II)I

    move-result p1

    .line 108
    invoke-static {p1}, Ljava/lang/Integer;->signum(I)I

    move-result v4

    iget v5, p0, Ldev/local/hotspot/PresenterService;->pending:I

    invoke-static {v5}, Ljava/lang/Integer;->signum(I)I

    move-result v5

    if-eq v4, v5, :cond_1

    const/4 v4, 0x0

    iput v4, p0, Ldev/local/hotspot/PresenterService;->pending:I

    .line 109
    :cond_1
    iget v4, p0, Ldev/local/hotspot/PresenterService;->pending:I

    add-int/2addr v4, p1

    invoke-static {v1, v4}, Ljava/lang/Math;->min(II)I

    move-result p1

    invoke-static {v3, p1}, Ljava/lang/Math;->max(II)I

    move-result p1

    iput p1, p0, Ldev/local/hotspot/PresenterService;->pending:I

    .line 110
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v3

    iput-wide v3, p0, Ldev/local/hotspot/PresenterService;->lastStep:J

    .line 111
    iget-object p1, p0, Ldev/local/hotspot/PresenterService;->queue:Ljava/lang/Object;

    invoke-virtual {p1}, Ljava/lang/Object;->notifyAll()V

    .line 112
    monitor-exit v0

    .line 113
    return v2

    .line 112
    :catchall_0
    move-exception p1

    monitor-exit v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    throw p1

    .line 105
    :cond_2
    :goto_0
    return v2
.end method

.method private finish()V
    .locals 4

    .line 152
    iget-boolean v0, p0, Ldev/local/hotspot/PresenterService;->stopped:Z

    if-eqz v0, :cond_0

    return-void

    .line 153
    :cond_0
    const/4 v0, 0x1

    iput-boolean v0, p0, Ldev/local/hotspot/PresenterService;->stopped:Z

    .line 154
    sget-object v1, Ldev/local/hotspot/PresenterService;->current:Ldev/local/hotspot/PresenterService;

    const/4 v2, 0x0

    if-ne v1, p0, :cond_1

    sput-object v2, Ldev/local/hotspot/PresenterService;->current:Ldev/local/hotspot/PresenterService;

    .line 155
    :cond_1
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    invoke-virtual {v1, v2}, Landroid/os/Handler;->removeCallbacksAndMessages(Ljava/lang/Object;)V

    .line 156
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    if-eqz v1, :cond_2

    .line 157
    :try_start_0
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    const/4 v3, 0x0

    invoke-static {v2, v3}, Landroid/os/Message;->obtain(Landroid/os/Handler;I)Landroid/os/Message;

    move-result-object v2

    invoke-virtual {v1, v2}, Landroid/os/Messenger;->send(Landroid/os/Message;)V
    :try_end_0
    .catch Landroid/os/RemoteException; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    .line 158
    :catch_0
    move-exception v1

    :goto_0
    nop

    .line 160
    :cond_2
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    invoke-static {v1}, Ldev/local/watchrecorder/LocalLink;->stop(Ljava/lang/String;)V

    .line 161
    invoke-virtual {p0, v0}, Ldev/local/hotspot/PresenterService;->stopForeground(I)V

    .line 162
    invoke-virtual {p0}, Ldev/local/hotspot/PresenterService;->stopSelf()V

    .line 163
    const-string v0, "CmfPresenter"

    const-string v1, "Stopped"

    invoke-static {v0, v1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    .line 164
    return-void
.end method

.method private heartbeat()V
    .locals 4

    .line 95
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v0

    if-nez v0, :cond_0

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    return-void

    .line 97
    :cond_0
    const/4 v0, 0x0

    const/4 v1, 0x1

    :try_start_0
    invoke-static {v0, v1}, Landroid/os/Message;->obtain(Landroid/os/Handler;I)Landroid/os/Message;

    move-result-object v0

    .line 98
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->events:Landroid/os/Messenger;

    iput-object v1, v0, Landroid/os/Message;->replyTo:Landroid/os/Messenger;

    .line 99
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    invoke-virtual {v1, v0}, Landroid/os/Messenger;->send(Landroid/os/Message;)V

    .line 100
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda6;

    invoke-direct {v1, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/PresenterService;)V

    const-wide/16 v2, 0x3e8

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_0
    .catch Landroid/os/RemoteException; {:try_start_0 .. :try_end_0} :catch_0

    .line 101
    goto :goto_0

    :catch_0
    move-exception v0

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    .line 102
    :goto_0
    return-void
.end method

.method static synthetic lambda$attach$0(Ldev/local/hotspot/PresenterService;Landroid/os/Messenger;)V
    .locals 1

    .line 88
    sget-object v0, Ldev/local/hotspot/PresenterService;->current:Ldev/local/hotspot/PresenterService;

    if-ne v0, p0, :cond_1

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v0

    if-eqz v0, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    if-eqz v0, :cond_0

    goto :goto_0

    .line 89
    :cond_0
    iput-object p1, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    .line 90
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->heartbeat()V

    .line 91
    return-void

    .line 88
    :cond_1
    :goto_0
    return-void
.end method

.method private notice()Landroid/app/Notification;
    .locals 5

    .line 35
    nop

    .line 36
    const-class v0, Landroid/app/NotificationManager;

    invoke-virtual {p0, v0}, Ldev/local/hotspot/PresenterService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/NotificationManager;

    new-instance v1, Landroid/app/NotificationChannel;

    const-string v2, "Watch presenter"

    const/4 v3, 0x2

    const-string v4, "presenter"

    invoke-direct {v1, v4, v2, v3}, Landroid/app/NotificationChannel;-><init>(Ljava/lang/String;Ljava/lang/CharSequence;I)V

    invoke-virtual {v0, v1}, Landroid/app/NotificationManager;->createNotificationChannel(Landroid/app/NotificationChannel;)V

    .line 38
    new-instance v0, Landroid/content/Intent;

    const-class v1, Ldev/local/hotspot/PresenterService;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string v1, "stop"

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "presenter:"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 39
    invoke-static {v1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setData(Landroid/net/Uri;)Landroid/content/Intent;

    move-result-object v0

    const-string v1, "token"

    iget-object v2, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    .line 40
    new-instance v1, Landroid/app/Notification$Builder;

    invoke-direct {v1, p0, v4}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    .line 41
    const v2, 0x1080053

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setSmallIcon(I)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 42
    const-string v2, "CMF presenter"

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setContentTitle(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 43
    const-string v2, "Turn the crown to scroll or change slides. Hang up to stop."

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setContentText(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 44
    const/4 v2, 0x1

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setOngoing(Z)Landroid/app/Notification$Builder;

    move-result-object v1

    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setOnlyAlertOnce(Z)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 45
    invoke-virtual {v1, v2}, Landroid/app/Notification$Builder;->setForegroundServiceBehavior(I)Landroid/app/Notification$Builder;

    move-result-object v1

    new-instance v2, Landroid/app/Notification$Action$Builder;

    .line 47
    const/4 v3, 0x0

    const/high16 v4, 0x4000000

    invoke-static {p0, v3, v0, v4}, Landroid/app/PendingIntent;->getService(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object v0

    const/4 v3, 0x0

    const-string v4, "Stop"

    invoke-direct {v2, v3, v4, v0}, Landroid/app/Notification$Action$Builder;-><init>(Landroid/graphics/drawable/Icon;Ljava/lang/CharSequence;Landroid/app/PendingIntent;)V

    invoke-virtual {v2}, Landroid/app/Notification$Action$Builder;->build()Landroid/app/Notification$Action;

    move-result-object v0

    .line 46
    invoke-virtual {v1, v0}, Landroid/app/Notification$Builder;->addAction(Landroid/app/Notification$Action;)Landroid/app/Notification$Builder;

    move-result-object v0

    .line 48
    invoke-virtual {v0}, Landroid/app/Notification$Builder;->build()Landroid/app/Notification;

    move-result-object v0

    .line 40
    return-object v0
.end method

.method private ready()Z
    .locals 1

    .line 77
    iget-boolean v0, p0, Ldev/local/hotspot/PresenterService;->stopped:Z

    if-nez v0, :cond_0

    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    invoke-static {p0, v0}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    goto :goto_0

    :cond_0
    const/4 v0, 0x0

    :goto_0
    return v0
.end method

.method private run()V
    .locals 7

    .line 118
    :try_start_0
    new-instance v0, Ljava/io/File;

    invoke-virtual {p0}, Ldev/local/hotspot/PresenterService;->getFilesDir()Ljava/io/File;

    move-result-object v1

    iget-object v2, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    invoke-direct {v0, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 119
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v1

    const-wide/16 v3, 0x1964

    add-long/2addr v1, v3

    .line 120
    :goto_0
    iget-boolean v3, p0, Ldev/local/hotspot/PresenterService;->stopped:Z

    if-nez v3, :cond_0

    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v3

    if-nez v3, :cond_0

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v3

    cmp-long v3, v3, v1

    if-gez v3, :cond_0

    const-wide/16 v3, 0x3c

    invoke-static {v3, v4}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_0

    .line 121
    :cond_0
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_a

    iget-boolean v0, p0, Ldev/local/hotspot/PresenterService;->stopped:Z

    if-eqz v0, :cond_1

    goto/16 :goto_3

    .line 122
    :cond_1
    invoke-virtual {p0}, Ldev/local/hotspot/PresenterService;->getApplicationInfo()Landroid/content/pm/ApplicationInfo;

    move-result-object v0

    iget-object v0, v0, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    invoke-static {v0, v1}, Ldev/local/macros/ProfileReset;->command(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0xfa0

    invoke-static {v0, v1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    .line 123
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    const-wide/16 v2, 0x1388

    add-long/2addr v0, v2

    .line 124
    :goto_1
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v2

    if-eqz v2, :cond_2

    iget-object v2, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    if-nez v2, :cond_2

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    cmp-long v2, v2, v0

    if-gez v2, :cond_2

    const-wide/16 v2, 0x50

    invoke-static {v2, v3}, Ljava/lang/Thread;->sleep(J)V

    goto :goto_1

    .line 125
    :cond_2
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->control:Landroid/os/Messenger;

    if-nez v0, :cond_3

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v0

    if-eqz v0, :cond_3

    .line 126
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda2;

    invoke-direct {v1, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda2;-><init>(Ldev/local/hotspot/PresenterService;)V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    .line 147
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/PresenterService;)V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 128
    return-void

    .line 130
    :cond_3
    :try_start_1
    const-class v0, Landroid/view/WindowManager;

    invoke-virtual {p0, v0}, Ldev/local/hotspot/PresenterService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/view/WindowManager;

    .line 131
    :cond_4
    :goto_2
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v1

    if-eqz v1, :cond_9

    .line 133
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->queue:Ljava/lang/Object;

    monitor-enter v1
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_0
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    .line 134
    :try_start_2
    iget v2, p0, Ldev/local/hotspot/PresenterService;->pending:I

    if-nez v2, :cond_5

    iget-object v2, p0, Ldev/local/hotspot/PresenterService;->queue:Ljava/lang/Object;

    const-wide/16 v3, 0x12c

    invoke-virtual {v2, v3, v4}, Ljava/lang/Object;->wait(J)V

    .line 135
    :cond_5
    iget v2, p0, Ldev/local/hotspot/PresenterService;->pending:I

    .line 136
    const/4 v3, 0x0

    iput v3, p0, Ldev/local/hotspot/PresenterService;->pending:I

    .line 137
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v3

    iget-wide v5, p0, Ldev/local/hotspot/PresenterService;->lastStep:J

    sub-long/2addr v3, v5

    const-wide/16 v5, 0x190

    cmp-long v3, v3, v5

    if-lez v3, :cond_6

    monitor-exit v1

    goto :goto_2

    .line 138
    :cond_6
    monitor-exit v1
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    .line 139
    if-eqz v2, :cond_4

    :try_start_3
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->visible()Z

    move-result v1

    if-eqz v1, :cond_4

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->ready()Z

    move-result v1

    if-nez v1, :cond_7

    goto :goto_2

    .line 140
    :cond_7
    invoke-interface {v0}, Landroid/view/WindowManager;->getMaximumWindowMetrics()Landroid/view/WindowMetrics;

    move-result-object v1

    invoke-virtual {v1}, Landroid/view/WindowMetrics;->getBounds()Landroid/graphics/Rect;

    move-result-object v1

    .line 141
    invoke-virtual {v1}, Landroid/graphics/Rect;->centerX()I

    move-result v3

    invoke-virtual {v1}, Landroid/graphics/Rect;->centerY()I

    move-result v1

    invoke-static {v2, v3, v1}, Ldev/local/hotspot/Crown;->command(III)Ljava/lang/String;

    move-result-object v1

    const/16 v2, 0x5dc

    invoke-static {v1, v2}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v1

    .line 142
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_8

    .line 143
    goto :goto_2

    .line 142
    :cond_8
    new-instance v0, Ljava/io/IOException;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "Scroll failed: "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_3} :catch_0
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    .line 138
    :catchall_0
    move-exception v0

    :try_start_4
    monitor-exit v1
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_0

    :try_start_5
    throw v0
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_5} :catch_0
    .catchall {:try_start_5 .. :try_end_5} :catchall_1

    .line 147
    :cond_9
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/PresenterService;)V

    goto :goto_4

    :cond_a
    :goto_3
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/PresenterService;)V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 121
    return-void

    .line 147
    :catchall_1
    move-exception v0

    goto :goto_5

    .line 144
    :catch_0
    move-exception v0

    .line 145
    :try_start_6
    const-string v1, "CmfPresenter"

    const-string v2, "Presenter stopped"

    invoke-static {v1, v2, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_1

    .line 147
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v1, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/PresenterService;)V

    :goto_4
    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 148
    nop

    .line 149
    return-void

    .line 147
    :goto_5
    iget-object v1, p0, Ldev/local/hotspot/PresenterService;->main:Landroid/os/Handler;

    new-instance v2, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;

    invoke-direct {v2, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/PresenterService;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 148
    throw v0
.end method

.method private visible()Z
    .locals 1

    .line 81
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->power:Landroid/os/PowerManager;

    invoke-virtual {v0}, Landroid/os/PowerManager;->isInteractive()Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->keyguard:Landroid/app/KeyguardManager;

    invoke-virtual {v0}, Landroid/app/KeyguardManager;->isKeyguardLocked()Z

    move-result v0

    if-nez v0, :cond_0

    const/4 v0, 0x1

    goto :goto_0

    :cond_0
    const/4 v0, 0x0

    :goto_0
    return v0
.end method


# virtual methods
.method synthetic lambda$onStartCommand$0$dev-local-hotspot-PresenterService()Z
    .locals 1

    .line 67
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    const/4 v0, 0x0

    return v0
.end method

.method synthetic lambda$run$0$dev-local-hotspot-PresenterService()V
    .locals 2

    .line 126
    const-string v0, "Presenter Bluetooth support is inactive"

    const/4 v1, 0x1

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 127
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 126
    return-void
.end method

.method public onBind(Landroid/content/Intent;)Landroid/os/IBinder;
    .locals 0

    .line 32
    const/4 p1, 0x0

    return-object p1
.end method

.method public onDestroy()V
    .locals 1

    .line 167
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    if-eqz v0, :cond_0

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    .line 168
    :cond_0
    invoke-super {p0}, Landroid/app/Service;->onDestroy()V

    .line 169
    return-void
.end method

.method public onStartCommand(Landroid/content/Intent;II)I
    .locals 2

    .line 52
    if-nez p1, :cond_0

    const/4 p2, 0x0

    goto :goto_0

    :cond_0
    const-string p2, "token"

    invoke-virtual {p1, p2}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    .line 53
    :goto_0
    iget-object v0, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    const/4 v1, 0x2

    if-eqz v0, :cond_2

    .line 54
    iget-object p3, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    invoke-virtual {p3, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_1

    const-string p2, "stop"

    invoke-virtual {p1}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_1

    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    .line 55
    :cond_1
    return v1

    .line 57
    :cond_2
    if-eqz p2, :cond_4

    const-string v0, "slides-[a-f0-9-]{36}"

    invoke-virtual {p2, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_4

    invoke-virtual {p1}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p1

    if-eqz p1, :cond_3

    goto :goto_2

    .line 61
    :cond_3
    iput-object p2, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    .line 62
    const-class p1, Landroid/os/PowerManager;

    invoke-virtual {p0, p1}, Ldev/local/hotspot/PresenterService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/os/PowerManager;

    iput-object p1, p0, Ldev/local/hotspot/PresenterService;->power:Landroid/os/PowerManager;

    .line 63
    const-class p1, Landroid/app/KeyguardManager;

    invoke-virtual {p0, p1}, Ldev/local/hotspot/PresenterService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/app/KeyguardManager;

    iput-object p1, p0, Ldev/local/hotspot/PresenterService;->keyguard:Landroid/app/KeyguardManager;

    .line 65
    :try_start_0
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->notice()Landroid/app/Notification;

    move-result-object p1

    const/4 p2, 0x4

    const/16 p3, 0x6d

    invoke-virtual {p0, p3, p1, p2}, Ldev/local/hotspot/PresenterService;->startForeground(ILandroid/app/Notification;I)V

    .line 66
    sput-object p0, Ldev/local/hotspot/PresenterService;->current:Ldev/local/hotspot/PresenterService;

    .line 67
    iget-object p1, p0, Ldev/local/hotspot/PresenterService;->token:Ljava/lang/String;

    const-string p2, "8"

    new-instance p3, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda4;

    invoke-direct {p3, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda4;-><init>(Ldev/local/hotspot/PresenterService;)V

    invoke-static {p0, p1, p2, p3}, Ldev/local/watchrecorder/LocalLink;->begin(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/BooleanSupplier;)V

    .line 68
    new-instance p1, Ljava/lang/Thread;

    new-instance p2, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda5;

    invoke-direct {p2, p0}, Ldev/local/hotspot/PresenterService$$ExternalSyntheticLambda5;-><init>(Ldev/local/hotspot/PresenterService;)V

    const-string p3, "watch-presenter"

    invoke-direct {p1, p2, p3}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Thread;->start()V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 72
    goto :goto_1

    .line 69
    :catch_0
    move-exception p1

    .line 70
    const-string p2, "CmfPresenter"

    const-string p3, "Presenter setup failed"

    invoke-static {p2, p3, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 71
    invoke-direct {p0}, Ldev/local/hotspot/PresenterService;->finish()V

    .line 73
    :goto_1
    return v1

    .line 58
    :cond_4
    :goto_2
    invoke-virtual {p0, p3}, Ldev/local/hotspot/PresenterService;->stopSelf(I)V

    .line 59
    return v1
.end method
