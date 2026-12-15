import java.io.File;
import java.util.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.immutable.instruction.*;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;
import org.jf.dexlib2.writer.pool.DexPool;

/** Add two UI dispatch wrappers, preserving both original method bodies. */
public class Build {
    static final String IMPL = "Lcom/android/incallui/InCallServiceImpl;";
    static final String CALL = "Landroid/telecom/Call;";
    static final String SERVICE = "Landroid/telecom/InCallService;";
    static final String GATE = "Ldev/local/callui/ShortcutGate;";
    static final Opcodes OPS = Opcodes.forDexVersion(39);

    static ImmutableMethod copy(Method m, String name, MethodImplementation code) {
        return new ImmutableMethod(IMPL, name, m.getParameters(), m.getReturnType(),
                m.getAccessFlags(), m.getAnnotations(), m.getHiddenApiRestrictions(), code);
    }

    static ClassDef wrap(ClassDef c) {
        List<Method> methods = new ArrayList<>();
        int changed = 0;
        for (Method m : c.getMethods()) {
            String name = m.getName();
            boolean add = "onCallAdded".equals(name);
            if (!add && !"onCallRemoved".equals(name)) {
                methods.add(m);
                continue;
            }
            if (!m.getParameterTypes().equals(List.of(CALL)) || !"V".equals(m.getReturnType())
                    || m.getAccessFlags() != 17) throw new IllegalStateException(name);
            String original = add ? "shortcutOriginalAdd" : "shortcutOriginalRemove";
            methods.add(copy(m, original, m.getImplementation()));
            var gate = new ImmutableMethodReference(GATE, add ? "defer" : "removed",
                    add ? List.of(SERVICE, CALL) : List.of(CALL), "Z");
            var stock = new ImmutableMethodReference(IMPL, original, List.of(CALL), "V");
            // v0 = result, v1 = this, v2 = Call. Branch offsets are in code units.
            methods.add(copy(m, name, new ImmutableMethodImplementation(3, List.of(
                    new ImmutableInstruction35c(Opcode.INVOKE_STATIC, add ? 2 : 1, add ? 1 : 2, add ? 2 : 0, 0,0,0, gate),
                    new ImmutableInstruction11x(Opcode.MOVE_RESULT, 0),
                    new ImmutableInstruction21t(Opcode.IF_NEZ, 0, 5),
                    new ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL, 2, 1,2,0,0,0, stock),
                    new ImmutableInstruction10x(Opcode.RETURN_VOID)), List.of(), List.of())));
            changed++;
        }
        if (changed != 2) throw new IllegalStateException("Unexpected Samsung callbacks");
        return new ImmutableClassDef(c.getType(), c.getAccessFlags(), c.getSuperclass(), c.getInterfaces(),
                c.getSourceFile(), c.getAnnotations(), c.getFields(), methods);
    }

    public static void main(String[] args) throws Exception {
        var stock = DexFileFactory.loadDexFile(new File(args[0]), OPS);
        var extra = DexFileFactory.loadDexFile(new File(args[1]), OPS);
        if (extra.getClasses().stream().noneMatch(c -> c.getType().equals(GATE)))
            throw new IllegalStateException("Gate missing");
        DexPool pool = new DexPool(OPS);
        boolean found = false;
        for (ClassDef c : stock.getClasses()) {
            if (IMPL.equals(c.getType())) {
                pool.internClass(wrap(c));
                found = true;
            } else pool.internClass(c);
        }
        if (!found) throw new IllegalStateException(IMPL);
        for (ClassDef c : extra.getClasses()) {
            if (!c.getType().startsWith("Ldev/local/callui/"))
                throw new IllegalStateException(c.getType());
            pool.internClass(c);
        }
        pool.writeTo(new org.jf.dexlib2.writer.io.FileDataStore(new File(args[2])));
        var result = DexFileFactory.loadDexFile(new File(args[2]), OPS);
        if (result.getClasses().size() != stock.getClasses().size() + extra.getClasses().size())
            throw new AssertionError();
        System.out.println("Verified " + result.getClasses().size() + " classes in second DEX");
    }
}
