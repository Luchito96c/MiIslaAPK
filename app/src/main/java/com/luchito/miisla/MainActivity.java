package com.luchito.miisla;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    SharedPreferences prefs;
    TextView previewHora, previewSub;
    Handler handler = new Handler(Looper.getMainLooper());

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    Button boton(String texto) {
        Button b = new Button(this);
        b.setText(texto); b.setTextSize(16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.topMargin = dp(12);
        b.setLayoutParams(lp);
        return b;
    }

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        prefs = getSharedPreferences("miisla", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(40), dp(24), dp(24));
        root.setBackgroundColor(Color.rgb(18, 18, 18));
        scroll.addView(root);
        setContentView(scroll);

        TextView titulo = new TextView(this);
        titulo.setText("Mi Isla");
        titulo.setTextColor(Color.WHITE); titulo.setTextSize(32);
        root.addView(titulo);

        LinearLayout isla = new LinearLayout(this);
        isla.setOrientation(LinearLayout.VERTICAL);
        isla.setGravity(Gravity.CENTER);
        isla.setPadding(dp(20), dp(14), dp(20), dp(14));
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Color.BLACK); fondo.setCornerRadius(dp(35));
        GradientDrawable borde = new GradientDrawable();
        borde.setColor(Color.BLACK); borde.setCornerRadius(dp(35));
        borde.setStroke(dp(1), Color.DKGRAY);
        isla.setBackground(borde);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(80));
        ip.topMargin = dp(24);
        isla.setLayoutParams(ip);
        previewHora = new TextView(this);
        previewHora.setTextColor(Color.WHITE); previewHora.setTextSize(22);
        previewHora.setGravity(Gravity.CENTER); previewHora.setIncludeFontPadding(false);
        previewSub = new TextView(this);
        previewSub.setTextColor(Color.LTGRAY); previewSub.setTextSize(14);
        previewSub.setGravity(Gravity.CENTER); previewSub.setIncludeFontPadding(false);
        isla.addView(previewHora); isla.addView(previewSub);
        root.addView(isla);

        Switch activa = new Switch(this);
        activa.setText("Isla activa");
        activa.setTextColor(Color.WHITE); activa.setTextSize(20);
        activa.setChecked(prefs.getBoolean("activa", false));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
        sp.topMargin = dp(24);
        activa.setLayoutParams(sp);
        activa.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean("activa", on).apply();
            if (on) {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, "Primero da el permiso de superposicion", Toast.LENGTH_LONG).show();
                    activa.setChecked(false);
                    prefs.edit().putBoolean("activa", false).apply();
                    return;
                }
                startService(new Intent(this, IslandService.class));
                Toast.makeText(this, "Isla activada, tocala para expandir", Toast.LENGTH_SHORT).show();
            } else {
                stopService(new Intent(this, IslandService.class));
            }
        });
        root.addView(activa);

        Button bOverlay = boton("Permiso: mostrar sobre otras apps");
        bOverlay.setOnClickListener(v -> startActivity(new Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:" + getPackageName()))));
        root.addView(bOverlay);

        Button bNotif = boton("Permiso: acceso a notificaciones");
        bNotif.setOnClickListener(v -> startActivity(new Intent(
            "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));
        root.addView(bNotif);

        Button bUbicacion = boton("Permiso: ubicacion para el clima");
        bUbicacion.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    "android.permission.BLUETOOTH_CONNECT"}, 1);
            }
        });
        root.addView(bUbicacion);

        Button bPrueba = boton("Probar notificacion en la isla");
        bPrueba.setOnClickListener(v -> IslandService.mostrarNotificacion(
            this, getPackageName(), "Mi Isla", "Asi se vera una notificacion"));
        root.addView(bPrueba);

        TextView ayuda = new TextView(this);
        ayuda.setText("\nToca la isla para expandirla y ver hora, bateria, fecha y clima.\n\nLas notificaciones reales aparecen solas si das el permiso de notificaciones.");
        ayuda.setTextColor(Color.LTGRAY); ayuda.setTextSize(15);
        root.addView(ayuda);

        handler.post(reloj);
    }

    Runnable reloj = new Runnable() {
        @Override public void run() {
            String hora = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
            Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int bat = 0;
            if (i != null) bat = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100
                / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            previewHora.setText(hora);
            previewSub.setText("Bateria " + bat + "%");
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
