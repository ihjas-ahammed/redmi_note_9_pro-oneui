package dev.local.musebridge;
import android.app.*;
import android.bluetooth.BluetoothDevice;
import android.os.*;
import android.content.*;
import android.widget.TextView;
import android.view.Gravity;

public class Trigger extends Activity {
    boolean requested, end;
    @Override protected void onCreate(Bundle bundle){
        super.onCreate(bundle);
        if (!Intent.ACTION_VOICE_COMMAND.equals(getIntent().getAction()) || !fromWatch()) {finish(); return;}
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        if(Click.micActive() || android.provider.Settings.Global.getInt(getContentResolver(),"watch_mic_mode",0)==1){
            Click.micToggle();
            finish();
            return;
        }
        end=Click.wantsEnd();
        TextView label=new TextView(this);
        label.setText(end ? "Unlock to end the Muse call" : "Unlock to start a Muse voice call");
        label.setGravity(Gravity.CENTER);
        label.setTextSize(20);
        setContentView(label);
        label.postDelayed(()->{if(!isFinishing()) finish();},30000);
    }
    /**
     * Bluetooth says which headset asked. Only the watch may start or end anything: earbuds send the same request by
     * accident. Without a device it came from adb, as Tap Macros does it.
     */
    private boolean fromWatch(){
        BluetoothDevice d=getIntent().getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if(d==null)return true;
        String name=null;
        try{name=d.getName();}catch(SecurityException ignored){}
        boolean watch=String.valueOf(name).startsWith("CMF Watch Pro 2")
            || d.getAddress().equals(getSharedPreferences("watch",MODE_PRIVATE).getString("target",null));
        if(!watch)android.util.Log.w("MuseWatch","Ignored: not the watch");
        return watch;
    }
    @Override protected void onResume(){
        super.onResume();
        if(requested || isFinishing())return;
        requested=true;
        KeyguardManager km=getSystemService(KeyguardManager.class);
        if(!km.isKeyguardLocked()){openMuse();return;}
        km.requestDismissKeyguard(this,new KeyguardManager.KeyguardDismissCallback(){
            public void onDismissSucceeded(){openMuse();}
            public void onDismissCancelled(){finish();}
            public void onDismissError(){finish();}
        });
    }
    void openMuse(){
        if(isFinishing()||isDestroyed())return;
        Intent i=getPackageManager().getLaunchIntentForPackage(Click.MUSE);
        if(i!=null){
            startActivity(i);
            Click.toggle(end);
        }
        finish();
    }
}
