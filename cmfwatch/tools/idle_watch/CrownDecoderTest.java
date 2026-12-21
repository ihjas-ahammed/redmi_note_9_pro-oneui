package qr;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CrownDecoderTest {
    public static void main(String[] args) throws IOException {
        byte[] wire = System.in.readAllBytes();
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < args.length; i++) expected.add(Integer.parseInt(args[i]));
        for (int step : new int[]{1, 7, 20, 244, 512, wire.length}) {
            List<Integer> seen = new ArrayList<>();
            int[] events = new int[2];
            CrownDecoder decoder = new CrownDecoder(seen::add, () -> events[0]++, () -> events[1]++);
            for (int i = 0; i < wire.length; i += step)
                decoder.accept(Arrays.copyOfRange(wire, i, Math.min(wire.length, i + step)));
            if (!expected.equals(seen)) throw new AssertionError("Mismatched key sequence");
            if (events[0] != 2 || events[1] != 1) throw new AssertionError("Missing stream markers");
            try {
                decoder.accept(new byte[]{29, -16, -127, -1, -1});
                throw new AssertionError("Oversized packet accepted");
            } catch (IllegalArgumentException ok) {
                if (!expected.equals(seen)) throw new AssertionError("Extra key");
            }
        }
        System.out.println("Decoder matched " + expected.size() + " keys at six fragment sizes.");
    }
}
