.class public final Lai/meta/miles/api/MilesApi;
.super Ljava/lang/Object;
.source "MilesApi.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lai/meta/miles/api/MilesApi$Request;,
        Lai/meta/miles/api/MilesApi$Result;,
        Lai/meta/miles/api/MilesApi$Callback;,
        Lai/meta/miles/api/MilesApi$MilesException;,
        Lai/meta/miles/api/MilesApi$WatchSession;,
        Lai/meta/miles/api/MilesApi$WatchListener;
    }
.end annotation


# static fields
.field private static final AUTHORITY:Ljava/lang/String; = "ai.meta.miles.api"

.field public static final CONTROL:Ljava/lang/String; = "control"

.field public static final PACKAGE:Ljava/lang/String; = "ai.meta.miles"

.field public static final READ:Ljava/lang/String; = "read"

.field private static final ROOT:Landroid/net/Uri;

.field public static final WRITE:Ljava/lang/String; = "write"


# direct methods
.method static bridge synthetic -$$Nest$smcall(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;
    .locals 0

    invoke-static {p0, p1, p2}, Lai/meta/miles/api/MilesApi;->call(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smcopy(Landroid/os/ParcelFileDescriptor;Ljava/io/OutputStream;)V
    .locals 0

    invoke-static {p0, p1}, Lai/meta/miles/api/MilesApi;->copy(Landroid/os/ParcelFileDescriptor;Ljava/io/OutputStream;)V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 1

    .line 53
    const-string v0, "content://ai.meta.miles.api"

    invoke-static {v0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v0

    sput-object v0, Lai/meta/miles/api/MilesApi;->ROOT:Landroid/net/Uri;

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    .line 55
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static access(Landroid/content/Context;)Ljava/util/Set;
    .locals 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            ")",
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 65
    const-string v0, "status"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Lai/meta/miles/api/MilesApi;->call(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p0

    const-string v0, "access"

    invoke-virtual {p0, v0}, Landroid/os/Bundle;->getStringArray(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    .line 66
    new-instance v0, Ljava/util/HashSet;

    if-nez p0, :cond_0

    const/4 p0, 0x0

    new-array p0, p0, [Ljava/lang/String;

    :cond_0
    invoke-static {p0}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;

    move-result-object p0

    invoke-direct {v0, p0}, Ljava/util/HashSet;-><init>(Ljava/util/Collection;)V

    return-object v0
.end method

.method private static call(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 448
    invoke-static {p0}, Lai/meta/miles/api/MilesApi;->isAvailable(Landroid/content/Context;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_1

    .line 453
    :try_start_0
    invoke-virtual {p0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p0

    sget-object v0, Lai/meta/miles/api/MilesApi;->ROOT:Landroid/net/Uri;

    invoke-virtual {p0, v0, p1, v1, p2}, Landroid/content/ContentResolver;->call(Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p0
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    .line 456
    nop

    .line 457
    if-eqz p0, :cond_0

    .line 458
    const-class p1, Lai/meta/miles/api/MilesApi;

    invoke-virtual {p1}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object p1

    invoke-virtual {p0, p1}, Landroid/os/Bundle;->setClassLoader(Ljava/lang/ClassLoader;)V

    .line 459
    return-object p0

    .line 457
    :cond_0
    new-instance p0, Lai/meta/miles/api/MilesApi$MilesException;

    const-string p1, "Miles did not answer"

    invoke-direct {p0, p1, v1}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p0

    .line 454
    :catch_0
    move-exception p0

    .line 455
    new-instance p1, Lai/meta/miles/api/MilesApi$MilesException;

    invoke-virtual {p0}, Ljava/lang/RuntimeException;->getMessage()Ljava/lang/String;

    move-result-object p2

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Miles did not take the call: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-direct {p1, p2, p0}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p1

    .line 449
    :cond_1
    new-instance p0, Lai/meta/miles/api/MilesApi$MilesException;

    const-string p1, "Miles is not installed, is too old, or <queries> is missing"

    invoke-direct {p0, p1, v1}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p0
.end method

.method public static varargs connect(Landroid/app/Activity;I[Ljava/lang/String;)V
    .locals 0

    .line 80
    invoke-static {p2}, Lai/meta/miles/api/MilesApi;->connectIntent([Ljava/lang/String;)Landroid/content/Intent;

    move-result-object p2

    invoke-virtual {p0, p2, p1}, Landroid/app/Activity;->startActivityForResult(Landroid/content/Intent;I)V

    .line 81
    return-void
.end method

.method public static varargs connectIntent([Ljava/lang/String;)Landroid/content/Intent;
    .locals 2

    .line 85
    new-instance v0, Landroid/content/Intent;

    const-string v1, "ai.meta.miles.api.CONNECT"

    invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    const-string v1, "ai.meta.miles"

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setPackage(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    const-string v1, "access"

    invoke-virtual {v0, v1, p0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;[Ljava/lang/String;)Landroid/content/Intent;

    move-result-object p0

    return-object p0
.end method

.method private static copy(Landroid/os/ParcelFileDescriptor;Ljava/io/OutputStream;)V
    .locals 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 438
    new-instance v0, Landroid/os/ParcelFileDescriptor$AutoCloseInputStream;

    invoke-direct {v0, p0}, Landroid/os/ParcelFileDescriptor$AutoCloseInputStream;-><init>(Landroid/os/ParcelFileDescriptor;)V

    .line 440
    const/16 p0, 0x4000

    :try_start_0
    new-array p0, p0, [B

    .line 441
    :goto_0
    invoke-virtual {v0, p0}, Ljava/io/InputStream;->read([B)I

    move-result v1

    if-ltz v1, :cond_0

    const/4 v2, 0x0

    invoke-virtual {p1, p0, v2, v1}, Ljava/io/OutputStream;->write([BII)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    .line 443
    :cond_0
    invoke-virtual {v0}, Ljava/io/InputStream;->close()V

    .line 444
    nop

    .line 445
    return-void

    .line 443
    :catchall_0
    move-exception p0

    invoke-virtual {v0}, Ljava/io/InputStream;->close()V

    .line 444
    throw p0
.end method

.method public static disconnect(Landroid/content/Context;)V
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 90
    const-string v0, "disconnect"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Lai/meta/miles/api/MilesApi;->call(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    .line 91
    return-void
.end method

.method public static isAvailable(Landroid/content/Context;)Z
    .locals 2

    .line 59
    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    const-string v0, "ai.meta.miles.api"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/pm/PackageManager;->resolveContentProvider(Ljava/lang/String;I)Landroid/content/pm/ProviderInfo;

    move-result-object p0

    .line 60
    if-eqz p0, :cond_0

    const-string v0, "ai.meta.miles"

    iget-object p0, p0, Landroid/content/pm/ProviderInfo;->packageName:Ljava/lang/String;

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 v1, 0x1

    :cond_0
    return v1
.end method

.method public static isSignedIn(Landroid/content/Context;)Z
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 71
    const-string v0, "status"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Lai/meta/miles/api/MilesApi;->call(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p0

    const-string v0, "signedIn"

    invoke-virtual {p0, v0}, Landroid/os/Bundle;->getBoolean(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method public static varargs run(Landroid/content/Context;[Ljava/lang/String;)Lai/meta/miles/api/MilesApi$Result;
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 99
    new-instance v0, Lai/meta/miles/api/MilesApi$Request;

    invoke-direct {v0, p1}, Lai/meta/miles/api/MilesApi$Request;-><init>([Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Lai/meta/miles/api/MilesApi$Request;->run(Landroid/content/Context;)Lai/meta/miles/api/MilesApi$Result;

    move-result-object p0

    return-object p0
.end method

.method public static varargs runAsync(Landroid/content/Context;Lai/meta/miles/api/MilesApi$Callback;[Ljava/lang/String;)V
    .locals 1

    .line 104
    new-instance v0, Lai/meta/miles/api/MilesApi$Request;

    invoke-direct {v0, p2}, Lai/meta/miles/api/MilesApi$Request;-><init>([Ljava/lang/String;)V

    invoke-virtual {v0, p0, p1}, Lai/meta/miles/api/MilesApi$Request;->runAsync(Landroid/content/Context;Lai/meta/miles/api/MilesApi$Callback;)V

    .line 105
    return-void
.end method

.method public static varargs watch(Landroid/content/Context;Ljava/lang/String;Ljava/io/File;[Ljava/lang/String;)Lorg/json/JSONObject;
    .locals 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 128
    invoke-static {}, Landroid/os/Looper;->myLooper()Landroid/os/Looper;

    move-result-object v0

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    if-eq v0, v1, :cond_5

    .line 131
    new-instance v0, Landroid/os/Bundle;

    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V

    .line 132
    const/4 v1, 0x0

    :goto_0
    add-int/lit8 v2, v1, 0x1

    array-length v3, p3

    if-ge v2, v3, :cond_0

    .line 133
    aget-object v3, p3, v1

    aget-object v2, p3, v2

    invoke-virtual {v0, v3, v2}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    .line 132
    add-int/lit8 v1, v1, 0x2

    goto :goto_0

    .line 135
    :cond_0
    new-instance p3, Landroid/os/Bundle;

    invoke-direct {p3}, Landroid/os/Bundle;-><init>()V

    .line 136
    const-string v1, "op"

    invoke-virtual {p3, v1, p1}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    .line 137
    const-string p1, "args"

    invoke-virtual {p3, p1, v0}, Landroid/os/Bundle;->putBundle(Ljava/lang/String;Landroid/os/Bundle;)V

    .line 138
    nop

    .line 140
    const/4 p1, 0x0

    if-eqz p2, :cond_1

    .line 141
    const/high16 v0, 0x10000000

    :try_start_0
    invoke-static {p2, v0}, Landroid/os/ParcelFileDescriptor;->open(Ljava/io/File;I)Landroid/os/ParcelFileDescriptor;

    move-result-object p2
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_1
    .catch Lorg/json/JSONException; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 142
    :try_start_1
    const-string v0, "file"

    invoke-virtual {p3, v0, p2}, Landroid/os/Bundle;->putParcelable(Ljava/lang/String;Landroid/os/Parcelable;)V

    goto :goto_1

    .line 153
    :catchall_0
    move-exception p0

    goto :goto_5

    .line 150
    :catch_0
    move-exception p0

    goto :goto_3

    .line 148
    :catch_1
    move-exception p0

    goto :goto_4

    .line 140
    :cond_1
    move-object p2, p1

    .line 144
    :goto_1
    const-string v0, "watch"

    invoke-static {p0, v0, p3}, Lai/meta/miles/api/MilesApi;->call(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p0

    .line 145
    const-string p3, "error"

    invoke-virtual {p0, p3}, Landroid/os/Bundle;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    .line 146
    if-nez p3, :cond_3

    .line 147
    new-instance p1, Lorg/json/JSONObject;

    const-string p3, "json"

    const-string v0, "{}"

    invoke-virtual {p0, p3, v0}, Landroid/os/Bundle;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-direct {p1, p0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V
    :try_end_1
    .catch Ljava/io/IOException; {:try_start_1 .. :try_end_1} :catch_4
    .catch Lorg/json/JSONException; {:try_start_1 .. :try_end_1} :catch_3
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    .line 153
    if-eqz p2, :cond_2

    .line 155
    :try_start_2
    invoke-virtual {p2}, Landroid/os/ParcelFileDescriptor;->close()V
    :try_end_2
    .catch Ljava/io/IOException; {:try_start_2 .. :try_end_2} :catch_2

    .line 158
    goto :goto_2

    .line 156
    :catch_2
    move-exception p0

    .line 147
    :cond_2
    :goto_2
    return-object p1

    .line 146
    :cond_3
    :try_start_3
    new-instance p0, Lai/meta/miles/api/MilesApi$MilesException;

    invoke-direct {p0, p3, p1}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p0
    :try_end_3
    .catch Ljava/io/IOException; {:try_start_3 .. :try_end_3} :catch_4
    .catch Lorg/json/JSONException; {:try_start_3 .. :try_end_3} :catch_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    .line 153
    :catchall_1
    move-exception p0

    move-object p1, p2

    goto :goto_5

    .line 150
    :catch_3
    move-exception p0

    move-object p1, p2

    .line 151
    :goto_3
    :try_start_4
    new-instance p2, Lai/meta/miles/api/MilesApi$MilesException;

    const-string p3, "Miles gave no JSON"

    invoke-direct {p2, p3, p0}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p2

    .line 148
    :catch_4
    move-exception p0

    move-object p1, p2

    .line 149
    :goto_4
    new-instance p2, Lai/meta/miles/api/MilesApi$MilesException;

    invoke-virtual {p0}, Ljava/io/IOException;->getMessage()Ljava/lang/String;

    move-result-object p3

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "the file could not be read: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-direct {p2, p3, p0}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p2
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_0

    .line 153
    :goto_5
    if-eqz p1, :cond_4

    .line 155
    :try_start_5
    invoke-virtual {p1}, Landroid/os/ParcelFileDescriptor;->close()V
    :try_end_5
    .catch Ljava/io/IOException; {:try_start_5 .. :try_end_5} :catch_5

    .line 158
    goto :goto_6

    .line 156
    :catch_5
    move-exception p1

    .line 160
    :cond_4
    :goto_6
    throw p0

    .line 129
    :cond_5
    new-instance p0, Ljava/lang/IllegalStateException;

    const-string p1, "MilesApi.watch on the main thread"

    invoke-direct {p0, p1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method public static watchDial(Landroid/content/Context;Lai/meta/miles/api/MilesApi$WatchListener;)Lai/meta/miles/api/MilesApi$WatchSession;
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 191
    new-instance v0, Lai/meta/miles/api/MilesApi$WatchSession;

    const-string v1, "dial"

    invoke-direct {v0, p0, v1, p1}, Lai/meta/miles/api/MilesApi$WatchSession;-><init>(Landroid/content/Context;Ljava/lang/String;Lai/meta/miles/api/MilesApi$WatchListener;)V

    return-object v0
.end method

.method public static watchKeys(Landroid/content/Context;Lai/meta/miles/api/MilesApi$WatchListener;)Lai/meta/miles/api/MilesApi$WatchSession;
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 182
    new-instance v0, Lai/meta/miles/api/MilesApi$WatchSession;

    const-string v1, "keys"

    invoke-direct {v0, p0, v1, p1}, Lai/meta/miles/api/MilesApi$WatchSession;-><init>(Landroid/content/Context;Ljava/lang/String;Lai/meta/miles/api/MilesApi$WatchListener;)V

    return-object v0
.end method

.method public static watchTimer(Landroid/content/Context;Ljava/lang/Runnable;)Landroid/database/ContentObserver;
    .locals 3

    .line 109
    new-instance v0, Lai/meta/miles/api/MilesApi$1;

    new-instance v1, Landroid/os/Handler;

    .line 110
    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v2

    invoke-direct {v1, v2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    invoke-direct {v0, v1, p1}, Lai/meta/miles/api/MilesApi$1;-><init>(Landroid/os/Handler;Ljava/lang/Runnable;)V

    .line 116
    invoke-virtual {p0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p0

    sget-object p1, Lai/meta/miles/api/MilesApi;->ROOT:Landroid/net/Uri;

    .line 117
    const-string v1, "timer"

    invoke-static {p1, v1}, Landroid/net/Uri;->withAppendedPath(Landroid/net/Uri;Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p1

    const/4 v1, 0x0

    invoke-virtual {p0, p1, v1, v0}, Landroid/content/ContentResolver;->registerContentObserver(Landroid/net/Uri;ZLandroid/database/ContentObserver;)V

    .line 118
    return-object v0
.end method

.method public static watchWatch(Landroid/content/Context;Ljava/lang/Runnable;)Landroid/database/ContentObserver;
    .locals 3

    .line 165
    new-instance v0, Lai/meta/miles/api/MilesApi$2;

    new-instance v1, Landroid/os/Handler;

    .line 166
    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v2

    invoke-direct {v1, v2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    invoke-direct {v0, v1, p1}, Lai/meta/miles/api/MilesApi$2;-><init>(Landroid/os/Handler;Ljava/lang/Runnable;)V

    .line 172
    invoke-virtual {p0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p0

    sget-object p1, Lai/meta/miles/api/MilesApi;->ROOT:Landroid/net/Uri;

    .line 173
    const-string v1, "watch"

    invoke-static {p1, v1}, Landroid/net/Uri;->withAppendedPath(Landroid/net/Uri;Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p1

    const/4 v1, 0x0

    invoke-virtual {p0, p1, v1, v0}, Landroid/content/ContentResolver;->registerContentObserver(Landroid/net/Uri;ZLandroid/database/ContentObserver;)V

    .line 174
    return-object v0
.end method
