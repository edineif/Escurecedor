package br.edinei.escurecedor;

import android.content.*;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (DimService.prefs(c).getBoolean("boot", false) && Settings.canDrawOverlays(c))
            DimService.start(c, null);
    }
}
