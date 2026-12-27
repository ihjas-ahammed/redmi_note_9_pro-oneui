.class Ldev/local/watchrecorder/LocalLink$1;
.super Ldev/local/watchrecorder/LocalLink$Session;
.source "LocalLink.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Ldev/local/watchrecorder/LocalLink;->onCreateIncomingConnection(Landroid/telecom/PhoneAccountHandle;Landroid/telecom/ConnectionRequest;)Landroid/telecom/Connection;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Ldev/local/watchrecorder/LocalLink;

.field final synthetic val$flag:Ljava/io/File;

.field final synthetic val$token:Ljava/lang/String;


# direct methods
.method constructor <init>(Ldev/local/watchrecorder/LocalLink;Ljava/lang/String;Ljava/io/File;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010,
            0x1010
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    .line 130
    iput-object p2, p0, Ldev/local/watchrecorder/LocalLink$1;->val$token:Ljava/lang/String;

    iput-object p3, p0, Ldev/local/watchrecorder/LocalLink$1;->val$flag:Ljava/io/File;

    iput-object p1, p0, Ldev/local/watchrecorder/LocalLink$1;->this$0:Ldev/local/watchrecorder/LocalLink;

    const/4 p1, 0x0

    invoke-direct {p0, p1}, Ldev/local/watchrecorder/LocalLink$Session;-><init>(Ldev/local/watchrecorder/LocalLink-IA;)V

    return-void
.end method


# virtual methods
.method finish(Z)V
    .locals 3

    .line 132
    invoke-static {}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$sfgetcurrent()Ldev/local/watchrecorder/LocalLink$Session;

    move-result-object v0

    if-eq v0, p0, :cond_0

    return-void

    .line 133
    :cond_0
    const/4 v0, 0x0

    invoke-static {v0}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$sfputcurrent(Ldev/local/watchrecorder/LocalLink$Session;)V

    .line 136
    if-eqz p1, :cond_1

    iget-object p1, p0, Ldev/local/watchrecorder/LocalLink$1;->val$token:Ljava/lang/String;

    invoke-static {p1}, Ldev/local/watchrecorder/LocalLink;->-$$Nest$smmiles(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_1

    iget-object p1, p0, Ldev/local/watchrecorder/LocalLink$1;->val$flag:Ljava/io/File;

    new-instance v0, Ljava/io/File;

    iget-object v1, p0, Ldev/local/watchrecorder/LocalLink$1;->val$flag:Ljava/io/File;

    invoke-static {v1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, ".hangup"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 137
    invoke-virtual {p1, v0}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result p1

    if-nez p1, :cond_2

    :cond_1
    iget-object p1, p0, Ldev/local/watchrecorder/LocalLink$1;->val$flag:Ljava/io/File;

    invoke-virtual {p1}, Ljava/io/File;->delete()Z

    .line 138
    :cond_2
    new-instance p1, Landroid/telecom/DisconnectCause;

    const/4 v0, 0x2

    invoke-direct {p1, v0}, Landroid/telecom/DisconnectCause;-><init>(I)V

    invoke-virtual {p0, p1}, Ldev/local/watchrecorder/LocalLink$1;->setDisconnected(Landroid/telecom/DisconnectCause;)V

    .line 139
    invoke-virtual {p0}, Ldev/local/watchrecorder/LocalLink$1;->destroy()V

    .line 140
    return-void
.end method
