.class final Ldev/local/hotspot/DialSource;
.super Ljava/lang/Object;
.source "DialSource.java"


# static fields
.field private static final DIAL:Ljava/util/regex/Pattern;

.field private static final HANGUP:Ljava/util/regex/Pattern;

.field private static final TIME:Ljava/time/format/DateTimeFormatter;


# direct methods
.method static constructor <clinit>()V
    .locals 2

    .line 13
    const-string v0, "([0-9-]{5} [0-9:.]{12})--HFSM-processDialCall : (?:[X0-9A-F]{2}:){4}([0-9A-F]{2}:[0-9A-F]{2})"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/DialSource;->DIAL:Ljava/util/regex/Pattern;

    .line 15
    const-string v0, "([0-9-]{5} [0-9:.]{12})--HFSI-processHangupCall : (?:[X0-9A-F]{2}:){4}([0-9A-F]{2}:[0-9A-F]{2})"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/DialSource;->HANGUP:Ljava/util/regex/Pattern;

    .line 17
    const-string v0, "uuuu-MM-dd HH:mm:ss.SSS"

    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-static {v0, v1}, Ljava/time/format/DateTimeFormatter;->ofPattern(Ljava/lang/String;Ljava/util/Locale;)Ljava/time/format/DateTimeFormatter;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/DialSource;->TIME:Ljava/time/format/DateTimeFormatter;

    return-void
.end method

.method constructor <init>()V
    .locals 0

    .line 12
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static hangupWithinTwoSeconds(Ljava/lang/String;J)Z
    .locals 1

    .line 24
    sget-object v0, Ldev/local/hotspot/DialSource;->HANGUP:Ljava/util/regex/Pattern;

    invoke-static {v0, p0, p1, p2}, Ldev/local/hotspot/DialSource;->match(Ljava/util/regex/Pattern;Ljava/lang/String;J)Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method static match(Ljava/lang/String;J)Ljava/lang/String;
    .locals 1

    .line 20
    sget-object v0, Ldev/local/hotspot/DialSource;->DIAL:Ljava/util/regex/Pattern;

    invoke-static {v0, p0, p1, p2}, Ldev/local/hotspot/DialSource;->match(Ljava/util/regex/Pattern;Ljava/lang/String;J)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static match(Ljava/util/regex/Pattern;Ljava/lang/String;J)Ljava/lang/String;
    .locals 8

    .line 28
    invoke-virtual {p0, p1}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 29
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->matches()Z

    move-result p1

    const/4 v0, 0x0

    if-eqz p1, :cond_3

    const-wide/16 v1, 0x0

    cmp-long p1, p2, v1

    if-gtz p1, :cond_0

    goto :goto_1

    .line 30
    :cond_0
    invoke-static {p2, p3}, Ljava/time/Instant;->ofEpochMilli(J)Ljava/time/Instant;

    move-result-object p1

    invoke-static {}, Ljava/time/ZoneId;->systemDefault()Ljava/time/ZoneId;

    move-result-object v3

    invoke-virtual {p1, v3}, Ljava/time/Instant;->atZone(Ljava/time/ZoneId;)Ljava/time/ZonedDateTime;

    move-result-object p1

    .line 31
    const-wide/16 v3, 0x2

    invoke-virtual {p1, v3, v4}, Ljava/time/ZonedDateTime;->minusSeconds(J)Ljava/time/ZonedDateTime;

    move-result-object v3

    invoke-virtual {v3}, Ljava/time/ZonedDateTime;->getYear()I

    move-result v3

    :goto_0
    invoke-virtual {p1}, Ljava/time/ZonedDateTime;->getYear()I

    move-result v4

    if-gt v3, v4, :cond_2

    .line 33
    const/4 v4, 0x1

    :try_start_0
    invoke-virtual {p0, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v4

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v5, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v6, "-"

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    sget-object v5, Ldev/local/hotspot/DialSource;->TIME:Ljava/time/format/DateTimeFormatter;

    invoke-static {v4, v5}, Ljava/time/LocalDateTime;->parse(Ljava/lang/CharSequence;Ljava/time/format/DateTimeFormatter;)Ljava/time/LocalDateTime;

    move-result-object v4

    .line 34
    invoke-virtual {p1}, Ljava/time/ZonedDateTime;->getZone()Ljava/time/ZoneId;

    move-result-object v5

    invoke-virtual {v4, v5}, Ljava/time/LocalDateTime;->atZone(Ljava/time/ZoneId;)Ljava/time/ZonedDateTime;

    move-result-object v4

    invoke-virtual {v4}, Ljava/time/ZonedDateTime;->toInstant()Ljava/time/Instant;

    move-result-object v4

    invoke-virtual {v4}, Ljava/time/Instant;->toEpochMilli()J

    move-result-wide v4

    .line 35
    sub-long v4, p2, v4

    cmp-long v6, v4, v1

    if-ltz v6, :cond_1

    const-wide/16 v6, 0x7d0

    cmp-long v4, v4, v6

    if-gtz v4, :cond_1

    const/4 v4, 0x2

    invoke-virtual {p0, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catch Ljava/time/DateTimeException; {:try_start_0 .. :try_end_0} :catch_0

    return-object p0

    .line 36
    :catch_0
    move-exception v4

    :cond_1
    nop

    .line 31
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    .line 38
    :cond_2
    return-object v0

    .line 29
    :cond_3
    :goto_1
    return-object v0
.end method
