.class Ldev/local/hotspot/Hotspot$1;
.super Ljava/lang/Object;
.source "Hotspot.java"

# interfaces
.implements Landroid/net/TetheringManager$StopTetheringCallback;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Ldev/local/hotspot/Hotspot;->onTetheredInterfacesChanged(Ljava/util/Set;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Ldev/local/hotspot/Hotspot;


# direct methods
.method constructor <init>(Ldev/local/hotspot/Hotspot;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010
        }
        names = {
            null
        }
    .end annotation

    .line 48
    iput-object p1, p0, Ldev/local/hotspot/Hotspot$1;->this$0:Ldev/local/hotspot/Hotspot;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onStopTetheringFailed(I)V
    .locals 3

    .line 49
    iget-object v0, p0, Ldev/local/hotspot/Hotspot$1;->this$0:Ldev/local/hotspot/Hotspot;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "Hotspot stop failed "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {v0, p1}, Ldev/local/hotspot/Hotspot;->-$$Nest$mfinish(Ldev/local/hotspot/Hotspot;Ljava/lang/String;)V

    return-void
.end method
