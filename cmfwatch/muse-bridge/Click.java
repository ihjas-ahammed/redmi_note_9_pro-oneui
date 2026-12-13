package dev.local.musebridge;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import android.os.*;
import android.media.*;
import android.bluetooth.*;
import android.app.KeyguardManager;
import android.util.Log;

public class Click extends AccessibilityService {
    static final String MUSE="com.facebook.aura";
    static Click service;
    final Handler handler=new Handler(Looper.getMainLooper());
    long until, endUntil;
    boolean ownsCall;
    static boolean wantsEnd(){return service!=null && (service.ownsCall || service.until!=0 || service.mic);}
    static void toggle(boolean end){
        if(service==null)return;
        if(end){
            if(!service.ownsCall){
                if(service.until!=0)service.onInterrupt();
                return;
            }
            if(service.endUntil!=0)return;
            service.endUntil=SystemClock.elapsedRealtime()+7500;
            service.handler.postDelayed(service::pollEnd,200);
        }else if(!wantsEnd() && service.audio.getMode()==AudioManager.MODE_NORMAL){
            arm();
        }
    }
    void pollEnd(){
        if(!ownsCall || endUntil<=SystemClock.elapsedRealtime()
           || getSystemService(KeyguardManager.class).isDeviceLocked()){
            endUntil=0;
            return;
        }
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root!=null && MUSE.equals(String.valueOf(root.getPackageName()))){
            AccessibilityNodeInfo button=find(root,0,true);
            if(button!=null && button.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                endUntil=0;
                report("End call clicked");
                return;
            }
        }
        handler.postDelayed(this::pollEnd,200);
    }
    // Mic mode: hold the watch's headset voice route open (no Muse, no call) so any app can record from it.
    boolean mic, micSeen;
    static boolean micActive(){return service!=null && service.mic;}
    static void micToggle(){
        if(service==null)return;
        if(service.mic){service.micStop();return;}
        service.micStart();
    }
    void micStart(){
        onInterrupt();
        if(audio.getMode()!=AudioManager.MODE_NORMAL){report("mic: busy, mode="+audio.getMode());return;}
        if(watch()==null){report("mic: no watch SCO device");return;}
        mic=true; micSeen=false; started=SystemClock.elapsedRealtime();
        prepareVoice();
        requested=true;
        audio.setMode(AudioManager.MODE_IN_COMMUNICATION);
        report("mic on");
        handler.postDelayed(this::micPoll,1000);
    }
    void micStop(){
        report("mic off");
        release();
    }
    void micPoll(){
        if(!mic)return;
        long elapsed=SystemClock.elapsedRealtime()-started;
        boolean up=false;
        try{ up=headset!=null && voice!=null && headset.isAudioConnected(voice); }catch(SecurityException ignored){}
        if(up)micSeen=true;
        if(elapsed>3600000 || (voice!=null && !up && (micSeen || elapsed>10000))){micStop();return;}
        if(up && !routed()){
            AudioDeviceInfo d=watch();
            if(d!=null)audio.setCommunicationDevice(d);
        }
        handler.postDelayed(this::micPoll,1000);
    }
    BluetoothHeadset headset;
    BluetoothDevice voice;
    String status="idle";
    BluetoothAdapter adapter;
    boolean pending;
    final BluetoothProfile.ServiceListener listener=new BluetoothProfile.ServiceListener(){
        public void onServiceConnected(int profile,BluetoothProfile proxy){
            headset=(BluetoothHeadset)proxy;
            if(pending)startVoice();
        }
        public void onServiceDisconnected(int profile){headset=null;voice=null;}
    };
    void startVoice(){
        pending=false;
        try{
            for(BluetoothDevice d:headset.getConnectedDevices()){
                if(!String.valueOf(d.getName()).startsWith("CMF Watch Pro 2"))continue;
                if(headset.isAudioConnected(d)){status="already active";return;}
                boolean ok=headset.startVoiceRecognition(d);
                if(ok)voice=d;
                status="voice request="+ok;
                return;
            }
            status="watch unavailable";
        }catch(SecurityException e){status="permission denied";}
    }
    void prepareVoice(){
        if(checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0)return;
        if(headset!=null){startVoice();return;}
        adapter=getSystemService(BluetoothManager.class).getAdapter();
        pending=true;
        adapter.getProfileProxy(this,listener,BluetoothProfile.HEADSET);
    }
    AudioManager audio;
    String last="ready";
    private void report(String msg){last=msg;Log.i("MuseWatch",msg);}
    @Override protected void dump(java.io.FileDescriptor fd,java.io.PrintWriter w,String[] args){
        w.println("pairing="+Pairing.state);
        w.println("ownsCall="+ownsCall+" ending="+(endUntil!=0)+" "+status+" "+last+" mode="+audio.getMode()+" routed="+routed()+" requested="+requested);
        for(AudioDeviceInfo d:audio.getAvailableCommunicationDevices())w.println("type="+d.getType()+" CMF="+String.valueOf(d.getProductName()).startsWith("CMF Watch Pro 2"));
    }
    boolean requested, inCall;
    long waitUntil, started;
    public void onServiceConnected(){
        service=this;
        Pairing.schedule(this);
        audio=getSystemService(AudioManager.class);
        watch();
    }
    AudioDeviceInfo watch(){
        for(AudioDeviceInfo d:audio.getAvailableCommunicationDevices()){
            if(d.getType()!=AudioDeviceInfo.TYPE_BLUETOOTH_SCO)continue;
            boolean cmf=String.valueOf(d.getProductName()).startsWith("CMF Watch Pro 2");
            report("SCO device present, CMF="+cmf);
            if(cmf)return d;
        }
        report("No matching SCO device");
        return null;
    }
    void release(){
        if(mic){mic=false;audio.setMode(AudioManager.MODE_NORMAL);}
        ownsCall=false;
        until=endUntil=0;
        handler.removeCallbacksAndMessages(null);
        pending=false;
        if(voice!=null && headset!=null){
            try{headset.stopVoiceRecognition(voice);}catch(SecurityException ignored){}
        }
        voice=null;
        if(requested)audio.clearCommunicationDevice();
        requested=false;
        inCall=false;
    }
    boolean routed(){
        AudioDeviceInfo current=audio.getCommunicationDevice();
        return current!=null && current.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            && String.valueOf(current.getProductName()).startsWith("CMF Watch Pro 2");
    }
    void monitor(){
        long elapsed=SystemClock.elapsedRealtime()-started;
        int mode=audio.getMode();
        if(mode==AudioManager.MODE_IN_COMMUNICATION)inCall=true;
        if(mode==AudioManager.MODE_IN_CALL || (inCall && mode==AudioManager.MODE_NORMAL)
           || (!inCall && elapsed>12000) || elapsed>3600000){release();return;}
        if(elapsed<6000){
            report("Call mode="+mode+" watch selected="+routed());
            if(requested && !routed() && elapsed>1300 && elapsed<2400){
                AudioDeviceInfo device=watch();
                if(device!=null)audio.setCommunicationDevice(device);
            }
        }
        handler.postDelayed(this::monitor,1000);
    }
    public void onDestroy(){onInterrupt();if(headset!=null)adapter.closeProfileProxy(BluetoothProfile.HEADSET,headset);service=null;super.onDestroy();}
    public void onInterrupt(){until=0;handler.removeCallbacksAndMessages(null);release();}
    static void arm(){
        if(service==null)return;
        service.onInterrupt();
        service.until=SystemClock.elapsedRealtime()+7500;
        service.waitUntil=SystemClock.elapsedRealtime()+2800;
        AudioDeviceInfo device=service.watch();
        if(device!=null && service.audio.getMode()==AudioManager.MODE_NORMAL){
            service.prepareVoice();
            service.requested=true;
            service.report("Watch route requested="+service.requested);
        }
        service.handler.postDelayed(service::poll,350);
    }
    public void onAccessibilityEvent(AccessibilityEvent event){}
    void poll(){
        if(until<=SystemClock.elapsedRealtime()||getSystemService(KeyguardManager.class).isDeviceLocked()){release();return;}
        if(requested && !routed() && SystemClock.elapsedRealtime()<waitUntil && (voice!=null || pending)){
            handler.postDelayed(this::poll,150);
            return;
        }
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root!=null&&MUSE.equals(String.valueOf(root.getPackageName()))){
            AccessibilityNodeInfo button=find(root,0,false);
            if(button!=null){
                until=0;
                boolean clicked=button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                report("Call button action accepted="+clicked);
                if(clicked){
                    ownsCall=true;
                    started=SystemClock.elapsedRealtime();
                    handler.postDelayed(this::monitor,1000);
                }else release();
                return;
            }
        }
        handler.postDelayed(this::poll,250);
    }
    AccessibilityNodeInfo find(AccessibilityNodeInfo n,int depth,boolean end){
        if(n==null||depth>45)return null;
        if(n.isVisibleToUser()&&n.isEnabled()&&n.isClickable()&&
          (end ? "hatch-voice-end-call-button".equals(n.getViewIdResourceName()) :
           "hatch-voice-call-button".equals(n.getViewIdResourceName())||
           "Start voice call".equals(String.valueOf(n.getContentDescription()))))return n;
        for(int i=0;i<n.getChildCount();i++){
            AccessibilityNodeInfo child=find(n.getChild(i),depth+1,end);
            if(child!=null)return child;
        }
        return null;
    }
}
