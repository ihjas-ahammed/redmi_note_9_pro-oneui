.class Ldev/local/watchrecorder/LocalLink$2;
.super Ljava/lang/Object;
.source "LocalLink.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Ldev/local/watchrecorder/LocalLink;->onCreateIncomingConnection(Landroid/telecom/PhoneAccountHandle;Landroid/telecom/ConnectionRequest;)Landroid/telecom/Connection;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field connected:Z

.field lastReady:J

.field nextRequest:J

.field final start:J

.field final synthetic this$0:Ldev/local/watchrecorder/LocalLink;

.field final synthetic val$flag:Ljava/io/File;

.field final synthetic val$link:Ldev/local/watchrecorder/LocalLink$Session;

.field final synthetic val$old:Ldev/local/watchrecorder/LocalLink$Session;

.field final synthetic val$token:Ljava/lang/String;


# direct methods
.method constructor <init>(Ldev/local/watchrecorder/LocalLink;Ldev/local/watchrecorder/LocalLink$Session;Ldev/local/watchrecorder/LocalLink$Session;Ljava/io/File;Ljava/lang/String;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010,
            0x1010,
            0x1010,
            0x1010
        }
        names = {
            null,
            null,
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 167
    iput-object p2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$old:Ldev/local/watchrecorder/LocalLink$Session;

    iput-object p3, p0, Ldev/local/watchrecorder/LocalLink$2;->val$link:Ldev/local/watchrecorder/LocalLink$Session;

    iput-object p4, p0, Ldev/local/watchrecorder/LocalLink$2;->val$flag:Ljava/io/File;

    iput-object p5, p0, Ldev/local/watchrecorder/LocalLink$2;->val$token:Ljava/lang/String;

    iput-object p1, p0, Ldev/local/watchrecorder/LocalLink$2;->this$0:Ldev/local/watchrecorder/LocalLink;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 168
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide p1

    iput-wide p1, p0, Ldev/local/watchrecorder/LocalLink$2;->start:J

    .line 169
    iget-wide p1, p0, Ldev/local/watchrecorder/LocalLink$2;->start:J

    iput-wide p1, p0, Ldev/local/watchrecorder/LocalLink$2;->lastReady:J

    iget-wide p1, p0, Ldev/local/watchrecorder/LocalLink$2;->start:J

    const-wide/16 p3, 0x44c

    add-long/2addr p1, p3

    iput-wide p1, p0, Ldev/local/watchrecorder/LocalLink$2;->nextRequest:J

    .line 170
    iget-object p1, p0, Ldev/local/watchrecorder/LocalLink$2;->val$old:Ldev/local/watchrecorder/LocalLink$Session;

    if-eqz p1, :cond_0

    const/4 p1, 0x1

    goto :goto_0

    :cond_0
    const/4 p1, 0x0

    :goto_0
    iput-boolean p1, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z

    .line 167
    return-void
.end method


# virtual methods
.method public run()V
    .locals 8

    .line 172
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$sfgetcurrent()Ldev/local/watchrecorder/LocalLink$Session;

    move-result-object v0

    iget-object v1, p0, Ldev/local/watchrecorder/LocalLink$2;->val$link:Ldev/local/watchrecorder/LocalLink$Session;

    if-eq v0, v1, :cond_0

    return-void

    .line 173
    :cond_0
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    .line 174
    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->this$0:Ldev/local/watchrecorder/LocalLink;

    invoke-static {v2}, Ldev/local/watchrecorder/LocalLink;->ready(Landroid/content/Context;)Z

    move-result v2

    const/4 v3, 0x0

    if-eqz v2, :cond_1

    .line 175
    iput-wide v0, p0, Ldev/local/watchrecorder/LocalLink$2;->lastReady:J

    .line 176
    iget-boolean v2, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z

    if-nez v2, :cond_1

    .line 177
    :try_start_0
    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$flag:Ljava/io/File;

    invoke-virtual {v2}, Ljava/io/File;->createNewFile()Z

    move-result v2

    iput-boolean v2, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    .line 178
    goto :goto_0

    :catch_0
    move-exception v0

    iget-object v0, p0, Ldev/local/watchrecorder/LocalLink$2;->val$link:Ldev/local/watchrecorder/LocalLink$Session;

    invoke-virtual {v0, v3}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    return-void

    .line 181
    :cond_1
    :goto_0
    iget-boolean v2, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z

    if-nez v2, :cond_2

    iget-wide v4, p0, Ldev/local/watchrecorder/LocalLink$2;->nextRequest:J

    cmp-long v2, v0, v4

    if-ltz v2, :cond_2

    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$link:Ldev/local/watchrecorder/LocalLink$Session;

    invoke-virtual {v2}, Ldev/local/watchrecorder/LocalLink$Session;->getState()I

    move-result v2

    const/4 v4, 0x4

    if-ne v2, v4, :cond_2

    .line 182
    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$link:Ldev/local/watchrecorder/LocalLink$Session;

    invoke-static {v2}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$smselectWatch(Ldev/local/watchrecorder/LocalLink$Session;)V

    .line 183
    const-wide/16 v4, 0x384

    add-long/2addr v4, v0

    iput-wide v4, p0, Ldev/local/watchrecorder/LocalLink$2;->nextRequest:J

    .line 185
    :cond_2
    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$token:Ljava/lang/String;

    const-string v4, "macro-"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_3

    iget-boolean v2, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z

    if-eqz v2, :cond_3

    .line 186
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$flag:Ljava/io/File;

    invoke-virtual {v2}, Ljava/io/File;->lastModified()J

    move-result-wide v6

    sub-long/2addr v4, v6

    const-wide/16 v6, 0x3a98

    cmp-long v2, v4, v6

    if-lez v2, :cond_3

    const/4 v2, 0x1

    goto :goto_1

    :cond_3
    move v2, v3

    .line 187
    :goto_1
    if-nez v2, :cond_7

    iget-wide v4, p0, Ldev/local/watchrecorder/LocalLink$2;->lastReady:J

    sub-long v4, v0, v4

    iget-boolean v2, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z

    if-eqz v2, :cond_4

    const/16 v2, 0x4b0

    goto :goto_2

    :cond_4
    const/16 v2, 0x1770

    :goto_2
    int-to-long v6, v2

    cmp-long v2, v4, v6

    if-gtz v2, :cond_7

    iget-boolean v2, p0, Ldev/local/watchrecorder/LocalLink$2;->connected:Z

    if-eqz v2, :cond_5

    iget-object v2, p0, Ldev/local/watchrecorder/LocalLink$2;->val$flag:Ljava/io/File;

    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v2

    if-eqz v2, :cond_7

    :cond_5
    iget-wide v4, p0, Ldev/local/watchrecorder/LocalLink$2;->start:J

    sub-long/2addr v0, v4

    const-wide/32 v4, 0x5265c00

    cmp-long v0, v0, v4

    if-ltz v0, :cond_6

    goto :goto_3

    .line 189
    :cond_6
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$sfgetmain()Landroid/os/Handler;

    move-result-object v0

    const-wide/16 v1, 0x96

    invoke-virtual {v0, p0, v1, v2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    goto :goto_4

    .line 188
    :cond_7
    :goto_3
    iget-object v0, p0, Ldev/local/watchrecorder/LocalLink$2;->val$link:Ldev/local/watchrecorder/LocalLink$Session;

    invoke-virtual {v0, v3}, Ldev/local/watchrecorder/LocalLink$Session;->finish(Z)V

    .line 190
    :goto_4
    return-void
.end method
