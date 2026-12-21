#!/usr/bin/env python3
"""Build a patched reCMF with WhatsApp quick replies (see ../docs/quick-reply-notes.md).
Usage: build.py WORKDIR   (needs apk/recmf.apk, tools: baksmali.jar, smali.jar in WORKDIR/tools)
"""
import os, re, shutil, subprocess, sys, zipfile
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W = sys.argv[1]
SDK = '/home/ihjas/miatoll-work/sdk/android-16'
BAK = f'{W}/tools/baksmali.jar'; SMALI = f'{W}/tools/smali.jar'
SRC = f'{ROOT}/apk/recmf.apk'
OUT = f'{W}/patched'
shutil.rmtree(OUT, ignore_errors=True); os.makedirs(OUT)

def run(*a, **k):
    r = subprocess.run(a, capture_output=True, text=True, **k)
    if r.returncode: sys.exit(f'FAILED {a[:3]}\n{r.stdout}\n{r.stderr}')
    return r.stdout

z = zipfile.ZipFile(SRC)
for n in ('classes2.dex', 'classes5.dex', 'classes11.dex'):
    open(f'{OUT}/{n}', 'wb').write(z.read(n))
    run('java', '-jar', BAK, 'd', f'{OUT}/{n}', '-o', f'{OUT}/s_{n[:-4]}')

def edit(path, fn):
    s = open(path).read(); t = fn(s)
    if s == t: sys.exit(f'no change: {path}')
    open(path, 'w').write(t)

# 1. two new enum constants in CmfCommand
P = f'{OUT}/s_classes2/dev/recmf/protocol/CmfCommand.smali'
def enum(s):
    s = s.replace('.field public static final enum WORKOUT_SUMMARY_GET:Ldev/recmf/protocol/CmfCommand;',
      '.field public static final enum WORKOUT_SUMMARY_GET:Ldev/recmf/protocol/CmfCommand;\n\n'
      '.field public static final enum QUICK_REPLY_LIST_SET:Ldev/recmf/protocol/CmfCommand;\n\n'
      '.field public static final enum QUICK_REPLY_RESULT:Ldev/recmf/protocol/CmfCommand;', 1)
    add = ''
    for name, ordn, code in (('QUICK_REPLY_LIST_SET', 87, 0x9073), ('QUICK_REPLY_RESULT', 88, 0x906e)):
        add += f'''    new-instance v0, Ldev/recmf/protocol/CmfCommand;
    const-string v1, "{name}"
    const/16 v2, {ordn}
    const v3, 0xffff
    const v4, {code}
    invoke-direct {{v0, v1, v2, v3, v4}}, Ldev/recmf/protocol/CmfCommand;-><init>(Ljava/lang/String;III)V
    sput-object v0, Ldev/recmf/protocol/CmfCommand;->{name}:Ldev/recmf/protocol/CmfCommand;

'''
    call = '    invoke-static {}, Ldev/recmf/protocol/CmfCommand;->$values()[Ldev/recmf/protocol/CmfCommand;'
    assert s.count(call) == 1
    s = s.replace(call, add + call)
    s = s.replace('.method private static final synthetic $values()[Ldev/recmf/protocol/CmfCommand;',
                  '.method private static final synthetic $values0()[Ldev/recmf/protocol/CmfCommand;')
    s = s.replace('->$values()[Ldev/recmf/protocol/CmfCommand;', '->$values()[Ldev/recmf/protocol/CmfCommand;')
    new = '''.method private static final synthetic $values()[Ldev/recmf/protocol/CmfCommand;
    .registers 6
    invoke-static {}, Ldev/recmf/protocol/CmfCommand;->$values0()[Ldev/recmf/protocol/CmfCommand;
    move-result-object v0
    array-length v1, v0
    add-int/lit8 v2, v1, 0x2
    new-array v2, v2, [Ldev/recmf/protocol/CmfCommand;
    const/4 v3, 0x0
    invoke-static {v0, v3, v2, v3, v1}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V
    sget-object v3, Ldev/recmf/protocol/CmfCommand;->QUICK_REPLY_LIST_SET:Ldev/recmf/protocol/CmfCommand;
    aput-object v3, v2, v1
    add-int/lit8 v1, v1, 0x1
    sget-object v3, Ldev/recmf/protocol/CmfCommand;->QUICK_REPLY_RESULT:Ldev/recmf/protocol/CmfCommand;
    aput-object v3, v2, v1
    return-object v2
.end method

'''
    i = s.index('.method private static final synthetic $values0()')
    return s[:i] + new + s[i:]
edit(P, enum)

