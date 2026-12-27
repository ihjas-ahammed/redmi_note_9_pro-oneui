.class public Ldev/local/hotspot/Redirect;
.super Landroid/telecom/CallRedirectionService;
.source "Redirect.java"


# static fields
.field static final KEYS:[Ljava/lang/String;

.field static final MACROS:Ljava/lang/String; = "/data/data/dev.local.macros/files/macros"

.field static final PHRASES:Ljava/lang/String; = "/data/data/dev.local.macros/files/phrases.txt"


# direct methods
.method static constructor <clinit>()V
    .locals 9

    .line 47
    const-string v7, "wxy"

    const-string v8, "z"

    const-string v0, "abcd"

    const-string v1, "efg"

    const-string v2, "hij"

    const-string v3, "klm"

    const-string v4, "nop"

    const-string v5, "qrs"

    const-string v6, "tuv"

    filled-new-array/range {v0 .. v8}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Ldev/local/hotspot/Redirect;->KEYS:[Ljava/lang/String;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    .line 11
    invoke-direct {p0}, Landroid/telecom/CallRedirectionService;-><init>()V

    return-void
.end method

.method static commandFor(Landroid/net/Uri;Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 20
    if-nez p0, :cond_0

    const-string p0, ""

    goto :goto_0

    :cond_0
    invoke-virtual {p0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object p0

    .line 21
    :goto_0
    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result v0

    packed-switch v0, :pswitch_data_0

    :cond_1
    goto :goto_1

    :pswitch_0
    const-string v0, "tel:6"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    const/4 p0, 0x2

    goto :goto_2

    :pswitch_1
    const-string v0, "tel:5"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    const/4 p0, 0x3

    goto :goto_2

    :pswitch_2
    const-string v0, "tel:4"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    const/4 p0, 0x1

    goto :goto_2

    :pswitch_3
    const-string v0, "tel:3"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    const/4 p0, 0x0

    goto :goto_2

    :goto_1
    const/4 p0, -0x1

    :goto_2
    packed-switch p0, :pswitch_data_1

    .line 26
    const/4 p0, 0x0

    return-object p0

    .line 25
    :pswitch_4
    const-string p0, "svc wifi enable"

    const-string p1, "svc wifi disable"

    const-string v0, "wifi_on"

    const-string v1, "Wi-Fi"

    invoke-static {v0, v1, p0, p1}, Ldev/local/hotspot/Redirect;->toggle(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 24
    :pswitch_5
    const-string p0, "settings put global watch_mic_mode 1"

    const-string p1, "settings put global watch_mic_mode 0"

    const-string v0, "watch_mic_mode"

    const-string v1, "Mic mode"

    invoke-static {v0, v1, p0, p1}, Ldev/local/hotspot/Redirect;->toggle(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 23
    :pswitch_6
    const-string p0, "svc data enable"

    const-string p1, "svc data disable"

    const-string v0, "mobile_data"

    const-string v1, "Mobile data"

    invoke-static {v0, v1, p0, p1}, Ldev/local/hotspot/Redirect;->toggle(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 22
    :pswitch_7
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v0, "CLASSPATH="

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, " app_process /system/bin dev.local.hotspot.Shell"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :pswitch_data_0
    .packed-switch 0x6922c94
        :pswitch_3
        :pswitch_2
        :pswitch_1
        :pswitch_0
    .end packed-switch

    :pswitch_data_1
    .packed-switch 0x0
        :pswitch_7
        :pswitch_6
        :pswitch_5
        :pswitch_4
    .end packed-switch
.end method

.method static decode(Ljava/lang/String;)Ljava/lang/String;
    .locals 9

    .line 49
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 50
    nop

    .line 51
    const/4 v1, 0x0

    move v2, v1

    move v3, v2

    move v4, v3

    move v5, v4

    :goto_0
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v6

    if-gt v2, v6, :cond_6

    .line 52
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v6

    const/16 v7, 0x30

    if-ge v2, v6, :cond_0

    invoke-virtual {p0, v2}, Ljava/lang/String;->charAt(I)C

    move-result v6

    goto :goto_1

    :cond_0
    move v6, v7

    .line 53
    :goto_1
    sub-int/2addr v6, v7

    .line 54
    const/4 v7, 0x1

    if-lt v6, v7, :cond_3

    const/16 v8, 0x9

    if-gt v6, v8, :cond_3

    .line 55
    if-ne v6, v3, :cond_1

    add-int/lit8 v7, v4, 0x1

    goto :goto_2

    .line 56
    :cond_1
    if-eqz v3, :cond_2

    sget-object v5, Ldev/local/hotspot/Redirect;->KEYS:[Ljava/lang/String;

    add-int/lit8 v3, v3, -0x1

    aget-object v5, v5, v3

    add-int/lit8 v4, v4, -0x1

    sget-object v8, Ldev/local/hotspot/Redirect;->KEYS:[Ljava/lang/String;

    aget-object v3, v8, v3

    invoke-virtual {v3}, Ljava/lang/String;->length()I

    move-result v3

    rem-int/2addr v4, v3

    invoke-virtual {v5, v4}, Ljava/lang/String;->charAt(I)C

    move-result v3

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    :cond_2
    move v3, v6

    .line 57
    :goto_2
    move v5, v1

    move v4, v7

    goto :goto_3

    .line 59
    :cond_3
    if-eqz v3, :cond_4

    sget-object v6, Ldev/local/hotspot/Redirect;->KEYS:[Ljava/lang/String;

    add-int/lit8 v3, v3, -0x1

    aget-object v6, v6, v3

    add-int/lit8 v4, v4, -0x1

    sget-object v8, Ldev/local/hotspot/Redirect;->KEYS:[Ljava/lang/String;

    aget-object v3, v8, v3

    invoke-virtual {v3}, Ljava/lang/String;->length()I

    move-result v3

    rem-int/2addr v4, v3

    invoke-virtual {v6, v4}, Ljava/lang/String;->charAt(I)C

    move-result v3

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    move v3, v1

    move v4, v3

    .line 60
    :cond_4
    add-int/2addr v5, v7

    .line 61
    const/4 v6, 0x2

    if-ne v5, v6, :cond_5

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->length()I

    move-result v6

    if-lez v6, :cond_5

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->length()I

    move-result v6

    sub-int/2addr v6, v7

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->charAt(I)C

    move-result v6

    const/16 v7, 0x20

    if-eq v6, v7, :cond_5

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v6

    if-ge v2, v6, :cond_5

    invoke-virtual {v0, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 51
    :cond_5
    :goto_3
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    .line 64
    :cond_6
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$onPlaceCall$1(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    .line 102
    const/4 v0, 0x1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method static synthetic lambda$onPlaceCall$11(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    .line 176
    const/4 v0, 0x0

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method static synthetic lambda$onPlaceCall$3(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    .line 119
    const/4 v0, 0x1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method static synthetic lambda$onPlaceCall$5(Landroid/content/Context;)V
    .locals 2

    .line 128
    const-string v0, "Quick replies: could not read that word"

    const/4 v1, 0x1

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method static synthetic lambda$onPlaceCall$7(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    .line 138
    const/4 v0, 0x1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method static synthetic lambda$onPlaceCall$9(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    .line 165
    const/4 v0, 0x0

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method static lookup(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 40
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "f=$(grep -l -x \'number="

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, "\' /data/data/dev.local.macros/files/macros/*.meta 2>/dev/null | head -n 1); [ -n \"$f\" ] && basename \"$f\" .meta"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static macroCode(Landroid/net/Uri;)Ljava/lang/String;
    .locals 3

    .line 31
    const/4 v0, 0x0

    if-eqz p0, :cond_3

    const-string v1, "tel"

    invoke-virtual {p0}, Landroid/net/Uri;->getScheme()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_0

    goto :goto_0

    .line 32
    :cond_0
    invoke-virtual {p0}, Landroid/net/Uri;->getSchemeSpecificPart()Ljava/lang/String;

    move-result-object p0

    .line 34
    if-eqz p0, :cond_2

    const-string v1, "[0-9]{1,8}"

    invoke-virtual {p0, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "00[0-9]{1,40}"

    invoke-virtual {p0, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_2

    :cond_1
    move-object v0, p0

    :cond_2
    return-object v0

    .line 31
    :cond_3
    :goto_0
    return-object v0
.end method

.method static matches(Landroid/net/Uri;)Z
    .locals 1

    .line 13
    if-eqz p0, :cond_0

    const-string v0, "tel:3"

    invoke-virtual {p0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method static runMacro(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 44
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "CLASSPATH=$(pm path dev.local.macros | cut -d: -f2) app_process /system/bin dev.local.macros.Root run \'"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, "\' 0 defer"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static switchReplies(Ljava/lang/String;)Ljava/lang/String;
    .locals 3

    .line 70
    if-eqz p0, :cond_0

    const-string v0, "\'"

    const-string v1, "\'\\\'\'"

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    .line 73
    :cond_0
    if-nez p0, :cond_1

    const-string v0, "echo -n > $D/qr_first; "

    goto :goto_0

    :cond_1
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "echo \'"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "\' > $D/qr_first; "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 74
    :goto_0
    if-nez p0, :cond_2

    const-string p0, ""

    goto :goto_1

    :cond_2
    const-string p0, " + your phrase"

    :goto_1
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "D=/data/data/dev.recmf.debug/files; [ -f $D/qr_set ] || { echo \'Quick replies: open reCMF once first\'; exit 0; }; N=$(grep -c . $D/quick_replies.txt); T=$(( (N+9)/10 )); [ $T -lt 1 ] && T=1; S=$(cat $D/qr_set); S=$(( (S+1) % T )); "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "echo $S > $D/qr_set; echo \"Quick replies: set $((S+1)) of $T"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, "\""

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 71
    return-object p0
.end method

.method private static toggle(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 16
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "if [ \"$(settings get global "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, ")\" = 1 ]; then "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p3, "; echo "

    invoke-virtual {p0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, " off; else "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, " on; fi"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method


# virtual methods
.method synthetic lambda$onPlaceCall$0$dev-local-hotspot-Redirect(Ldev/local/hotspot/WatchDial;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V
    .locals 3

    .line 96
    :try_start_0
    invoke-virtual {p1, p2}, Ldev/local/hotspot/WatchDial;->connect(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v0
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 97
    goto :goto_0

    :catch_0
    move-exception v0

    iget-object v1, p1, Ldev/local/hotspot/WatchDial;->label:Ljava/lang/String;

    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, " failed: "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 98
    :goto_0
    nop

    .line 99
    if-nez v0, :cond_0

    iget-object p1, p1, Ldev/local/hotspot/WatchDial;->label:Ljava/lang/String;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v1, " connected"

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    goto :goto_1

    :cond_0
    move-object p1, v0

    :goto_1
    const-string v1, "Hotspot123"

    invoke-static {v1, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 100
    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->cancelCall()V

    if-eqz p3, :cond_1

    invoke-virtual {p3}, Ldev/local/hotspot/Dark$Session;->release()V

    .line 101
    :cond_1
    if-nez v0, :cond_2

    return-void

    .line 102
    :cond_2
    new-instance p1, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object p3

    invoke-direct {p1, p3}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance p3, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda3;

    invoke-direct {p3, p2, v0}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda3;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    invoke-virtual {p1, p3}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 103
    return-void
.end method

.method synthetic lambda$onPlaceCall$10$dev-local-hotspot-Redirect(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Landroid/content/Context;)V
    .locals 2

    .line 171
    :try_start_0
    invoke-static {p1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 172
    goto :goto_0

    :catch_0
    move-exception p1

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Hotspot failed: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 173
    :goto_0
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "result: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "Hotspot123"

    invoke-static {v1, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 174
    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->cancelCall()V

    if-eqz p2, :cond_0

    invoke-virtual {p2}, Ldev/local/hotspot/Dark$Session;->release()V

    .line 175
    :cond_0
    nop

    .line 176
    new-instance p2, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v0

    invoke-direct {p2, v0}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda5;

    invoke-direct {v0, p3, p1}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda5;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    invoke-virtual {p2, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 177
    return-void
.end method

.method synthetic lambda$onPlaceCall$2$dev-local-hotspot-Redirect(Ljava/lang/String;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V
    .locals 3

    .line 112
    :try_start_0
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "[ -f /data/data/dev.local.macros/files/phrases.txt ] && grep -m1 \'^"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "=\' /data/data/dev.local.macros/files/phrases.txt 2>/dev/null | cut -d= -f2-"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0x1f40

    invoke-static {v0, v1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 113
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_0

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Quick replies: no saved phrase "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    goto :goto_0

    :cond_0
    invoke-static {v0}, Ldev/local/hotspot/Redirect;->switchReplies(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-static {p1, v1}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 114
    :goto_0
    goto :goto_1

    :catch_0
    move-exception p1

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Quick replies: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 115
    :goto_1
    const-string v0, "Hotspot123"

    invoke-static {v0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 116
    const-string v0, "Quick replies: set"

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1

    invoke-static {p2}, Ldev/local/hotspot/Chime;->ok(Landroid/content/Context;)V

    goto :goto_2

    :cond_1
    invoke-static {p2}, Ldev/local/hotspot/Chime;->fail(Landroid/content/Context;)V

    .line 117
    :goto_2
    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->cancelCall()V

    if-eqz p3, :cond_2

    invoke-virtual {p3}, Ldev/local/hotspot/Dark$Session;->release()V

    .line 118
    :cond_2
    nop

    .line 119
    new-instance p3, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v0

    invoke-direct {p3, v0}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda4;

    invoke-direct {v0, p2, p1}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda4;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    invoke-virtual {p3, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 120
    return-void
.end method

.method synthetic lambda$onPlaceCall$4$dev-local-hotspot-Redirect(Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V
    .locals 0

    .line 127
    invoke-static {p1}, Ldev/local/hotspot/Chime;->fail(Landroid/content/Context;)V

    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->cancelCall()V

    if-eqz p2, :cond_0

    invoke-virtual {p2}, Ldev/local/hotspot/Dark$Session;->release()V

    :cond_0
    return-void
.end method

.method synthetic lambda$onPlaceCall$6$dev-local-hotspot-Redirect(Ljava/lang/String;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V
    .locals 2

    .line 133
    :try_start_0
    invoke-static {p1}, Ldev/local/hotspot/Redirect;->switchReplies(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    const/16 v0, 0x1f40

    invoke-static {p1, v0}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    :catch_0
    move-exception p1

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Quick replies: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 134
    :goto_0
    const-string v0, "Hotspot123"

    invoke-static {v0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 135
    const-string v0, "Quick replies: set"

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-static {p2}, Ldev/local/hotspot/Chime;->ok(Landroid/content/Context;)V

    goto :goto_1

    :cond_0
    invoke-static {p2}, Ldev/local/hotspot/Chime;->fail(Landroid/content/Context;)V

    .line 136
    :goto_1
    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->cancelCall()V

    if-eqz p3, :cond_1

    invoke-virtual {p3}, Ldev/local/hotspot/Dark$Session;->release()V

    .line 137
    :cond_1
    nop

    .line 138
    new-instance p3, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v0

    invoke-direct {p3, v0}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda2;

    invoke-direct {v0, p2, p1}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda2;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    invoke-virtual {p3, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 139
    return-void
.end method

.method synthetic lambda$onPlaceCall$8$dev-local-hotspot-Redirect(Ljava/lang/String;Ldev/local/hotspot/Dark$Session;JLandroid/content/Context;)V
    .locals 5

    .line 144
    const-string v0, "Hotspot123"

    const-string v1, ""

    .line 145
    :try_start_0
    invoke-static {p1}, Ldev/local/hotspot/Redirect;->lookup(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    const/16 v3, 0x1f40

    invoke-static {v2, v3}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    const-string v3, "[^A-Za-z0-9_-]"

    invoke-virtual {v2, v3, v1}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    :catch_0
    move-exception v2

    invoke-static {v2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v2

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "lookup failed: "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v0, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 146
    :goto_0
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_1

    if-eqz p2, :cond_0

    invoke-virtual {p2}, Ldev/local/hotspot/Dark$Session;->abort()V

    :cond_0
    new-instance p1, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object p2

    invoke-direct {p1, p2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance p2, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda0;

    invoke-direct {p2, p0}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda0;-><init>(Ldev/local/hotspot/Redirect;)V

    invoke-virtual {p1, p2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void

    .line 147
    :cond_1
    invoke-static {p1, p3, p4}, Ldev/local/hotspot/ShortcutStatus;->accepted(Ljava/lang/String;J)V

    .line 148
    :try_start_1
    invoke-static {v1}, Ldev/local/hotspot/Redirect;->runMacro(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    const p3, 0x493e0

    invoke-static {p1, p3}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object p1
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_1

    .line 149
    goto :goto_1

    :catch_1
    move-exception p1

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3}, Ljava/lang/StringBuilder;-><init>()V

    const-string p4, "Macro failed: "

    invoke-virtual {p3, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 150
    :goto_1
    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3}, Ljava/lang/StringBuilder;-><init>()V

    const-string p4, "macro "

    invoke-virtual {p3, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    const-string p4, ": "

    invoke-virtual {p3, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-static {v0, p3}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 151
    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->cancelCall()V

    .line 152
    const-string p3, "Watch Recorder connected"

    invoke-virtual {p1, p3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p3

    if-eqz p3, :cond_3

    .line 153
    if-eqz p2, :cond_2

    invoke-virtual {p2}, Ldev/local/hotspot/Dark$Session;->recordedInBackground()V

    .line 154
    :cond_2
    return-void

    .line 156
    :cond_3
    if-eqz p2, :cond_4

    invoke-virtual {p2}, Ldev/local/hotspot/Dark$Session;->release()V

    .line 159
    :cond_4
    const-string p2, "Miles recording connected"

    invoke-virtual {p1, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_5

    return-void

    .line 160
    :cond_5
    const-string p2, "screenoff-pending"

    invoke-virtual {p1, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_6

    .line 162
    const-wide/16 p2, 0x1f4

    :try_start_2
    invoke-static {p2, p3}, Ljava/lang/Thread;->sleep(J)V

    const-string p2, "input keyevent KEYCODE_SLEEP"

    invoke-static {p2}, Ldev/local/hotspot/AdbShell;->run(Ljava/lang/String;)Ljava/lang/String;
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_2

    goto :goto_2

    :catch_2
    move-exception p2

    invoke-static {p2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p2

    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3}, Ljava/lang/StringBuilder;-><init>()V

    const-string p4, "screen off failed: "

    invoke-virtual {p3, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {v0, p2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 164
    :cond_6
    :goto_2
    nop

    .line 165
    new-instance p2, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object p3

    invoke-direct {p2, p3}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance p3, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda1;

    invoke-direct {p3, p5, p1}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda1;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    invoke-virtual {p2, p3}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 166
    return-void
.end method

.method public onPlaceCall(Landroid/net/Uri;Landroid/telecom/PhoneAccountHandle;Z)V
    .locals 7

    invoke-static {p0, p1}, Ldev/local/hotspot/Fast;->handle(Ldev/local/hotspot/Redirect;Landroid/net/Uri;)Z

    move-result v0

    if-eqz v0, :not_fast

    return-void

    :not_fast

    .line 78
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v4

    .line 79
    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->getApplicationContext()Landroid/content/Context;

    move-result-object v6

    .line 80
    invoke-virtual {v6}, Landroid/content/Context;->getApplicationInfo()Landroid/content/pm/ApplicationInfo;

    move-result-object p2

    iget-object p2, p2, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    invoke-static {p1, p2}, Ldev/local/hotspot/Redirect;->commandFor(Landroid/net/Uri;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    .line 81
    const/4 p3, 0x0

    if-nez p2, :cond_0

    invoke-static {p1}, Ldev/local/hotspot/Redirect;->macroCode(Landroid/net/Uri;)Ljava/lang/String;

    move-result-object v0

    move-object v2, v0

    goto :goto_0

    :cond_0
    move-object v2, p3

    .line 82
    :goto_0
    invoke-static {v2}, Ldev/local/hotspot/WatchDial;->forCode(Ljava/lang/String;)Ldev/local/hotspot/WatchDial;

    move-result-object v0

    .line 83
    const-string v1, "00"

    if-eqz p2, :cond_1

    invoke-virtual {p1}, Landroid/net/Uri;->getSchemeSpecificPart()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1, v4, v5}, Ldev/local/hotspot/ShortcutStatus;->accepted(Ljava/lang/String;J)V

    goto :goto_1

    .line 84
    :cond_1
    if-eqz v2, :cond_3

    if-nez v0, :cond_2

    invoke-virtual {v2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_3

    .line 85
    :cond_2
    invoke-static {v2, v4, v5}, Ldev/local/hotspot/ShortcutStatus;->accepted(Ljava/lang/String;J)V

    .line 87
    :cond_3
    :goto_1
    if-eqz v2, :cond_4

    if-nez v0, :cond_4

    invoke-virtual {v2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_4

    const/4 p1, 0x1

    goto :goto_2

    :cond_4
    const/4 p1, 0x0

    .line 88
    :goto_2
    if-nez p2, :cond_6

    if-eqz v2, :cond_5

    goto :goto_3

    :cond_5
    move-object v3, p3

    goto :goto_4

    :cond_6
    :goto_3
    invoke-static {v6, p1}, Ldev/local/hotspot/Dark;->begin(Landroid/content/Context;Z)Ldev/local/hotspot/Dark$Session;

    move-result-object p1

    move-object v3, p1

    .line 89
    :goto_4
    if-nez p2, :cond_e

    .line 90
    nop

    .line 91
    if-nez v2, :cond_7

    invoke-virtual {p0}, Ldev/local/hotspot/Redirect;->placeCallUnmodified()V

    return-void

    .line 92
    :cond_7
    if-eqz v0, :cond_8

    .line 94
    new-instance p1, Ljava/lang/Thread;

    new-instance p2, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda6;

    invoke-direct {p2, p0, v0, v6, v3}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda6;-><init>(Ldev/local/hotspot/Redirect;Ldev/local/hotspot/WatchDial;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V

    invoke-direct {p1, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 103
    invoke-virtual {p1}, Ljava/lang/Thread;->start()V

    .line 104
    return-void

    .line 106
    :cond_8
    const-string p1, "000"

    invoke-virtual {v2, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_9

    invoke-virtual {v2}, Ljava/lang/String;->length()I

    move-result p1

    const/4 p2, 0x3

    if-le p1, p2, :cond_9

    .line 108
    invoke-virtual {v2, p2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    .line 109
    new-instance p2, Ljava/lang/Thread;

    new-instance p3, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda7;

    invoke-direct {p3, p0, p1, v6, v3}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda7;-><init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V

    invoke-direct {p2, p3}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 120
    invoke-virtual {p2}, Ljava/lang/Thread;->start()V

    .line 121
    return-void

    .line 123
    :cond_9
    invoke-virtual {v2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_d

    .line 125
    invoke-virtual {v2}, Ljava/lang/String;->length()I

    move-result p1

    const/4 p2, 0x2

    if-le p1, p2, :cond_a

    invoke-virtual {v2, p2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Ldev/local/hotspot/Redirect;->decode(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    .line 126
    :cond_a
    invoke-virtual {v2}, Ljava/lang/String;->length()I

    move-result p1

    if-le p1, p2, :cond_c

    if-eqz p3, :cond_b

    invoke-virtual {p3}, Ljava/lang/String;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_b

    invoke-virtual {p3}, Ljava/lang/String;->length()I

    move-result p1

    const/16 p2, 0x3c

    if-gt p1, p2, :cond_b

    const-string p1, "[a-z ]+"

    invoke-virtual {p3, p1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_c

    .line 127
    :cond_b
    new-instance p1, Ljava/lang/Thread;

    new-instance p2, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;

    invoke-direct {p2, p0, v6, v3}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda8;-><init>(Ldev/local/hotspot/Redirect;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V

    invoke-direct {p1, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    invoke-virtual {p1}, Ljava/lang/Thread;->start()V

    .line 128
    new-instance p1, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object p2

    invoke-direct {p1, p2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance p2, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda9;

    invoke-direct {p2, v6}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda9;-><init>(Landroid/content/Context;)V

    invoke-virtual {p1, p2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 129
    return-void

    .line 131
    :cond_c
    new-instance p1, Ljava/lang/Thread;

    new-instance p2, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;

    invoke-direct {p2, p0, p3, v6, v3}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda10;-><init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Landroid/content/Context;Ldev/local/hotspot/Dark$Session;)V

    invoke-direct {p1, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 139
    invoke-virtual {p1}, Ljava/lang/Thread;->start()V

    .line 140
    return-void

    .line 143
    :cond_d
    new-instance p1, Ljava/lang/Thread;

    new-instance v0, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;

    move-object v1, p0

    invoke-direct/range {v0 .. v6}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda11;-><init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Ldev/local/hotspot/Dark$Session;JLandroid/content/Context;)V

    invoke-direct {p1, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 166
    invoke-virtual {p1}, Ljava/lang/Thread;->start()V

    .line 167
    return-void

    .line 169
    :cond_e
    move-object v1, p0

    new-instance p1, Ljava/lang/Thread;

    new-instance p3, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;

    invoke-direct {p3, p0, p2, v3, v6}, Ldev/local/hotspot/Redirect$$ExternalSyntheticLambda12;-><init>(Ldev/local/hotspot/Redirect;Ljava/lang/String;Ldev/local/hotspot/Dark$Session;Landroid/content/Context;)V

    invoke-direct {p1, p3}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 177
    invoke-virtual {p1}, Ljava/lang/Thread;->start()V

    .line 178
    return-void
.end method
