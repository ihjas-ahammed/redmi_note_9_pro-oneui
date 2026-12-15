"""Exercise the actual Java callback filter with a simulated Telecom and deterministic clock."""
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parent.parent
stubs = {
'android.telecom.Call': '''
 public static final int STATE_CONNECTING=9, STATE_DIALING=1, STATE_ACTIVE=4, STATE_DISCONNECTING=10, STATE_DISCONNECTED=7;
 public static class Details {
    public static final int DIRECTION_OUTGOING=2, PROPERTY_NETWORK_IDENTIFIED_EMERGENCY_CALL=1,
        PROPERTY_EMERGENCY_CALLBACK_MODE=2, PROPERTY_SELF_MANAGED=4, PROPERTY_IS_EXTERNAL_CALL=8, PROPERTY_CONFERENCE=16;
    public int direction=2, state=9, properties;
    public long created = System.currentTimeMillis() - 200;
    public android.net.Uri handle;
    public int getCallDirection(){return direction;}
    public int getState(){return state;}
    public int getCallProperties(){return properties;}
    public long getCreationTimeMillis(){return created;}
    public android.net.Uri getHandle(){return handle;}
 }
 public static class Callback {
   public void onStateChanged(Call c,int state){}
   public void onDetailsChanged(Call c,Details d){}
 }
 public Callback callback;
 public Details details = new Details();
 public Call(String uri){details.handle = android.net.Uri.parse(uri);}
 public Details getDetails(){return details;}
 public void registerCallback(Callback c, android.os.Handler h){callback=c;}
 public void unregisterCallback(Callback c){if(c!=callback)throw new AssertionError(); callback=null;}
''',
'android.telecom.InCallService': '''
 public final android.content.ContentResolver resolver=new android.content.ContentResolver();
 public android.content.ContentResolver getContentResolver(){return resolver;}
 public android.telephony.TelephonyManager getSystemService(Class<?> cls){return new android.telephony.TelephonyManager();}
''',
'android.telephony.TelephonyManager': '''
 public boolean isEmergencyNumber(String s){return s.equals("112")||s.equals("911");}
''',
'android.content.ContentResolver': '''
 public volatile android.os.Bundle response;
 public volatile boolean fail;
 public android.os.Bundle call(android.net.Uri u,String m,String a,android.os.Bundle b){
    if(fail)throw new SecurityException();
    return response;
 }
''',
'android.net.Uri': '''
 java.net.URI uri;
 public static Uri parse(String s){Uri u=new Uri();u.uri=java.net.URI.create(s);return u;}
 public String getScheme(){return uri.getScheme();}
 public String getFragment(){return uri.getFragment();}
 public String getSchemeSpecificPart(){return uri.getSchemeSpecificPart();}
''',
'android.os.SystemClock': 'public static long elapsedRealtime(){return 100000;}',
'android.os.Looper': 'public static Looper getMainLooper(){return new Looper();}',
'android.os.Bundle': '''
 public String code;
 public long time;
 public Bundle(String s,long t){code=s;time=t;}
 public String getString(String s){return code;}
 public long getLong(String s){return time;}
''',
'android.os.Handler': '''
 public Handler(Looper l){}
 public static final java.util.concurrent.BlockingQueue<Runnable> queue = new java.util.concurrent.LinkedBlockingQueue<>();
 public static final java.util.List<Runnable> timers = new java.util.ArrayList<>(), retries = new java.util.ArrayList<>();
 public void post(Runnable r){queue.add(r);}
 public void postDelayed(Runnable r,int ms){(ms==1000 ? timers : retries).add(r);}
 public void removeCallbacks(Runnable r){timers.remove(r);}
 public static void drain() throws Exception {
   Runnable r = queue.poll(2,java.util.concurrent.TimeUnit.SECONDS);
   if (r==null)throw new AssertionError("No UI callback");
   r.run();
 }
''',
'android.util.Log': 'public static int w(String a,String b){return 0;}',
'com.android.incallui.InCallServiceImpl': '''
 public final java.util.List<android.telecom.Call> visible=new java.util.ArrayList<>();
 public void shortcutOriginalAdd(android.telecom.Call c){visible.add(c);}
'''
}
with tempfile.TemporaryDirectory() as work:
    files = []
    for name, methods in stubs.items():
        package, cls = name.rsplit('.', 1)
        path = Path(work) / (cls + '.java')
        parent = ' extends android.telecom.InCallService' if cls == 'InCallServiceImpl' else ''
        path.write_text('package '+package+'; public class '+cls+parent+' {'+methods+'}')
        files.append(path)
    subprocess.run(['javac', '--release', '11', '-d', work, *files, *root.glob('gate/*.java'), root/'tests/GateTest.java'], check=True)
    subprocess.run(['java', '-ea', '-cp', work, 'GateTest'], check=True, timeout=12)
