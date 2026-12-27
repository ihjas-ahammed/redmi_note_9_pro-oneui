.class final Ldev/local/hotspot/CallRoutes$Route;
.super Landroid/telecom/Call$Callback;
.source "CallRoutes.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Ldev/local/hotspot/CallRoutes;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x12
    name = "Route"
.end annotation


# instance fields
.field activeAt:J

.field answered:Z

.field final call:Landroid/telecom/Call;

.field enabled:Z

.field final incoming:Z

.field final local:Z

.field manual:Landroid/telecom/CallEndpoint;

.field nextRequest:J

.field source:Ljava/lang/String;

.field started:J

.field final synthetic this$0:Ldev/local/hotspot/CallRoutes;


# direct methods
.method constructor <init>(Ldev/local/hotspot/CallRoutes;Landroid/telecom/Call;ZZ)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1010,
            0x0,
            0x0,
            0x0
        }
        names = {
            null,
            null,
            null,
            null
        }
    .end annotation

    .line 108
    iput-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-direct {p0}, Landroid/telecom/Call$Callback;-><init>()V

    .line 109
    iput-object p2, p0, Ldev/local/hotspot/CallRoutes$Route;->call:Landroid/telecom/Call;

    .line 110
    iput-boolean p3, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    .line 111
    iput-boolean p4, p0, Ldev/local/hotspot/CallRoutes$Route;->local:Z

    .line 112
    return-void
.end method


