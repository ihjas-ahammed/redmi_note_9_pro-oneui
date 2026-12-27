.class final Ldev/local/hotspot/MusicControls$Volume;
.super Ljava/lang/Object;
.source "MusicControls.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Ldev/local/hotspot/MusicControls;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Volume"
.end annotation


# instance fields
.field private media:I

.field private voice:I


# direct methods
.method constructor <init>()V
    .locals 1

    .line 80
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 81
    const/4 v0, -0x1

    iput v0, p0, Ldev/local/hotspot/MusicControls$Volume;->voice:I

    iput v0, p0, Ldev/local/hotspot/MusicControls$Volume;->media:I

    return-void
.end method


# virtual methods
.method target(IIIZ)I
    .locals 1

    .line 86
    nop

    .line 87
    iget v0, p0, Ldev/local/hotspot/MusicControls$Volume;->voice:I

    if-ltz v0, :cond_0

    iget v0, p0, Ldev/local/hotspot/MusicControls$Volume;->media:I

    if-ne v0, p2, :cond_0

    if-nez p4, :cond_0

    if-lez p2, :cond_0

    .line 88
    add-int/2addr p2, p1

    iget p4, p0, Ldev/local/hotspot/MusicControls$Volume;->voice:I

    sub-int/2addr p2, p4

    invoke-static {p3, p2}, Ljava/lang/Math;->min(II)I

    move-result p2

    const/4 p3, 0x1

    invoke-static {p3, p2}, Ljava/lang/Math;->max(II)I

    move-result p2

    .line 89
    :cond_0
    iput p1, p0, Ldev/local/hotspot/MusicControls$Volume;->voice:I

    .line 90
    iput p2, p0, Ldev/local/hotspot/MusicControls$Volume;->media:I

    .line 91
    return p2
.end method
