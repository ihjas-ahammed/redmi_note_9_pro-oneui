.class final Ldev/local/hotspot/MusicControls$Mic;
.super Ljava/lang/Object;
.source "MusicControls.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Ldev/local/hotspot/MusicControls;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Mic"
.end annotation


# instance fields
.field private armed:Z

.field gestureMs:I

.field private lastZero:Z

.field private middle:I

.field private muted:Z

.field private prior:I

.field private quiet:I

.field private run:I

.field private sinceFirst:I


# direct methods
.method constructor <init>()V
    .locals 1

    .line 23
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 25
    const/4 v0, -0x1

    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    return-void
.end method


# virtual methods
.method frame([B)I
    .locals 4

    .line 38
    nop

    .line 39
    array-length v0, p1

    const/4 v1, 0x0

    move v2, v1

    :goto_0
    if-ge v2, v0, :cond_1

    aget-byte v3, p1, v2

    if-eqz v3, :cond_0

    goto :goto_1

    :cond_0
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    :cond_1
    const/4 v1, 0x1

    .line 40
    :goto_1
    invoke-virtual {p0, v1}, Ldev/local/hotspot/MusicControls$Mic;->sample(Z)I

    move-result p1

    return p1
.end method

.method reset(I)V
    .locals 1

    .line 30
    const/4 v0, 0x0

    iput-boolean v0, p0, Ldev/local/hotspot/MusicControls$Mic;->armed:Z

    .line 31
    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    .line 32
    const/4 v0, -0x1

    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    .line 33
    iput p1, p0, Ldev/local/hotspot/MusicControls$Mic;->quiet:I

    .line 34
    return-void
.end method

.method sample(Z)I
    .locals 7

    .line 44
    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->quiet:I

    const/16 v1, 0x14

    const/4 v2, 0x0

    if-lez v0, :cond_0

    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->quiet:I

    sub-int/2addr p1, v1

    iput p1, p0, Ldev/local/hotspot/MusicControls$Mic;->quiet:I

    return v2

    .line 45
    :cond_0
    iget-boolean v0, p0, Ldev/local/hotspot/MusicControls$Mic;->lastZero:Z

    if-eq v0, p1, :cond_1

    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->prior:I

    .line 46
    :cond_1
    iget-boolean v0, p0, Ldev/local/hotspot/MusicControls$Mic;->lastZero:Z

    if-ne v0, p1, :cond_2

    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    add-int/2addr v0, v1

    const/16 v3, 0x7d0

    invoke-static {v0, v3}, Ljava/lang/Math;->min(II)I

    move-result v0

    goto :goto_0

    :cond_2
    move v0, v1

    :goto_0
    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    .line 47
    iput-boolean p1, p0, Ldev/local/hotspot/MusicControls$Mic;->lastZero:Z

    .line 48
    iget-boolean v0, p0, Ldev/local/hotspot/MusicControls$Mic;->armed:Z

    const/4 v3, 0x1

    const/16 v4, 0x168

    if-nez v0, :cond_4

    .line 49
    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    if-lt v0, v4, :cond_3

    iput-boolean v3, p0, Ldev/local/hotspot/MusicControls$Mic;->armed:Z

    iput-boolean p1, p0, Ldev/local/hotspot/MusicControls$Mic;->muted:Z

    .line 50
    :cond_3
    return v2

    .line 52
    :cond_4
    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    const/4 v5, -0x1

    const/16 v6, 0x1f4

    if-gez v0, :cond_6

    .line 53
    iget-boolean v0, p0, Ldev/local/hotspot/MusicControls$Mic;->muted:Z

    if-eq p1, v0, :cond_5

    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    const/16 v0, 0x8c

    if-lt p1, v0, :cond_5

    .line 54
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    iput p1, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    .line 55
    iput v2, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    .line 56
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->prior:I

    if-ge p1, v6, :cond_5

    iput v5, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    .line 58
    :cond_5
    return v2

    .line 60
    :cond_6
    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    add-int/2addr v0, v1

    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    .line 61
    iget-boolean v0, p0, Ldev/local/hotspot/MusicControls$Mic;->muted:Z

    if-ne p1, v0, :cond_a

    .line 62
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    if-ne p1, v1, :cond_7

    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    if-nez p1, :cond_7

    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->prior:I

    iput p1, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    .line 63
    :cond_7
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    if-lt p1, v6, :cond_b

    .line 64
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    iput p1, p0, Ldev/local/hotspot/MusicControls$Mic;->gestureMs:I

    .line 65
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    const/16 v0, 0xc8

    if-lt p1, v0, :cond_8

    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    const/16 v0, 0x1b8

    if-gt p1, v0, :cond_8

    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    sub-int/2addr p1, v0

    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->middle:I

    if-ne p1, v0, :cond_8

    goto :goto_1

    :cond_8
    move v3, v2

    .line 66
    :goto_1
    const/16 p1, 0x320

    invoke-virtual {p0, p1}, Ldev/local/hotspot/MusicControls$Mic;->reset(I)V

    .line 67
    if-eqz v3, :cond_9

    const/16 v2, 0x4e

    :cond_9
    return v2

    .line 69
    :cond_a
    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    const/16 v1, 0x258

    if-le v0, v1, :cond_b

    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    if-lt v0, v4, :cond_b

    .line 70
    iget v0, p0, Ldev/local/hotspot/MusicControls$Mic;->run:I

    iput v0, p0, Ldev/local/hotspot/MusicControls$Mic;->gestureMs:I

    .line 71
    iput-boolean p1, p0, Ldev/local/hotspot/MusicControls$Mic;->muted:Z

    .line 72
    iput v5, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    .line 73
    const/16 p1, 0x50

    return p1

    .line 75
    :cond_b
    iget p1, p0, Ldev/local/hotspot/MusicControls$Mic;->sinceFirst:I

    const/16 v0, 0x44c

    if-le p1, v0, :cond_c

    const/16 p1, 0x12c

    invoke-virtual {p0, p1}, Ldev/local/hotspot/MusicControls$Mic;->reset(I)V

    .line 76
    :cond_c
    return v2
.end method
