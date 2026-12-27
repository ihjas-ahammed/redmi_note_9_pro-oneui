.class public final synthetic Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/watchrecorder/LocalLink$Session;


# direct methods
.method public synthetic constructor <init>(Ldev/local/watchrecorder/LocalLink$Session;)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda3;->f$0:Ldev/local/watchrecorder/LocalLink$Session;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 1

    .line 0
    iget-object v0, p0, Ldev/local/watchrecorder/LocalLink$$ExternalSyntheticLambda3;->f$0:Ldev/local/watchrecorder/LocalLink$Session;

    invoke-static {v0}, Ldev/local/watchrecorder/LocalLink;->lambda$onCreateIncomingConnection$1(Ldev/local/watchrecorder/LocalLink$Session;)V

    return-void
.end method