# 2. decode(): unknown frames -> QR.unknown(cmd1, cmd2, body)
P = f'{OUT}/s_classes2/dev/recmf/protocol/CmfCodec.smali'
def dec(s):
    pat = '    invoke-direct/range {v4 .. v9}, Ldev/recmf/protocol/CmfDecoded$Dropped;-><init>(Ldev/recmf/protocol/CmfDropReason;Ldev/recmf/protocol/CmfCommand;Ljava/lang/Integer;Ljava/lang/Integer;[B)V'
    assert s.count(pat) == 1, s.count(pat)
    return s.replace(pat, '    invoke-static {v7, v8, v9}, Lqr/QR;->unknown(Ljava/lang/Integer;Ljava/lang/Integer;[B)V\n\n' + pat)
edit(P, dec)
def ackh(s):
    pat = '    invoke-direct {v3, v1, v4, v5, v6}, Ldev/recmf/protocol/CmfDecoded$Acknowledgement;-><init>(Ldev/recmf/protocol/CmfCommand;II[B)V'
    assert s.count(pat) == 1, s.count(pat)
    return s.replace(pat, '    invoke-static {v4, v5, v6}, Lqr/QR;->ack(II[B)V\n\n' + pat)
edit(P, ackh)

def dec0(s):
    h = '.method public final decode([B)Ldev/recmf/protocol/CmfDecoded;'
    i = s.index(h); j = s.index('.registers', i); k = s.index('\n', j)
    return s[:k+1] + '    invoke-static {p1}, Lqr/QR;->raw([B)V\n' + s[k+1:]
edit(P, dec0)

# 3. CmfConnection.send entry -> QR.conn(this, command)
P = f'{OUT}/s_classes5/dev/recmf/ble/CmfConnection.smali'
def snd(s):
    h = '.method public final send(Ldev/recmf/protocol/CmfCommand;[BLkotlin/coroutines/Continuation;)Ljava/lang/Object;'
    i = s.index(h); j = s.index('.registers', i); k = s.index('\n', j)
    return s[:k+1] + '    invoke-static {p0, p1}, Lqr/QR;->conn(Ljava/lang/Object;Ljava/lang/Object;)V\n' + s[k+1:]
edit(P, snd)

# Watch keys use the existing queue, after authentication. Only intercept the
# diagnostic characteristic. Handle it in callback order before coroutine dispatch.
def keys(s):
    ready = '    sget-object v7, Ldev/recmf/ble/ConnectionState;->READY:Ldev/recmf/ble/ConnectionState;'
    assert s.count(ready) == 1
    pos = s.index('\n', s.index('->setValue(Ljava/lang/Object;)V', s.index(ready)))
    s = s[:pos] + """
    iget-object v6, p1, Ldev/recmf/ble/CmfConnection;->context:Landroid/content/Context;
    iget-object v7, p1, Ldev/recmf/ble/CmfConnection;->gatt:Landroid/bluetooth/BluetoothGatt;
    invoke-static {p1, v6, v7}, Lqr/CrownLink;->ready(Ljava/lang/Object;Landroid/content/Context;Landroid/bluetooth/BluetoothGatt;)V
""" + s[pos:]
    stop = '.method private final teardown()V\n    .registers 6'
    assert s.count(stop) == 1
    s = s.replace(stop, stop + '\n    invoke-static {p0}, Lqr/CrownLink;->lost(Ljava/lang/Object;)V')
    # Reuse the queued CCCD operation for unsubscribe, including its completion callback.
    a = s.index('.method private final enableNotifications(')
    b = s.index('.end method', a)
    part = s[a:b]
    assert part.count('const/4 v0, 0x1') == part.count('sget-object v3, Landroid/bluetooth/BluetoothGattDescriptor;->ENABLE_NOTIFICATION_VALUE:[B') == 1
    part = part.replace('const/4 v0, 0x1', 'invoke-static {p2}, Lqr/CrownLink;->enable(Landroid/bluetooth/BluetoothGattCharacteristic;)Z\n    move-result v0')
    part = part.replace('sget-object v3, Landroid/bluetooth/BluetoothGattDescriptor;->ENABLE_NOTIFICATION_VALUE:[B',
        'invoke-static {p2}, Lqr/CrownLink;->cccd(Landroid/bluetooth/BluetoothGattCharacteristic;)[B\n    move-result-object v3')
    # v0 also represents success in the remainder of this method.
    part = part.replace('move-result v1', 'move-result v1\n    const/4 v0, 0x1', 1)
    return s[:a] + part + s[b:]
edit(P, keys)

def keys_rx(s):
    i = s.index('.method public onCharacteristicChanged(Landroid/bluetooth/BluetoothGatt;Landroid/bluetooth/BluetoothGattCharacteristic;[B)V')
    j = s.index('    const-string v0, "gatt"', i)
    return s[:j] + """    invoke-static {p1, p2, p3}, Lqr/CrownLink;->receive(Landroid/bluetooth/BluetoothGatt;Landroid/bluetooth/BluetoothGattCharacteristic;[B)Z
    move-result v0
    if-eqz v0, :normal_cmf
    return-void
    :normal_cmf
""" + s[j:]
edit(f'{OUT}/s_classes5/dev/recmf/ble/CmfConnection$callback$1.smali', keys_rx)

