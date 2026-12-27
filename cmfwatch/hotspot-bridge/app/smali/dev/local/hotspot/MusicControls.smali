.class final Ldev/local/hotspot/MusicControls;
.super Ljava/lang/Object;
.source "MusicControls.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Ldev/local/hotspot/MusicControls$Volume;,
        Ldev/local/hotspot/MusicControls$Mic;
    }
.end annotation


# static fields
.field static final DOUBLE_MS:I = 0x258

.field static final END_MS:I = 0x44c

.field static final NEXT:I = 0x4e

.field static final PREVIOUS:I = 0x42

.field static final STOP:I = 0x58

.field static final TOGGLE:I = 0x50


# direct methods
.method constructor <init>()V
    .locals 0

    .line 4
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static singleEnd(Ljava/lang/String;J)Z
    .locals 7

    .line 13
    nop

    .line 14
    const-string v0, "\n"

    invoke-virtual {p0, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    array-length v0, p0

    const/4 v1, 0x0

    move v2, v1

    move v3, v2

    :goto_0
    if-ge v2, v0, :cond_1

    aget-object v4, p0, v2

    .line 15
    invoke-virtual {v4}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    const-wide/16 v5, 0x44c

    add-long/2addr v5, p1

    invoke-static {v4, v5, v6}, Ldev/local/hotspot/DialSource;->hangupWithinTwoSeconds(Ljava/lang/String;J)Z

    move-result v4

    if-eqz v4, :cond_0

    add-int/lit8 v3, v3, 0x1

    .line 14
    :cond_0
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    .line 17
    :cond_1
    const/4 p0, 0x1

    if-ne v3, p0, :cond_2

    move v1, p0

    :cond_2
    return v1
.end method
