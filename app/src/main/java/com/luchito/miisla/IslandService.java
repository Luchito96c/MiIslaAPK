package com.luchito.miisla;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class IslandService extends Service {
    private WindowManager wm;
    private LinearLayout isla;
    private TextView icono, titulo, subtitulo;
    private WindowManager.LayoutParams params;
    private SharedPreferences p;
    private boolean expandida = false;
    private String demoTitulo = "", demoSub = "", demoIcono = "●";
    private int demoColor = Color.WHITE;

    private final BroadcastReceiver bateria = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int estado = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean cargando = estado == BatteryManager.BATTERY_STATUS_CHARGING;
            if (p.getBoolean("power_battery", true) && demoTitulo.isEmpty()) {
                titulo.setText(cargando ? "Cargando" : hora());
                subtitulo.setText(nivel + "%");
                icono.setText(cargando ? "⚡" : "●");
                icono.setTextColor(cargando ? Color.GREEN : Color.WHITE);
            }
        }
    };

    private String hora() {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
    }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate() {
        super.onCreate();
        p = getSharedPreferences("isla", MODE_PRIVATE);
        crearNotificacion();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        isla = new LinearLayout(this);
        isla.setOrientation(LinearLayout.HORIZONTAL);
        isla.setGravity(Gravity.CENTER_VERTICAL);
        isla.setPadding(dp(14), dp(6), dp(14), dp(6));

        icono = texto(18, Color.WHITE);
        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        titulo = texto(15, Color.WHITE);
        titulo.setTypeface(null, android.graphics.Typeface.BOLD);
        subtitulo = texto(12, Color.LTGRAY);
        textos.addView(titulo);
        textos.addView(subtitulo);
        isla.addView(icono);
        isla.addView(textos);
        ((LinearLayout.LayoutParams) textos.getLayoutParams()).leftMargin = dp(8);

        int tipo = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(
            dp(180), dp(42), tipo,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        if (Build.VERSION.SDK_INT >= 28)
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        isla.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_OUTSIDE && expandida) {
                expandida = false; actualizar(); return true;
            }
            return false;
        });
        isla.setOnClickListener(v -> { expandida = !expandida; actualizar(); });

        try { wm.addView(isla, params); } catch (Exception ignored) {}
        registerReceiver(bateria, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        actualizar();
    }

    private TextView texto(int sp, int color) {
        TextView t = new TextView(this);
        t.setTextSize(sp); t.setTextColor(color); t.setSingleLine(true);
        return t;
    }

    private void crearNotificacion() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel(
                "isla", "Mi Isla", NotificationManager.IMPORTANCE_LOW));
        Intent abrir = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, abrir,
            PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, "isla") : new Notification.Builder(this);
        Notification n = b.setContentTitle("Mi Isla activa")
            .setContentText("Toca para abrir la configuración")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pi).setOngoing(true).build();
        try { startForeground(1, n); } catch (Exception ignored) {}
    }

    private void actualizar() {
        if (isla == null) return;
        int ancho = p.getInt("ancho", 180);
        int alto = p.getInt("alto", 42);
        params.width = dp(expandida ? Math.max(ancho + 90, 300) : ancho);
        params.height = dp(expandida ? Math.max(alto + 34, 76) : alto);
        params.x = dp(p.getInt("posX", 0));
        params.y = dp(p.getInt("posY", 4));
        isla.setAlpha(p.getInt("opacidad", 100) / 100f);

        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(p.getInt("colorIsla", Color.BLACK));
        fondo.setCornerRadius(dp(p.getInt("radio", 30)));
        if (p.getBoolean("sombra", true)) isla.setElevation(dp(8));
        isla.setBackground(fondo);

        if (!demoTitulo.isEmpty()) {
            icono.setText(demoIcono); icono.setTextColor(demoColor);
            titulo.setText(demoTitulo); subtitulo.setText(demoSub);
        } else {
            icono.setText("●"); icono.setTextColor(Color.WHITE);
            titulo.setText(p.getString("texto", hora()));
            subtitulo.setText(expandida ? "Toca fuera para cerrar" : "");
        }
        subtitulo.setVisibility(expandida || !demoSub.isEmpty() ? View.VISIBLE : View.GONE);
        try { wm.updateViewLayout(isla, params); } catch (Exception ignored) {}
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent != null) {
            if ("DEMO".equals(intent.getAction())) {
                demoIcono = intent.getStringExtra("icono");
                demoTitulo = intent.getStringExtra("titulo");
                demoSub = intent.getStringExtra("sub");
                demoColor = intent.getIntExtra("color", Color.WHITE);
                expandida = true;
            } else if ("LIMPIAR".equals(intent.getAction())) {
                demoTitulo = ""; demoSub = ""; expandida = false;
            }
        }
        actualizar();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        try { unregisterReceiver(bateria); } catch (Exception ignored) {}
        if (isla != null) try { wm.removeView(isla); } catch (Exception ignored) {}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