# 4. NotificationRelay.onCreate -> QR.relay(this)
P = f'{OUT}/s_classes11/dev/recmf/notifications/NotificationRelay.smali'
def rel(s):
    h = '    invoke-super {p0}, Landroid/service/notification/NotificationListenerService;->onCreate()V'
    assert s.count(h) == 1
    return s.replace(h, h + '\n    invoke-static {p0}, Lqr/QR;->relay(Landroid/service/notification/NotificationListenerService;)V')
edit(P, rel)

# 5. WatchNotification.toPayload -> QR.fix(payload)
P = f'{OUT}/s_classes11/dev/recmf/notifications/WatchNotification.smali'
def dd(s):
    pat = '    invoke-direct {p0, v2}, Ldev/recmf/notifications/NotificationRelay;->remember(Ljava/lang/String;)Z'
    assert s.count(pat) == 1, s.count(pat)
    return s.replace(pat, '    invoke-static {p1, v2}, Lqr/QR;->dedupeKey(Landroid/service/notification/StatusBarNotification;Ljava/lang/String;)Ljava/lang/String;\n\n    move-result-object v2\n\n' + pat)
edit(f'{OUT}/s_classes11/dev/recmf/notifications/NotificationRelay.smali', dd)

def pay(s):
    i = s.index('.method public final toPayload()[B')
    j = s.index('    return-object v2', i)
    return s[:j] + '    invoke-static {v2}, Lqr/QR;->fix([B)[B\n\n    move-result-object v2\n\n' + s[j:]
edit(P, pay)

# assemble
for n in ('classes2', 'classes5', 'classes11'):
    run('java', '-jar', SMALI, 'a', '-a', '36', f'{OUT}/s_{n}', '-o', f'{OUT}/{n}.new.dex')

# helper dex
os.makedirs(f'{OUT}/jc', exist_ok=True)
run('javac', '--release', '11', '-cp', f'{ROOT}/hotspot-bridge/android.jar', '-d', f'{OUT}/jc', f'{ROOT}/recmf-patch/java/qr/QR.java',
    f'{ROOT}/recmf-patch/java/qr/CrownLink.java', f'{ROOT}/tools/idle_watch/CrownDecoder.java')
cls = [os.path.join(dp, f) for dp, _, fs in os.walk(f'{OUT}/jc') for f in fs if f.endswith('.class')]
run(f'{SDK}/d8', '--min-api', '31', '--output', OUT, *cls)   # writes classes.dex
os.rename(f'{OUT}/classes.dex', f'{OUT}/classes_qr.dex')

# repack: copy, swap dex, drop signatures
repl = {'classes2.dex': 'classes2.new.dex', 'classes5.dex': 'classes5.new.dex', 'classes11.dex': 'classes11.new.dex'}
un = f'{OUT}/unsigned.apk'
with zipfile.ZipFile(un, 'w') as zo:
    for it in z.infolist():
        if it.filename.startswith('META-INF/') and re.search(r'\.(SF|RSA|DSA|EC)$|MANIFEST.MF', it.filename):
            continue
        data = open(f'{OUT}/{repl[it.filename]}', 'rb').read() if it.filename in repl else z.read(it.filename)
        zi = zipfile.ZipInfo(it.filename, (1981, 1, 1, 1, 1, 0)); zi.compress_type = it.compress_type
        zi.external_attr = it.external_attr
        zo.writestr(zi, data)
    zi = zipfile.ZipInfo('classes17.dex', (1981, 1, 1, 1, 1, 0)); zi.compress_type = zipfile.ZIP_STORED
    zo.writestr(zi, open(f'{OUT}/classes_qr.dex', 'rb').read())
run(f'{SDK}/zipalign', '-f', '-p', '4', un, f'{OUT}/aligned.apk')
kd = f'{ROOT}/recmf-patch'
if not os.path.exists(f'{kd}/key.p12'):
    run('bash', '-c', f'cd {kd} && openssl rand -hex 20 > key.pass && keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=reCMFpatch')
run(f'{SDK}/apksigner', 'sign', '--ks', f'{kd}/key.p12', '--ks-pass', f'file:{kd}/key.pass', '--out', f'{OUT}/recmf-qr.apk', f'{OUT}/aligned.apk')
print(run(f'{SDK}/apksigner', 'verify', '--print-certs', f'{OUT}/recmf-qr.apk').splitlines()[0])
print('built', f'{OUT}/recmf-qr.apk')
