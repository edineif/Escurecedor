package br.edinei.escurecedor;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private boolean running;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = DimService.prefs(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        TextView label = new TextView(this);
        label.setTextSize(20);
        SeekBar bar = new SeekBar(this);
        bar.setMax(80);
        bar.setProgress(prefs.getInt("level", 40));
        label.setText("Escurecimento: " + bar.getProgress() + "%");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                prefs.edit().putInt("level", v).apply();
                label.setText("Escurecimento: " + v + "%");
                if (running) DimService.start(MainActivity.this, null);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(label);
        root.addView(bar);

        Button on = new Button(this);
        on.setText("Ligar");
        on.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) { askPermission(); return; }
            running = true;
            DimService.start(this, null);
        });
        Button off = new Button(this);
        off.setText("Desligar");
        off.setOnClickListener(v -> {
            running = false;
            stopService(new Intent(this, DimService.class));
        });
        root.addView(on);
        root.addView(off);
        root.addView(check("Botão flutuante (liga/desliga)", "button"));
        root.addView(check("Iniciar junto com a central", "boot"));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    }

    private CheckBox check(String text, String key) {
        CheckBox c = new CheckBox(this);
        c.setText(text);
        c.setChecked(prefs.getBoolean(key, false));
        c.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean(key, on).apply();
            if (running) DimService.start(this, null);
        });
        return c;
    }

    private void askPermission() {
        Toast.makeText(this, "Permita \"sobrepor a outros apps\" e toque em Ligar de novo",
                Toast.LENGTH_LONG).show();
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            Toast.makeText(this, "Abra as configurações da central e libere a sobreposição",
                    Toast.LENGTH_LONG).show();
        }
    }
}