# virtual methods
.method checkDial(J)V
    .locals 2

    .line 117
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, p1, p2}, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/CallRoutes$Route;J)V

    const-string p1, "watch-dial"

    invoke-direct {v0, v1, p1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 129
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 130
    return-void
.end method

.method choose(Landroid/telecom/CallAudioState;J)V
    .locals 8

    .line 217
    nop

    .line 218
    invoke-virtual {p1}, Landroid/telecom/CallAudioState;->getActiveBluetoothDevice()Landroid/bluetooth/BluetoothDevice;

    move-result-object v0

    .line 219
    nop

    .line 220
    invoke-virtual {p1}, Landroid/telecom/CallAudioState;->getSupportedBluetoothDevices()Ljava/util/Collection;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object v1

    const/4 v2, 0x0

    const/4 v3, 0x0

    move v4, v3

    move-object v3, v2

    :goto_0
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_5

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/bluetooth/BluetoothDevice;

    .line 221
    iget-object v6, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    if-eqz v6, :cond_0

    invoke-virtual {v5}, Landroid/bluetooth/BluetoothDevice;->getAddress()Ljava/lang/String;

    move-result-object v6

    iget-object v7, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    invoke-virtual {v6, v7}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_0

    add-int/lit8 v4, v4, 0x1

    .line 222
    :cond_0
    invoke-virtual {v5}, Landroid/bluetooth/BluetoothDevice;->getName()Ljava/lang/String;

    move-result-object v6

    invoke-static {v6}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v6

    const-string v7, "CMF Watch Pro 2"

    invoke-virtual {v6, v7}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_2

    .line 223
    iget-object v6, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    if-eqz v6, :cond_1

    invoke-virtual {v5}, Landroid/bluetooth/BluetoothDevice;->getAddress()Ljava/lang/String;

    move-result-object v6

    iget-object v7, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    invoke-virtual {v6, v7}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_4

    :cond_1
    move-object v3, v5

    goto :goto_1

    .line 224
    :cond_2
    invoke-static {v5}, Ldev/local/hotspot/CallRoutes;->-$$Nest$smheadphones(Landroid/bluetooth/BluetoothDevice;)Z

    move-result v6

    if-eqz v6, :cond_4

    if-eqz v2, :cond_3

    invoke-virtual {v5, v0}, Landroid/bluetooth/BluetoothDevice;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_4

    .line 225
    :cond_3
    move-object v2, v5

    .line 227
    :cond_4
    :goto_1
    goto :goto_0

    .line 228
    :cond_5
    iget-object v1, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    if-eqz v1, :cond_6

    const/4 v1, 0x1

    if-eq v4, v1, :cond_6

    return-void

    .line 229
    :cond_6
    iget-boolean v1, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    if-eqz v1, :cond_7

    if-eqz v2, :cond_7

    goto :goto_2

    :cond_7
    move-object v2, v3

    .line 230
    :goto_2
    if-eqz v2, :cond_c

    iget-wide v4, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    cmp-long v1, p2, v4

    if-gez v1, :cond_8

    goto :goto_5

    .line 231
    :cond_8
    invoke-virtual {p1}, Landroid/telecom/CallAudioState;->getRoute()I

    move-result p1

    const/4 v1, 0x2

    if-ne p1, v1, :cond_9

    invoke-virtual {v2, v0}, Landroid/bluetooth/BluetoothDevice;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_9

    return-void

    .line 232
    :cond_9
    const-wide/16 v0, 0x352

    add-long/2addr p2, v0

    iput-wide p2, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    .line 233
    iget-boolean p1, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    if-eqz p1, :cond_a

    const-string p1, "Answered"

    goto :goto_3

    :cond_a
    const-string p1, "Watch dial"

    .line 234
    :goto_3
    if-ne v2, v3, :cond_b

    const-string p2, "watch"

    goto :goto_4

    :cond_b
    const-string p2, "headphones"

    :goto_4
    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p3, " requesting "

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 233
    const-string p2, "CmfCalls"

    invoke-static {p2, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 235
    iget-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-virtual {p1, v2}, Ldev/local/hotspot/CallRoutes;->requestBluetoothAudio(Landroid/bluetooth/BluetoothDevice;)V

    .line 236
    return-void

    .line 230
    :cond_c
    :goto_5
    return-void
.end method

.method synthetic lambda$checkDial$0$dev-local-hotspot-CallRoutes$Route(J)V
    .locals 2

    .line 119
    :try_start_0
    const-string v0, "dumpsys bluetooth_manager | grep -E \'^[0-9-]+ [0-9:.]+--HFSM-processDialCall : \' | tail -1"

    const/16 v1, 0xdac

    invoke-static {v0, v1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v0

    .line 121
    invoke-static {v0, p1, p2}, Ldev/local/hotspot/DialSource;->match(Ljava/lang/String;J)Ljava/lang/String;

    move-result-object p1

    .line 122
    if-nez p1, :cond_0

    return-void

    .line 123
    :cond_0
    iget-object p2, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {p2}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetmain(Ldev/local/hotspot/CallRoutes;)Landroid/os/Handler;

    move-result-object p2

    new-instance v0, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;

    invoke-direct {v0, p0, p1}, Ldev/local/hotspot/CallRoutes$Route$$ExternalSyntheticLambda1;-><init>(Ldev/local/hotspot/CallRoutes$Route;Ljava/lang/String;)V

    invoke-virtual {p2, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 128
    goto :goto_0

    :catch_0
    move-exception p1

    const-string p1, "CmfCalls"

    const-string p2, "Dial source unavailable"

    invoke-static {p1, p2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 129
    :goto_0
    return-void
.end method

.method synthetic lambda$checkDial$1$dev-local-hotspot-CallRoutes$Route(Ljava/lang/String;)V
    .locals 2

    .line 124
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetroutes(Ldev/local/hotspot/CallRoutes;)Ljava/util/IdentityHashMap;

    move-result-object v0

    iget-object v1, p0, Ldev/local/hotspot/CallRoutes$Route;->call:Landroid/telecom/Call;

    invoke-virtual {v0, v1}, Ljava/util/IdentityHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    if-ne v0, p0, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    if-eqz v0, :cond_0

    goto :goto_0

    .line 125
    :cond_0
    iput-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    .line 126
    invoke-virtual {p0}, Ldev/local/hotspot/CallRoutes$Route;->start()V

    .line 127
    return-void

    .line 124
    :cond_1
    :goto_0
    return-void
.end method

.method public onStateChanged(Landroid/telecom/Call;I)V
    .locals 0

    .line 146
    const/4 p1, 0x4

    if-ne p2, p1, :cond_1

    iget-boolean p1, p0, Ldev/local/hotspot/CallRoutes$Route;->answered:Z

    if-nez p1, :cond_1

    .line 147
    const/4 p1, 0x1

    iput-boolean p1, p0, Ldev/local/hotspot/CallRoutes$Route;->answered:Z

    .line 148
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide p1

    iput-wide p1, p0, Ldev/local/hotspot/CallRoutes$Route;->activeAt:J

    .line 149
    iget-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    if-nez p1, :cond_0

    iget-boolean p1, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    if-nez p1, :cond_0

    iget-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    if-eqz p1, :cond_2

    :cond_0
    invoke-virtual {p0}, Ldev/local/hotspot/CallRoutes$Route;->start()V

    goto :goto_0

    .line 150
    :cond_1
    const-wide/16 p1, 0x0

    invoke-virtual {p0, p1, p2}, Ldev/local/hotspot/CallRoutes$Route;->schedule(J)V

    .line 151
    :cond_2
    :goto_0
    return-void
.end method

.method retrySelection(J)V
    .locals 6

    .line 192
    iget-boolean v0, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    if-nez v0, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    invoke-virtual {v0}, Landroid/telecom/CallEndpoint;->getEndpointType()I

    move-result v0

    const/4 v1, 0x2

    if-ne v0, v1, :cond_1

    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    .line 193
    invoke-virtual {v0}, Landroid/telecom/CallEndpoint;->getEndpointName()Ljava/lang/CharSequence;

    move-result-object v0

    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    const-string v1, "CMF Watch Pro 2"

    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1

    .line 194
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->call:Landroid/telecom/Call;

    invoke-virtual {v0}, Landroid/telecom/Call;->getDetails()Landroid/telecom/Call$Details;

    move-result-object v0

    invoke-virtual {v0}, Landroid/telecom/Call$Details;->getState()I

    move-result v0

    const/4 v1, 0x4

    if-eq v0, v1, :cond_0

    return-void

    .line 195
    :cond_0
    iget-wide v0, p0, Ldev/local/hotspot/CallRoutes$Route;->activeAt:J

    const-wide/16 v2, 0x0

    cmp-long v0, v0, v2

    if-eqz v0, :cond_1

    iget-wide v0, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    iget-wide v2, p0, Ldev/local/hotspot/CallRoutes$Route;->activeAt:J

    const-wide/16 v4, 0x834

    add-long/2addr v2, v4

    invoke-static {v0, v1, v2, v3}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v0

    iput-wide v0, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    .line 197
    :cond_1
    iget-wide v0, p0, Ldev/local/hotspot/CallRoutes$Route;->started:J

    sub-long v0, p1, v0

    const-wide/16 v2, 0x1068

    cmp-long v0, v0, v2

    if-ltz v0, :cond_2

    const/4 p1, 0x0

    iput-boolean p1, p0, Ldev/local/hotspot/CallRoutes$Route;->enabled:Z

    return-void

    .line 198
    :cond_2
    const-wide/16 v0, 0xfa

    invoke-virtual {p0, v0, v1}, Ldev/local/hotspot/CallRoutes$Route;->schedule(J)V

    .line 199
    iget-wide v0, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    cmp-long v0, p1, v0

    if-gez v0, :cond_3

    return-void

    .line 200
    :cond_3
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-virtual {v0}, Ldev/local/hotspot/CallRoutes;->getCurrentCallEndpoint()Landroid/telecom/CallEndpoint;

    move-result-object v0

    .line 201
    if-eqz v0, :cond_4

    invoke-virtual {v0}, Landroid/telecom/CallEndpoint;->getIdentifier()Landroid/os/ParcelUuid;

    move-result-object v0

    iget-object v1, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    invoke-virtual {v1}, Landroid/telecom/CallEndpoint;->getIdentifier()Landroid/os/ParcelUuid;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/os/ParcelUuid;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_4

    return-void

    .line 202
    :cond_4
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetavailable(Ldev/local/hotspot/CallRoutes;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_6

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/telecom/CallEndpoint;

    .line 203
    invoke-virtual {v1}, Landroid/telecom/CallEndpoint;->getIdentifier()Landroid/os/ParcelUuid;

    move-result-object v2

    iget-object v3, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    invoke-virtual {v3}, Landroid/telecom/CallEndpoint;->getIdentifier()Landroid/os/ParcelUuid;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/os/ParcelUuid;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_5

    goto :goto_0

    .line 204
    :cond_5
    const-wide/16 v2, 0x4b0

    add-long/2addr p1, v2

    iput-wide p1, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    .line 205
    iget-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    invoke-virtual {p1}, Landroid/telecom/CallEndpoint;->getEndpointType()I

    move-result p1

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v0, "Retrying manual output type="

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const-string p2, "CmfCalls"

    invoke-static {p2, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 206
    iget-object p1, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    iget-object p2, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-virtual {p2}, Ldev/local/hotspot/CallRoutes;->getMainExecutor()Ljava/util/concurrent/Executor;

    move-result-object p2

    new-instance v0, Ldev/local/hotspot/CallRoutes$Route$1;

    invoke-direct {v0, p0}, Ldev/local/hotspot/CallRoutes$Route$1;-><init>(Ldev/local/hotspot/CallRoutes$Route;)V

    invoke-virtual {p1, v1, p2, v0}, Ldev/local/hotspot/CallRoutes;->requestCallEndpointChange(Landroid/telecom/CallEndpoint;Ljava/util/concurrent/Executor;Landroid/os/OutcomeReceiver;)V

    .line 212
    nop

    .line 214
    :cond_6
    return-void
.end method

.method public run()V
    .locals 10

    .line 154
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetroutes(Ldev/local/hotspot/CallRoutes;)Ljava/util/IdentityHashMap;

    move-result-object v0

    iget-object v1, p0, Ldev/local/hotspot/CallRoutes$Route;->call:Landroid/telecom/Call;

    invoke-virtual {v0, v1}, Ljava/util/IdentityHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    if-ne v0, p0, :cond_b

    iget-boolean v0, p0, Ldev/local/hotspot/CallRoutes$Route;->enabled:Z

    if-nez v0, :cond_0

    goto/16 :goto_3

    .line 155
    :cond_0
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    .line 156
    iget-object v2, p0, Ldev/local/hotspot/CallRoutes$Route;->call:Landroid/telecom/Call;

    invoke-virtual {v2}, Landroid/telecom/Call;->getDetails()Landroid/telecom/Call$Details;

    move-result-object v2

    .line 157
    invoke-virtual {v2}, Landroid/telecom/Call$Details;->getState()I

    move-result v3

    .line 158
    invoke-static {v2}, Ldev/local/hotspot/CallRoutes;->-$$Nest$smexcluded(Landroid/telecom/Call$Details;)Z

    move-result v2

    const/4 v4, 0x0

    if-nez v2, :cond_a

    const/4 v2, 0x7

    if-eq v3, v2, :cond_a

    const/16 v5, 0xa

    if-eq v3, v5, :cond_a

    const/4 v6, 0x3

    if-eq v3, v6, :cond_a

    iget-boolean v7, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    if-eqz v7, :cond_1

    const/4 v7, 0x4

    if-eq v3, v7, :cond_1

    goto/16 :goto_2

    .line 164
    :cond_1
    iget-object v3, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-virtual {v3}, Ldev/local/hotspot/CallRoutes;->getCalls()Ljava/util/List;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_0
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_5

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Landroid/telecom/Call;

    .line 165
    iget-object v8, p0, Ldev/local/hotspot/CallRoutes$Route;->call:Landroid/telecom/Call;

    if-ne v7, v8, :cond_2

    goto :goto_0

    .line 166
    :cond_2
    invoke-virtual {v7}, Landroid/telecom/Call;->getDetails()Landroid/telecom/Call$Details;

    move-result-object v8

    invoke-virtual {v8}, Landroid/telecom/Call$Details;->getState()I

    move-result v8

    .line 167
    iget-object v9, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {v9}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetroutes(Ldev/local/hotspot/CallRoutes;)Ljava/util/IdentityHashMap;

    move-result-object v9

    invoke-virtual {v9, v7}, Ljava/util/IdentityHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ldev/local/hotspot/CallRoutes$Route;

    .line 168
    iget-boolean v9, p0, Ldev/local/hotspot/CallRoutes$Route;->local:Z

    if-eqz v9, :cond_3

    const/16 v9, 0x9

    if-ne v8, v9, :cond_3

    if-eqz v7, :cond_3

    iget-object v7, v7, Ldev/local/hotspot/CallRoutes$Route;->source:Ljava/lang/String;

    if-eqz v7, :cond_3

    goto :goto_0

    .line 169
    :cond_3
    if-eq v8, v6, :cond_4

    if-eq v8, v2, :cond_4

    if-eq v8, v5, :cond_4

    return-void

    .line 170
    :cond_4
    goto :goto_0

    .line 172
    :cond_5
    iget-object v2, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    if-nez v2, :cond_6

    iget-boolean v2, p0, Ldev/local/hotspot/CallRoutes$Route;->incoming:Z

    if-eqz v2, :cond_6

    iget-wide v2, p0, Ldev/local/hotspot/CallRoutes$Route;->started:J

    sub-long v2, v0, v2

    const-wide/16 v5, 0x8fc

    cmp-long v2, v2, v5

    if-ltz v2, :cond_6

    .line 173
    iput-boolean v4, p0, Ldev/local/hotspot/CallRoutes$Route;->enabled:Z

    .line 174
    return-void

    .line 177
    :cond_6
    :try_start_0
    iget-object v2, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    if-eqz v2, :cond_7

    .line 178
    invoke-virtual {p0, v0, v1}, Ldev/local/hotspot/CallRoutes$Route;->retrySelection(J)V

    .line 179
    return-void

    .line 181
    :cond_7
    iget-object v2, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-virtual {v2}, Ldev/local/hotspot/CallRoutes;->getCallAudioState()Landroid/telecom/CallAudioState;

    move-result-object v2

    .line 182
    if-eqz v2, :cond_8

    invoke-virtual {p0, v2, v0, v1}, Ldev/local/hotspot/CallRoutes$Route;->choose(Landroid/telecom/CallAudioState;J)V
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    .line 183
    :cond_8
    goto :goto_1

    :catch_0
    move-exception v2

    invoke-virtual {v2}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/Class;->getSimpleName()Ljava/lang/String;

    move-result-object v2

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "Call route unavailable "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    const-string v3, "CmfCalls"

    invoke-static {v3, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 184
    :goto_1
    iget-wide v2, p0, Ldev/local/hotspot/CallRoutes$Route;->started:J

    sub-long/2addr v0, v2

    const-wide/16 v2, 0xbb8

    cmp-long v0, v0, v2

    if-gez v0, :cond_9

    const-wide/16 v0, 0xfa

    invoke-virtual {p0, v0, v1}, Ldev/local/hotspot/CallRoutes$Route;->schedule(J)V

    .line 185
    :cond_9
    return-void

    .line 160
    :cond_a
    :goto_2
    iput-boolean v4, p0, Ldev/local/hotspot/CallRoutes$Route;->enabled:Z

    .line 161
    return-void

    .line 154
    :cond_b
    :goto_3
    return-void
.end method

.method schedule(J)V
    .locals 1

    .line 140
    iget-boolean v0, p0, Ldev/local/hotspot/CallRoutes$Route;->enabled:Z

    if-nez v0, :cond_0

    return-void

    .line 141
    :cond_0
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetmain(Ldev/local/hotspot/CallRoutes;)Landroid/os/Handler;

    move-result-object v0

    invoke-virtual {v0, p0}, Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V

    .line 142
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->this$0:Ldev/local/hotspot/CallRoutes;

    invoke-static {v0}, Ldev/local/hotspot/CallRoutes;->-$$Nest$fgetmain(Ldev/local/hotspot/CallRoutes;)Landroid/os/Handler;

    move-result-object v0

    invoke-virtual {v0, p0, p1, p2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 143
    return-void
.end method

.method start()V
    .locals 7

    .line 133
    const/4 v0, 0x1

    iput-boolean v0, p0, Ldev/local/hotspot/CallRoutes$Route;->enabled:Z

    .line 134
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    iput-wide v0, p0, Ldev/local/hotspot/CallRoutes$Route;->started:J

    .line 135
    iget-object v0, p0, Ldev/local/hotspot/CallRoutes$Route;->manual:Landroid/telecom/CallEndpoint;

    const-wide/16 v1, 0x0

    if-nez v0, :cond_0

    move-wide v3, v1

    goto :goto_0

    :cond_0
    iget-wide v3, p0, Ldev/local/hotspot/CallRoutes$Route;->started:J

    const-wide/16 v5, 0x3b6

    add-long/2addr v3, v5

    :goto_0
    iput-wide v3, p0, Ldev/local/hotspot/CallRoutes$Route;->nextRequest:J

    .line 136
    invoke-virtual {p0, v1, v2}, Ldev/local/hotspot/CallRoutes$Route;->schedule(J)V

    .line 137
    return-void
.end method
