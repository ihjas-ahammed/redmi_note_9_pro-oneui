import android.os.Bundle;
import android.os.Handler;
import android.telecom.Call;
import com.android.incallui.InCallServiceImpl;
import dev.local.callui.ShortcutGate;

public class GateTest {
    static final InCallServiceImpl phone = new InCallServiceImpl();

    static void normal(Call c) {
        assert !ShortcutGate.defer(phone, c);
        assert !ShortcutGate.removed(c);
        assert c.callback == null;
    }

    static Call pending(String code) {
        Call c = new Call("tel:" + code);
        assert ShortcutGate.defer(phone, c);
        assert c.callback != null;
        return c;
    }

    static void run() throws Exception {
        for (String uri : new String[]{"tel:112","tel:911","tel:1234567890","tel:+123",
                "tel:45,3","tel:45%23","sip:45","watchrec:45","tel:45#x"}) normal(new Call(uri));
        for (int flag : new int[]{1,2,4,8,16}) {
            Call c = new Call("tel:45");
            c.details.properties = flag;
            normal(c);
        }
        for (int state : new int[]{1,2,3,4,7,8,10}) {
            Call c = new Call("tel:45");
            c.details.state = state;
            normal(c);
        }
        for (String code : new String[]{"1","3","4","5","6","00","00025","001002",
                "35","45","450","459","55","12345678"}) {
            phone.resolver.response = new Bundle(code, 99900);
            Call c = pending(code);
            Handler.drain();
            assert Handler.timers.isEmpty();
            Call incoming = new Call("tel:45");
            incoming.details.direction = 1;
            normal(incoming);
            c.callback.onStateChanged(c, Call.STATE_DISCONNECTED);
            assert ShortcutGate.removed(c);
            assert !ShortcutGate.removed(c);
            assert phone.visible.isEmpty();
        }
        for (Bundle reply : new Bundle[]{new Bundle("45", 99900), new Bundle("87", 90000), null}) {
            phone.resolver.response = reply;
            Call c = pending("87");
            Handler.drain();
            Handler.timers.get(0).run();
            Handler.retries.remove(0).run();
            assert phone.visible.remove(c);
            assert !ShortcutGate.removed(c);
        }
        phone.resolver.response = new Bundle("45", 99900);
        for (int state : new int[]{1,2,4}) {
            Call c = pending("45");
            Handler.drain();
            c.callback.onStateChanged(c, state);
            assert phone.visible.remove(c);
            assert !ShortcutGate.removed(c);
        }
        Call fast = pending("45");
        assert ShortcutGate.removed(fast);
        Handler.drain();
        Call changed = pending("45");
        changed.details.properties = 1;
        changed.callback.onDetailsChanged(changed, changed.details);
        Handler.drain();
        assert phone.visible.remove(changed);
        phone.resolver.fail = true;
        Call denied = pending("45");
        Handler.drain();
        assert phone.visible.remove(denied);
        assert Handler.timers.isEmpty() && phone.visible.isEmpty();
        System.out.println("Passed shortcut, emergency, ordinary, overlap, mismatch, timeout, state and cleanup cases");
    }

    public static void main(String[] args) throws Exception {
        try { run(); } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
        System.exit(0);
    }
}
