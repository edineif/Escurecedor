package br.edinei.escurecedor;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.Button;

public class DimService extends Service {
    static final String TOGGLE = "toggle", STOP = "stop";
    private WindowManager wm;
    private View shade;
    private Button button;
    private boolean dimmed = true;

    static void start(Context c, String action) {
        Intent i = new Intent(c, DimService.class).setAction(action);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("p", MODE_PRIVATE);
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(1, notification());
        String action = i == null ? null : i.getAction();
        if (STOP.equals(action) || !Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        dimmed = !TOGGLE.equals(action) || !dimmed;
        update();
        return START_STICKY;
    }

    private WindowManager.LayoutParams params(int w, int h, int flags) {
        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        return new WindowManager.LayoutParams(w, h, type, flags, PixelFormat.TRANSLUCENT);
    }

    private void update() {
        if (shade == null) {
            shade = new View(this);
            shade.setBackgroundColor(Color.BLACK);
            wm.addView(shade, shadeParams());
        } else {
            wm.updateViewLayout(shade, shadeParams());
        }

        boolean wantButton = prefs(this).getBoolean("button", false);
        if (wantButton && button == null) {
            button = new Button(this);
            button.setText("\u2600");
            button.setAlpha(0.6f);
            button.setOnClickListener(v -> { dimmed = !dimmed; update(); });
            WindowManager.LayoutParams p = params(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
            p.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
            wm.addView(button, p);
        } else if (!wantButton && button != null) {
            wm.removeView(button);
            button = null;
        }
    }

    private WindowManager.LayoutParams shadeParams() {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        int size = Math.max(m.widthPixels, m.heightPixels) + 400;
        WindowManager.LayoutParams p = params(size, size,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        // Android 12+ bloqueia o toque se a opacidade passar de 0.8
        int level = Math.min(80, prefs(this).getInt("level", 40));
        p.alpha = dimmed ? level / 100f : 0f;
        return p;
    }

    private Notification notification() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("dim", "Escurecedor",
                    NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
            b = new Notification.Builder(this, "dim");
        } else {
            b = new Notification.Builder(this);
        }
        return b.setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Escurecedor ativo")
                .setContentText("Toque para ajustar")
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .addAction(action("Ligar/desligar", TOGGLE, 1))
                .addAction(action("Fechar", STOP, 2))
                .build();
    }

    private Notification.Action action(String title, String name, int code) {
        PendingIntent pi = PendingIntent.getService(this, code,
                new Intent(this, DimService.class).setAction(name),
                PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, title, pi).build();
    }

    @Override public void onDestroy() {
        if (shade != null) wm.removeView(shade);
        if (button != null) wm.removeView(button);
        shade = null;
        button = null;
    }
}
