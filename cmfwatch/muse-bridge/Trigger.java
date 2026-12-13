package dev.local.musebridge;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.TextView;
import android.view.Gravity;

public class Trigger extends Activity {
    boolean requested, end;
    @Override protected void onCreate(Bundle bundle){
        super.onCreate(bundle);
        if (!Intent.ACTION_VOICE_COMMAND.equals(getIntent().getAction())) {finish(); return;}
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
