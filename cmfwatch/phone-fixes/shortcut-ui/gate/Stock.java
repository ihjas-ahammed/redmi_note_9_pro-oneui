package dev.local.callui;

import android.telecom.Call;
import android.telecom.InCallService;
import com.android.incallui.InCallServiceImpl;

final class Stock {
    static void add(InCallService service, Call call) {
        ((InCallServiceImpl) service).shortcutOriginalAdd(call);
    }
}
