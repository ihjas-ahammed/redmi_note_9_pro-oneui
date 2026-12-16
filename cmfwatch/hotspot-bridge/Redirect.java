package dev.local.hotspot;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.telecom.*;
import android.util.Log;
import android.widget.Toast;

public class Redirect extends CallRedirectionService {
    static boolean matches(Uri number){
        return number!=null && "tel:3".equals(number.toString());
    }
    private static String toggle(String key,String name,String on,String off){
        return "if [ \"$(settings get global "+key+")\" = 1 ]; then "+off+"; echo "+name+" off; else "+on+"; echo "+name+" on; fi";
    }
    /** Shell command for a dialled number, or null if it is not ours. */
    static String commandFor(Uri number,String apk){
        String n=number==null?"":number.toString();
        switch(n){
            case "tel:3": return "CLASSPATH="+apk+" app_process /system/bin dev.local.hotspot.Shell";
            case "tel:4": return toggle("mobile_data","Mobile data","svc data enable","svc data disable");
            case "tel:6": return toggle("watch_mic_mode","Mic mode","settings put global watch_mic_mode 1","settings put global watch_mic_mode 0");
            case "tel:5": return toggle("wifi_on","Wi-Fi","svc wifi enable","svc wifi disable");
            default: return null;
        }
    }
    /** Digits of a short dialled number that may be a Tap Macros dial code, or null. */
    static String macroCode(Uri number){
        if(number==null||!"tel".equals(number.getScheme()))return null;
        String d=number.getSchemeSpecificPart();
        // 1-8 digits: macros and 00; 00 followed by up to 40 more digits: a quick reply typed on the keypad
        return d!=null&&(d.matches("[0-9]{1,8}")||d.matches("00[0-9]{1,40}"))?d:null;
    }
    static final String MACROS="/data/data/dev.local.macros/files/macros";
    /** Name of the macro whose dial code is {code} (empty output if none). */
    static String lookup(String code){
        // One grep process for all scripts, even on a cold watch dial.
        return "f=$(grep -l -x 'number="+code+"' "+MACROS+"/*.meta 2>/dev/null | head -n 1); "
            +"[ -n \"$f\" ] && basename \"$f\" .meta";
    }
    static String runMacro(String name){
        return "CLASSPATH=$(pm path dev.local.macros | cut -d: -f2) app_process /system/bin dev.local.macros.Root run '"+name+"' 0 defer";
    }
    /** Phone-keypad typing: press a key once for its first letter, twice for the second... 0 ends a letter, 00 is a space. */
    static final String[] KEYS={"abcd","efg","hij","klm","nop","qrs","tuv","wxy","z"};
    static String decode(String digits){
        StringBuilder out=new StringBuilder();
        int key=0,count=0,zeros=0;
        for(int i=0;i<=digits.length();i++){
            char ch=i<digits.length()?digits.charAt(i):'0';
            int d=ch-'0';
            if(d>=1&&d<=9){
                if(d==key){ count++; }
                else { if(key!=0) out.append(KEYS[key-1].charAt((count-1)%KEYS[key-1].length())); key=d; count=1; }
                zeros=0;
            } else {
                if(key!=0){ out.append(KEYS[key-1].charAt((count-1)%KEYS[key-1].length())); key=0; count=0; }
                zeros++;
                if(zeros==2&&out.length()>0&&out.charAt(out.length()-1)!=' '&&i<digits.length()) out.append(' ');
            }
        }
        return out.toString().trim();
    }

    /** Next set of quick replies; {word} (letters and spaces only) becomes the first reply of that set. */
    static final String PHRASES="/data/data/dev.local.macros/files/phrases.txt";
    static String switchReplies(String word){
        if(word!=null) word=word.replace("'","'\\''");
        return "D=/data/data/dev.recmf.debug/files; [ -f $D/qr_set ] || { echo 'Quick replies: open reCMF once first'; exit 0; }; "
       +"N=$(grep -c . $D/quick_replies.txt); T=$(( (N+9)/10 )); [ $T -lt 1 ] && T=1; S=$(cat $D/qr_set); S=$(( (S+1) % T )); "
       +(word==null?"echo -n > $D/qr_first; ":"echo '"+word+"' > $D/qr_first; ")
       +"echo $S > $D/qr_set; echo \"Quick replies: set $((S+1)) of $T"+(word==null?"":" + your phrase")+"\"";
    }

