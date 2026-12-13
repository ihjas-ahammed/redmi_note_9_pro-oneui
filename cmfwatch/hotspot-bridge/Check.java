package dev.local.hotspot;
import android.app.Instrumentation;
import android.os.*;
import android.net.Uri;
public class Check extends Instrumentation {
    void done(String text){
        Bundle b=new Bundle();
        b.putString("result",text);
        getTargetContext().getSharedPreferences("check",0).edit().putString("result",text).commit();
        finish(0,b);
    }
    @Override public void onCreate(Bundle args){
        if(!Redirect.matches(Uri.parse("tel:3")))throw new AssertionError();
        for(String s:new String[]{"tel:112","tel:123","tel:33","tel:+3","tel:*3%23","tel:03","sip:3","tel:3,1"})
            if(Redirect.matches(Uri.parse(s)))throw new AssertionError();
        if(!"yes".equals(args.getString("live"))){done("matches passed");return;}
        Hotspot.toggle(getTargetContext(),a->{
            if(!a.equals("Hotspot on")){done(a);return;}
            new Handler(Looper.getMainLooper()).postDelayed(()->Hotspot.toggle(getTargetContext(),b->done(a+" then "+b)),3500);
        });
    }
}
