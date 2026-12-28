package dev.local.appvolume;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;

/** Minimal ADB client: runs one shell command on this phone's own adbd (127.0.0.1:5555, ro.adb.secure=0). */
final class AdbShell {
    private static final int A_CNXN=0x4e584e43,A_OPEN=0x4e45504f,A_OKAY=0x59414b4f,A_WRTE=0x45545257,A_CLSE=0x45534c43;

    private static void send(OutputStream o,int cmd,int a0,int a1,byte[] d) throws IOException{
        int sum=0; for(byte b:d)sum+=b&255;
        ByteBuffer h=ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        h.putInt(cmd).putInt(a0).putInt(a1).putInt(d.length).putInt(sum).putInt(cmd^0xffffffff);
        o.write(h.array()); o.write(d); o.flush();
    }
    static String run(String command) throws IOException{
        return run(command, null);
    }
    static String run(String command, Runnable onRecording) throws IOException{
        try(Socket s=new Socket()){
            s.connect(new InetSocketAddress("127.0.0.1",5555),3000);
            s.setSoTimeout(20000);
            OutputStream o=s.getOutputStream();
            DataInputStream in=new DataInputStream(new BufferedInputStream(s.getInputStream()));
            send(o,A_CNXN,0x01000001,256*1024,"host::\0".getBytes(StandardCharsets.UTF_8));
            StringBuilder out=new StringBuilder();
            boolean opened=false;
            while(true){
                byte[] hb=new byte[24]; in.readFully(hb);
                ByteBuffer h=ByteBuffer.wrap(hb).order(ByteOrder.LITTLE_ENDIAN);
                int cmd=h.getInt(),a0=h.getInt(),a1=h.getInt(),len=h.getInt();
                byte[] d=new byte[len]; in.readFully(d);
                if(cmd==A_CNXN&&!opened){
                    opened=true;
                    send(o,A_OPEN,1,0,("shell:"+command+"\0").getBytes(StandardCharsets.UTF_8));
                }else if(cmd==A_WRTE){
                    out.append(new String(d,StandardCharsets.UTF_8));
                    send(o,A_OKAY,1,a0,new byte[0]);
                    if(onRecording!=null && out.indexOf("recording /dev/input/")>=0){
                        onRecording.run();
                        onRecording=null;
                    }
                }else if(cmd==A_CLSE){
                    return out.toString().trim();
                }else if(cmd!=A_OKAY){
                    throw new IOException("adb replied 0x"+Integer.toHexString(cmd)+" (not authorised?)");
                }
            }
        }
    }
}