    @Override public void onPlaceCall(Uri handle,PhoneAccountHandle account,boolean interactive){
        final long received = android.os.SystemClock.elapsedRealtime();
        final Context c=getApplicationContext();
        final String cmd=commandFor(handle,c.getApplicationInfo().sourceDir);
        final String dialled=cmd==null?macroCode(handle):null;
        if (cmd != null) ShortcutStatus.accepted(handle.getSchemeSpecificPart(), received);
        else if (dialled != null && (dialled.equals("1") || dialled.startsWith("00")))
            ShortcutStatus.accepted(dialled, received);
        // Screen off before the dial: keep it dark (Dark.java). Tap Macros codes may need the UI.
        final boolean ui=dialled!=null&&!"1".equals(dialled)&&!dialled.startsWith("00");
        final Dark.Session dark=(cmd!=null||dialled!=null)?Dark.begin(c,ui):null;
        if(cmd==null){
            final String code=dialled;
            if(code==null){placeCallUnmodified();return;}
            if("1".equals(code)){
                // The watch owns this HFP link until hang-up or cancellation.
                new Thread(()->{
                    String result;
                    try { result=Music.run(c); }
                    catch(Exception e){ result="Music failed: "+e; }
                    final String msg=result;
                    Log.w("Hotspot123",msg);
                    cancelCall(); if(dark!=null) dark.release();
                    new Handler(Looper.getMainLooper()).post(()->Toast.makeText(c,msg,Toast.LENGTH_LONG).show());
                }).start();
                return;
            }
            if(code.startsWith("000")&&code.length()>3){
                // saved phrase from Tap Macros: 000 + its code becomes the first reply of the next set
                final String pc=code.substring(3);
                new Thread(()->{
                    String msg;
                    try{
                        String ph=AdbShell.run("[ -f "+PHRASES+" ] && grep -m1 '^"+pc+"=' "+PHRASES+" 2>/dev/null | cut -d= -f2-",8000).trim();
                        msg=ph.isEmpty()?"Quick replies: no saved phrase "+pc:AdbShell.run(switchReplies(ph),8000).trim();
                    }catch(Exception e){ msg="Quick replies: "+e; }
                    Log.w("Hotspot123",msg);
                    if(msg.startsWith("Quick replies: set")) Chime.ok(c); else Chime.fail(c);   // while the call is still held: the watch audio link is up
                    cancelCall(); if(dark!=null) dark.release();
                    final String m=msg;
                    new Handler(Looper.getMainLooper()).post(()->Toast.makeText(c,m,Toast.LENGTH_LONG).show());
                }).start();
                return;
            }
            if(code.startsWith("00")){
                // next set of watch quick replies (00), optionally with a typed first reply (00 + keypad digits)
                final String word=code.length()>2?decode(code.substring(2)):null;
                if(code.length()>2&&(word==null||word.isEmpty()||word.length()>60||!word.matches("[a-z ]+"))){
                    new Thread(()->{ Chime.fail(c); cancelCall(); if(dark!=null) dark.release(); }).start();
                    new Handler(Looper.getMainLooper()).post(()->Toast.makeText(c,"Quick replies: could not read that word",Toast.LENGTH_LONG).show());
                    return;
                }
                new Thread(()->{
                    String msg;
                    try{ msg=AdbShell.run(switchReplies(word),8000).trim(); }catch(Exception e){ msg="Quick replies: "+e; }
                    Log.w("Hotspot123",msg);
                    if(msg.startsWith("Quick replies: set")) Chime.ok(c); else Chime.fail(c);   // while the call is still held: the watch audio link is up
                    cancelCall(); if(dark!=null) dark.release();
                    final String m=msg;
                    new Handler(Looper.getMainLooper()).post(()->Toast.makeText(c,m,Toast.LENGTH_LONG).show());
                }).start();
                return;
            }
            // A Tap Macros dial code? The call is held while the macro runs, then ended, so it never really dials.
            new Thread(()->{
                String name="",msg;
                try{ name=AdbShell.run(lookup(code),8000).trim().replaceAll("[^A-Za-z0-9_-]",""); }catch(Exception e){ Log.w("Hotspot123","lookup failed: "+e); }
                if(name.isEmpty()){ if(dark!=null) dark.abort(); new Handler(Looper.getMainLooper()).post(this::placeCallUnmodified); return; }
                ShortcutStatus.accepted(code, received);
                try{ msg=AdbShell.run(runMacro(name),300000); }
                catch(Exception e){ msg="Macro failed: "+e; }
                Log.w("Hotspot123","macro "+name+": "+msg);
                cancelCall();
                if (msg.contains("Watch Recorder connected")) {
                    if (dark != null) dark.recordedInBackground();
                    return; // The recorder notification owns feedback. No toast over the current app.
                }
                if(dark!=null) dark.release();
                // The notification owns capture. Keep Dark watching for the
                // helper's WhatsApp wake after hang-up, without a connection toast.
                if (msg.contains("Miles recording connected")) return;
                if(msg.contains("screenoff-pending")){
                    // ending the call wakes the screen; sleep it afterwards
                    try{ Thread.sleep(500); AdbShell.run("input keyevent KEYCODE_SLEEP"); }catch(Exception e){ Log.w("Hotspot123","screen off failed: "+e); }
                }
                final String m=msg;
                new Handler(Looper.getMainLooper()).post(()->Toast.makeText(c,m,Toast.LENGTH_SHORT).show());
            }).start();
            return;
        }
        new Thread(()->{
            String msg;
            try{ msg=AdbShell.run(cmd); }
            catch(Exception e){ msg="Hotspot failed: "+e; }
            Log.w("Hotspot123","result: "+msg);
            cancelCall(); if(dark!=null) dark.release();
            final String m=msg;
            new Handler(Looper.getMainLooper()).post(()->Toast.makeText(c,m,Toast.LENGTH_SHORT).show());
        }).start();
    }
}
