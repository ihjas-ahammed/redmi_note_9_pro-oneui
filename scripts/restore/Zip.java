import java.io.*;
import java.util.zip.*;

/** Android has no zip command. CLASSPATH=zip.dex app_process /system/bin Zip folder out.zip, then reads it back to check it. */
public class Zip {
    static final byte[] B = new byte[1 << 20];
    static void add(ZipOutputStream z, File root, File f) throws IOException {
        File[] in = f.listFiles();
        if (in != null) { for (File c : in) add(z, root, c); return; }
        z.putNextEntry(new ZipEntry(f.getPath().substring(root.getPath().length() + 1)));
        try (InputStream s = new FileInputStream(f)) { for (int n; (n = s.read(B)) > 0; ) z.write(B, 0, n); }
        z.closeEntry();
    }
    public static void main(String[] a) throws IOException {
        File root = new File(a[0]);
        try (ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(a[1]), 1 << 20))) { add(z, root, root); }
        int files = 0;
        try (ZipInputStream z = new ZipInputStream(new BufferedInputStream(new FileInputStream(a[1]), 1 << 20))) {
            while (z.getNextEntry() != null) { while (z.read(B) > 0) { } files++; } // a bad entry throws
        }
        System.out.println(files + " files, read back fine, " + new File(a[1]).length() / 1048576 + " MB");
    }
}
