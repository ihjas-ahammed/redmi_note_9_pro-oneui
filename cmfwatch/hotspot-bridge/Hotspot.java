package dev.local.hotspot;

import android.content.Context;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import java.util.Set;
import java.util.function.Consumer;

final class Hotspot implements TetheringManager.TetheringEventCallback {
    static boolean skipWriteCheck;
    private static Hotspot active;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final TetheringManager tm;
    private final Consumer<String> result;
    private Boolean target;
    private boolean registered;
    private Hotspot(Context c,Consumer<String> result){
        tm=c.getSystemService(TetheringManager.class);
        this.result=result;
    }
    static void toggle(Context c,Consumer<String> result){
        android.util.Log.w("Hotspot123","toggle called, canWrite="+Settings.System.canWrite(c)+" active="+(active!=null));
        if(active!=null)return;
        if(!skipWriteCheck&&!Settings.System.canWrite(c)){result.accept("Allow Hotspot 123 to modify system settings");return;}
        active=new Hotspot(c,result);
        active.begin();
    }
    private void begin(){
        try{
            handler.postDelayed(()->finish("Hotspot change timed out"),15000);
            tm.registerTetheringEventCallback(handler::post,this);
            registered=true;
        }catch(RuntimeException e){finish("Hotspot unavailable: "+e.getClass().getSimpleName());}
    }
    public void onTetheredInterfacesChanged(Set<TetheringInterface> interfaces){
        if(active!=this)return;
        boolean on=false;
        for(TetheringInterface iface:interfaces)if(iface.getType()==TetheringManager.TETHERING_WIFI)on=true;
        if(target!=null){
            if(target==on)finish(on?"Hotspot on":"Hotspot off");
            return;
        }
        target=!on;
        android.util.Log.w("Hotspot123","current on="+on+", toggling");
        try{
            TetheringManager.TetheringRequest req=new TetheringManager.TetheringRequest.Builder(TetheringManager.TETHERING_WIFI).build();
            if(on)tm.stopTethering(req,handler::post,new TetheringManager.StopTetheringCallback(){
                public void onStopTetheringFailed(int code){finish("Hotspot stop failed "+code);}
            });
            else tm.startTethering(req,handler::post,new TetheringManager.StartTetheringCallback(){
                public void onTetheringFailed(int code){finish("Hotspot start failed "+code);}
            });
        }catch(RuntimeException e){android.util.Log.e("Hotspot123","fail",e);finish("Hotspot unavailable: "+e.getClass().getSimpleName());}
    }
    private void finish(String msg){
        if(active!=this)return;
        active=null;
        if(registered)tm.unregisterTetheringEventCallback(this);
        handler.removeCallbacksAndMessages(null);
        android.util.Log.w("Hotspot123",msg);
        result.accept(msg);
    }
}
