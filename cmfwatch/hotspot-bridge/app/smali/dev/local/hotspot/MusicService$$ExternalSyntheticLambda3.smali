.class public final synthetic Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ldev/local/hotspot/MusicService;

.field public final synthetic f$1:J


# direct methods
.method public synthetic constructor <init>(Ldev/local/hotspot/MusicService;J)V
    .locals 0

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;->f$0:Ldev/local/hotspot/MusicService;

    iput-wide p2, p0, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;->f$1:J

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 3

    .line 0
    iget-object v0, p0, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;->f$0:Ldev/local/hotspot/MusicService;

    iget-wide v1, p0, Ldev/local/hotspot/MusicService$$ExternalSyntheticLambda3;->f$1:J

    invoke-virtual {v0, v1, v2}, Ldev/local/hotspot/MusicService;->lambda$hangup$0$dev-local-hotspot-MusicService(J)V

    return-void
.end method
