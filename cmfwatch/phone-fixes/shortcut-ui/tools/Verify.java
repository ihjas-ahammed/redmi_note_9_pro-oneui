import android.telecom.Call;
import android.telecom.InCallService;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Load the actual edited library without registering a service or interacting with Telecom. */
public class Verify {
    public static void main(String[] args) throws Exception {
        ClassLoader loader = Verify.class.getClassLoader();
        Class<?> service = Class.forName("com.android.incallui.InCallServiceImpl", false, loader);
        if (!InCallService.class.isAssignableFrom(service)) throw new AssertionError();
        for (String name : new String[]{"onCallAdded","onCallRemoved","shortcutOriginalAdd","shortcutOriginalRemove"}) {
            Method m = service.getDeclaredMethod(name, Call.class);
            if (!Modifier.isPublic(m.getModifiers()) || m.getReturnType() != void.class)
                throw new AssertionError(name);
        }
        Class<?> gate = Class.forName("dev.local.callui.ShortcutGate", false, loader);
        gate.getDeclaredMethod("defer", InCallService.class, Call.class);
        gate.getDeclaredMethod("removed", Call.class);
        Class.forName("dev.local.callui.Stock", false, loader);
        System.out.println("ART loaded the Samsung service, both UI dispatchers and both original callbacks");
    }
}
