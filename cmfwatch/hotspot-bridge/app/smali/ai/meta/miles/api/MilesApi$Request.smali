.class public final Lai/meta/miles/api/MilesApi$Request;
.super Ljava/lang/Object;
.source "MilesApi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lai/meta/miles/api/MilesApi;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "Request"
.end annotation


# instance fields
.field private final extras:Landroid/os/Bundle;

.field private final files:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/io/File;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method public varargs constructor <init>([Ljava/lang/String;)V
    .locals 2

    .line 278
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 275
    new-instance v0, Landroid/os/Bundle;

    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V

    iput-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->extras:Landroid/os/Bundle;

    .line 276
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    iput-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->files:Ljava/util/Map;

    .line 279
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->extras:Landroid/os/Bundle;

    const-string v1, "args"

    invoke-virtual {v0, v1, p1}, Landroid/os/Bundle;->putStringArray(Ljava/lang/String;[Ljava/lang/String;)V

    .line 280
    return-void
.end method


# virtual methods
.method public asText()Lai/meta/miles/api/MilesApi$Request;
    .locals 3

    .line 296
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->extras:Landroid/os/Bundle;

    const-string v1, "json"

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2}, Landroid/os/Bundle;->putBoolean(Ljava/lang/String;Z)V

    .line 297
    return-object p0
.end method

.method public file(Ljava/lang/String;Ljava/io/File;)Lai/meta/miles/api/MilesApi$Request;
    .locals 1

    .line 290
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->files:Ljava/util/Map;

    invoke-interface {v0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 291
    return-object p0
.end method

.method public run(Landroid/content/Context;)Lai/meta/miles/api/MilesApi$Result;
    .locals 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Lai/meta/miles/api/MilesApi$MilesException;
        }
    .end annotation

    .line 307
    invoke-static {}, Landroid/os/Looper;->myLooper()Landroid/os/Looper;

    move-result-object v0

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    if-eq v0, v1, :cond_3

    .line 310
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 312
    :try_start_0
    new-instance v1, Landroid/os/Bundle;

    invoke-direct {v1}, Landroid/os/Bundle;-><init>()V

    .line 313
    iget-object v2, p0, Lai/meta/miles/api/MilesApi$Request;->files:Ljava/util/Map;

    invoke-interface {v2}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :goto_0
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_0

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/Map$Entry;

    .line 314
    nop

    .line 315
    invoke-interface {v3}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/io/File;

    const/high16 v5, 0x10000000

    invoke-static {v4, v5}, Landroid/os/ParcelFileDescriptor;->open(Ljava/io/File;I)Landroid/os/ParcelFileDescriptor;

    move-result-object v4

    .line 316
    invoke-interface {v0, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 317
    invoke-interface {v3}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    invoke-virtual {v1, v3, v4}, Landroid/os/Bundle;->putParcelable(Ljava/lang/String;Landroid/os/Parcelable;)V

    .line 318
    goto :goto_0

    .line 319
    :cond_0
    new-instance v2, Landroid/os/Bundle;

    iget-object v3, p0, Lai/meta/miles/api/MilesApi$Request;->extras:Landroid/os/Bundle;

    invoke-direct {v2, v3}, Landroid/os/Bundle;-><init>(Landroid/os/Bundle;)V

    .line 320
    const-string v3, "files"

    invoke-virtual {v2, v3, v1}, Landroid/os/Bundle;->putBundle(Ljava/lang/String;Landroid/os/Bundle;)V

    .line 321
    new-instance v1, Lai/meta/miles/api/MilesApi$Result;

    const-string v3, "run"

    invoke-static {p1, v3, v2}, Lai/meta/miles/api/MilesApi;->-$$Nest$smcall(Landroid/content/Context;Ljava/lang/String;Landroid/os/Bundle;)Landroid/os/Bundle;

    move-result-object p1

    invoke-direct {v1, p1}, Lai/meta/miles/api/MilesApi$Result;-><init>(Landroid/os/Bundle;)V
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_1
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 325
    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_1
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_1

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/ParcelFileDescriptor;

    .line 327
    :try_start_1
    invoke-virtual {v0}, Landroid/os/ParcelFileDescriptor;->close()V
    :try_end_1
    .catch Ljava/io/IOException; {:try_start_1 .. :try_end_1} :catch_0

    .line 330
    goto :goto_2

    .line 328
    :catch_0
    move-exception v0

    .line 331
    :goto_2
    goto :goto_1

    .line 321
    :cond_1
    return-object v1

    .line 325
    :catchall_0
    move-exception p1

    goto :goto_3

    .line 322
    :catch_1
    move-exception p1

    .line 323
    :try_start_2
    new-instance v1, Lai/meta/miles/api/MilesApi$MilesException;

    invoke-virtual {p1}, Ljava/io/IOException;->getMessage()Ljava/lang/String;

    move-result-object v2

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "a file could not be read: "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1, v2, p1}, Lai/meta/miles/api/MilesApi$MilesException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw v1
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    .line 325
    :goto_3
    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_4
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_2

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/ParcelFileDescriptor;

    .line 327
    :try_start_3
    invoke-virtual {v1}, Landroid/os/ParcelFileDescriptor;->close()V
    :try_end_3
    .catch Ljava/io/IOException; {:try_start_3 .. :try_end_3} :catch_2

    .line 330
    goto :goto_5

    .line 328
    :catch_2
    move-exception v1

    .line 331
    :goto_5
    goto :goto_4

    .line 332
    :cond_2
    throw p1

    .line 308
    :cond_3
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "MilesApi.run on the main thread; use runAsync"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method public runAsync(Landroid/content/Context;Lai/meta/miles/api/MilesApi$Callback;)V
    .locals 2

    .line 336
    invoke-virtual {p1}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p1

    .line 337
    new-instance v0, Lai/meta/miles/api/MilesApi$Request$1;

    const-string v1, "miles-api"

    invoke-direct {v0, p0, v1, p1, p2}, Lai/meta/miles/api/MilesApi$Request$1;-><init>(Lai/meta/miles/api/MilesApi$Request;Ljava/lang/String;Landroid/content/Context;Lai/meta/miles/api/MilesApi$Callback;)V

    .line 358
    invoke-virtual {v0}, Lai/meta/miles/api/MilesApi$Request$1;->start()V

    .line 359
    return-void
.end method

.method public stdin(Ljava/lang/String;)Lai/meta/miles/api/MilesApi$Request;
    .locals 2

    .line 284
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->extras:Landroid/os/Bundle;

    const-string v1, "stdin"

    invoke-virtual {v0, v1, p1}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    .line 285
    return-object p0
.end method

.method public timeout(J)Lai/meta/miles/api/MilesApi$Request;
    .locals 2

    .line 302
    iget-object v0, p0, Lai/meta/miles/api/MilesApi$Request;->extras:Landroid/os/Bundle;

    const-string v1, "timeoutMs"

    invoke-virtual {v0, v1, p1, p2}, Landroid/os/Bundle;->putLong(Ljava/lang/String;J)V

    .line 303
    return-object p0
.end method
