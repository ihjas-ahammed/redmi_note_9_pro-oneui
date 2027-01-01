package dev.local.musebridge;

import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;

public class Pairing extends BroadcastReceiver {
    static final String NAME="CMF Watch Pro 2-9FDD";
    static final Handler timer=new Handler(Looper.getMainLooper());
    static String state="waiting";
    static long deadline;
    static Context app;
    static final Runnable attempt=Pairing::check;
    @Override public void onReceive(Context context,Intent intent){
        if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()))schedule(context);
    }
    static void schedule(Context context){
        app=context.getApplicationContext();
        deadline=SystemClock.elapsedRealtime()+240000;
        timer.removeCallbacks(attempt);
        timer.postDelayed(attempt,3500);
    }
    static void later(String reason){
        state=reason;
        if(SystemClock.elapsedRealtime()<deadline)timer.postDelayed(attempt,5000);
    }
    static void check(){
        try{
            if(app.checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0){state="permission missing";return;}
            BluetoothManager manager=app.getSystemService(BluetoothManager.class);
            BluetoothAdapter adapter=manager.getAdapter();
            if(adapter==null || !adapter.isEnabled()){later("waiting for Bluetooth");return;}
            SharedPreferences prefs=app.getSharedPreferences("watch",Context.MODE_PRIVATE);
            String addr=prefs.getString("target",null);
            int boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
            BluetoothDevice watch=null;
            for(BluetoothDevice d:manager.getConnectedDevices(BluetoothProfile.GATT)){
                if(addr!=null ? addr.equals(d.getAddress()) : NAME.equals(d.getName())){
                    watch=d;
                    break;
                }
            }
            if(watch==null){later("waiting for the watch");return;}
            if(addr==null)prefs.edit().putString("target",watch.getAddress()).apply();
            if(app.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()){later("waiting for unlock");return;}
            int bond=watch.getBondState();
            if(bond==BluetoothDevice.BOND_BONDED){
                state="paired";
                return;
            }
            if(bond==BluetoothDevice.BOND_BONDING){later("pairing");return;}
            if(boot<0 || prefs.getInt("unlockRequest",-2)==boot){
                state="waiting for user confirmation or manual pairing";
                return;
            }
            if(watch.createBond()){
                prefs.edit().putInt("unlockRequest",boot).apply();
                later("pairing requested");
            }else later("Bluetooth busy");
        }catch(SecurityException e){state="permission denied";}
         catch(IllegalStateException e){later("Bluetooth starting");}
    }
}
