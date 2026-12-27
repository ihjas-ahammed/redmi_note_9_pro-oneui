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
    // With earbuds on, Android switches to the headset that was pressed, and the watch's route comes about 0.5 s later.
    static final long ROUTE_WAIT=2500;
    long routeUntil;
    static boolean micActive(){return service!=null && service.mic;}
    static void micToggle(){
        if(service==null)return;
        if(service.mic){service.micStop();return;}
        service.micStart();
    }
    void micStart(){
        onInterrupt();
        if(audio.getMode()!=AudioManager.MODE_NORMAL){report("mic: busy, mode="+audio.getMode());return;}
        mic=true; micSeen=false; earsBefore=headphones();
        routeUntil=SystemClock.elapsedRealtime()+ROUTE_WAIT;
        micOpen();
    }
    void micOpen(){
        if(!mic)return;
        if(watch()==null){
            if(SystemClock.elapsedRealtime()<routeUntil){handler.postDelayed(this::micOpen,100);return;}
            mic=false;
            report("mic: no watch SCO device");
            return;
        }
        started=idleSince=SystemClock.elapsedRealtime();
        prepareVoice();
        requested=true;
        audio.setMode(AudioManager.MODE_IN_COMMUNICATION);
        report("mic on");
        handler.postDelayed(this::micPoll,300);
    }
    void micStop(){
        report("mic off");
        quietPhone();
        release();
    }
    // Music that was on the watch must not go on out loud on the phone. With earbuds it goes on there.
    void quietPhone(){
        if(!audio.isMusicActive() || headphones())return;
        for(int a:new int[]{android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.ACTION_UP})
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(a,android.view.KeyEvent.KEYCODE_MEDIA_PAUSE));
    }
    // The watch keeps an incoming call to itself until its assistant has ended ("hfp resume incoming"), so the link goes as
    // soon as the phone rings. Players pause by themselves for a call and go on afterwards, which must not happen out loud.
    boolean call;
    static boolean calling(int mode){return mode==AudioManager.MODE_RINGTONE || mode==AudioManager.MODE_IN_CALL;}
    final AudioManager.OnModeChangedListener modes=m->{if(mic || call)checkCall();};
    boolean checkCall(){
        if(calling(audio.getMode())){
            if(mic){report("mic off for a call");release();}
            call=true;
            return true;
        }
        if(!call)return false;
        call=false;
        for(long t=100;t<=3100;t+=300)handler.postDelayed(this::quietPhone,t);
        return true;
    }
    boolean headphones(){
        for(AudioDeviceInfo d:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
            int t=d.getType();
            if(t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                || t==AudioDeviceInfo.TYPE_WIRED_HEADSET || t==AudioDeviceInfo.TYPE_USB_HEADSET)return true;
        }
        return false;
    }
    // Android takes the call mode away after 6 s without call sound, and with it media leaves the watch. Silence keeps it.
    AudioTrack silence;
    boolean earsBefore; // Assistant pressed although they were in: then you want the watch
    void keepMode(){
        if(silence!=null)return;
        silence=new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).build())
            .setAudioFormat(new AudioFormat.Builder().setSampleRate(16000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(32000).build();
        silence.write(new short[16000],0,16000);
        silence.setLoopPoints(0,16000,-1);
        silence.play();
    }
    // Once the mode that wanted the microphone is over (watch_mic_mode 0), the link stays only for music or a recording.
    long idleSince;
    boolean recording(){
        for(AudioRecordingConfiguration r:audio.getActiveRecordingConfigurations())
            if(r.getClientAudioSource()!=1999)return true; // 1999: waiting for "Hey Google", which never ends
        return false;
    }
    boolean needed(long now){
        if(android.provider.Settings.Global.getInt(getContentResolver(),"watch_mic_mode",0)==1 || audio.isMusicActive()
            || recording())idleSince=now;
        return now-idleSince<6000;
    }
    void micPoll(){
        if(!mic)return;
        if(checkCall())return;
        long elapsed=SystemClock.elapsedRealtime()-started;
        boolean up=false;
        try{ up=headset!=null && voice!=null && headset.isAudioConnected(voice); }catch(SecurityException ignored){}
        if(up)micSeen=true;
        if(!earsBefore && headphones()){report("mic off, earbuds are in");release();return;} // they come before the watch
        if(!needed(SystemClock.elapsedRealtime())){micStop();return;}
        if(elapsed>3600000 || (voice!=null && !up && (micSeen || elapsed>10000))){micStop();return;}
        if(up && !routed()){
            AudioDeviceInfo d=watch();
            if(d!=null)audio.setCommunicationDevice(d);
        }
        if(up && routed())keepMode();
        if(audio.getMode()==AudioManager.MODE_NORMAL)audio.setMode(AudioManager.MODE_IN_COMMUNICATION);
        handler.postDelayed(this::micPoll,routed()?1000:200);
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
        audio.addOnModeChangedListener(getMainExecutor(),modes);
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
        if(silence!=null){silence.release();silence=null;}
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
    public void onDestroy(){onInterrupt();audio.removeOnModeChangedListener(modes);if(headset!=null)adapter.closeProfileProxy(BluetoothProfile.HEADSET,headset);service=null;super.onDestroy();}
    public void onInterrupt(){until=0;handler.removeCallbacksAndMessages(null);release();}
    static void arm(){
        if(service==null)return;
        service.onInterrupt();
        service.until=SystemClock.elapsedRealtime()+7500;
        service.waitUntil=SystemClock.elapsedRealtime()+2800;
        service.routeUntil=SystemClock.elapsedRealtime()+ROUTE_WAIT;
        service.askRoute();
        service.handler.postDelayed(service::poll,350);
    }
    void askRoute(){
        if(requested || watch()==null || audio.getMode()!=AudioManager.MODE_NORMAL)return;
        waitUntil=SystemClock.elapsedRealtime()+2800;
        prepareVoice();
        requested=true;
        report("Watch route requested");
    }
    public void onAccessibilityEvent(AccessibilityEvent event){}
    void poll(){
        if(until<=SystemClock.elapsedRealtime()||getSystemService(KeyguardManager.class).isDeviceLocked()){release();return;}
        if(!requested && SystemClock.elapsedRealtime()<routeUntil){
            askRoute();
            handler.postDelayed(this::poll,150);
            return;
        }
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
