package com.luchito.miisla;

import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IslandService extends Service {
    static IslandService instancia;
    static String notifPkg = "", notifTitulo = "", notifTexto = "";
    static List<String> notifApps = new ArrayList<>();

    WindowManager wm;
    LinearLayout isla, textos, miniIconos;
    ImageView icono;
    TextView titulo, subtitulo, detalle;
    WindowManager.LayoutParams params;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean expandida = false;
    String clima = "Clima: cargando...";
    long ultimoClima = 0;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    public static void mostrarNotificacion(Context c, String pkg, String tit, String tex) {
        notifPkg = pkg; notifTitulo = tit; notifTexto = tex;
        notifApps.remove(pkg); notifApps.add(0, pkg);
        while (notifApps.size() > 3) notifApps.remove(notifApps.size() - 1);
        SharedPreferences p = c.getSharedPreferences("miisla", MODE_PRIVATE);
        if (!p.getBoolean("activa", false)) return;
        if (instancia != null) instancia.actualizar();
        else c.startService(new Intent(c, IslandService.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        instancia = this;
        SharedPreferences p = getSharedPreferences("miisla", MODE_PRIVATE);
        if (!p.getBoolean("activa", false) || !Settings.canDrawOverlays(this)) { stopSelf(); return; }
        crearIsla();
        handler.post(reloj);
    }

    void crearIsla() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        isla = new LinearLayout(this);
        isla.setOrientation(LinearLayout.HORIZONTAL);
        isla.setGravity(Gravity.CENTER_VERTICAL);
        isla.setPadding(dp(10), dp(6), dp(14), dp(6));
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Color.BLACK); fondo.setCornerRadius(dp(30));
        isla.setBackground(fondo);

        icono = new ImageView(this);
        GradientDrawable circulo = new GradientDrawable();
        circulo.setShape(GradientDrawable.OVAL); circulo.setColor(Color.rgb(0, 200, 83));
        icono.setBackground(circulo); icono.setPadding(dp(4), dp(4), dp(4), dp(4));
        isla.addView(icono, new LinearLayout.LayoutParams(dp(34), dp(34)));

        textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        textos.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = dp(8);
        titulo = new TextView(this);
        titulo.setTextColor(Color.WHITE); titulo.setTextSize(15);
        titulo.setIncludeFontPadding(false); titulo.setGravity(Gravity.CENTER_VERTICAL);
        subtitulo = new TextView(this);
        subtitulo.setTextColor(Color.LTGRAY); subtitulo.setTextSize(12);
        subtitulo.setIncludeFontPadding(false); subtitulo.setGravity(Gravity.CENTER_VERTICAL);
        detalle = new TextView(this);
        detalle.setTextColor(Color.WHITE); detalle.setTextSize(14);
        detalle.setIncludeFontPadding(false); detalle.setVisibility(View.GONE);
        textos.addView(titulo); textos.addView(subtitulo); textos.addView(detalle);
        isla.addView(textos, tp);

        miniIconos = new LinearLayout(this);
        miniIconos.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mp.leftMargin = dp(8);
        isla.addView(miniIconos, mp);

        int tipo = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, dp(48), tipo,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = dp(8);

        isla.setOnClickListener(v -> {
            expandida = !expandida;
            detalle.setVisibility(expandida ? View.VISIBLE : View.GONE);
            params.width = expandida ? dp(340) : WindowManager.LayoutParams.WRAP_CONTENT;
            params.height = expandida ? dp(120) : dp(48);
            wm.updateViewLayout(isla, params);
            actualizar();
        });
        wm.addView(isla, params);
        actualizar();
    }

    Runnable reloj = new Runnable() {
        @Override public void run() {
            SharedPreferences p = getSharedPreferences("miisla", MODE_PRIVATE);
            if (!p.getBoolean("activa", false)) { stopSelf(); return; }
            actualizar();
            if (System.currentTimeMillis() - ultimoClima > 1800000) cargarClima();
            handler.postDelayed(this, 1000);
        }
    };

    String hora() {
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
    }
    int bateria() {
        Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return 0;
        int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
        int escala = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        return nivel * 100 / escala;
    }
    boolean bluetoothConectado() {
        try {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            return a != null && a.isEnabled()
                && a.getProfileConnectionState(BluetoothProfile.HEADSET)
                   == BluetoothProfile.STATE_CONNECTED;
        } catch (Exception e) { return false; }
    }

    void ponerIconoApp(String pkg) {
        try {
            Drawable d = getPackageManager().getApplicationIcon(pkg);
            icono.setImageDrawable(d);
        } catch (Exception e) {
            icono.setImageResource(android.R.drawable.sym_def_app_icon);
        }
    }

    void actualizar() {
        if (isla == null) return;
        if (!notifTitulo.isEmpty()) {
            ponerIconoApp(notifPkg);
            titulo.setText(notifTitulo);
            subtitulo.setText(notifTexto);
        } else if (bluetoothConectado()) {
            icono.setImageResource(android.R.drawable.stat_sys_data_bluetooth);
            titulo.setText("Bluetooth");
            subtitulo.setText("Conectado");
        } else {
            icono.setImageResource(android.R.drawable.ic_lock_idle_alarm);
            titulo.setText(hora());
            subtitulo.setText("Bateria " + bateria() + "%");
        }
        String fecha = new SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(new Date());
        detalle.setText(hora() + "  •  Bateria " + bateria() + "%\n" + fecha + "\n" + clima);
        miniIconos.removeAllViews();
        for (String pkg : notifApps) {
            ImageView iv = new ImageView(this);
            try { iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg)); }
            catch (Exception e) { continue; }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(22));
            lp.leftMargin = dp(-6);
            miniIconos.addView(iv, lp);
        }
    }

    void cargarClima() {
        ultimoClima = System.currentTimeMillis();
        new Thread(() -> {
            double lat = -7.16, lon = -79.51;
            try {
                LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
                Location l = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (l == null) l = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (l != null) { lat = l.getLatitude(); lon = l.getLongitude(); }
            } catch (Exception ignored) {}
            try {
                String u = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon + "&current=temperature_2m,weather_code";
                HttpURLConnection con = (HttpURLConnection) new URL(u).openConnection();
                BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream()));
                StringBuilder sb = new StringBuilder(); String linea;
                while ((linea = br.readLine()) != null) sb.append(linea);
                String s = sb.toString();
                int i = s.indexOf("temperature_2m\":", s.indexOf("\"current\""));
                String temp = s.substring(i + 16, s.indexOf(",", i));
                clima = "Clima: " + temp + "°C";
            } catch (Exception e) { clima = "Clima: sin datos"; }
            handler.post(this::actualizar);
        }).start();
    }

    @Override public int onStartCommand(Intent i, int f, int id) {
        SharedPreferences p = getSharedPreferences("miisla", MODE_PRIVATE);
        if (!p.getBoolean("activa", false)) { stopSelf(); return START_NOT_STICKY; }
        if (isla == null && Settings.canDrawOverlays(this)) crearIsla();
        actualizar();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (wm != null && isla != null) {
            try { wm.removeView(isla); } catch (Exception ignored) {}
        }
        isla = null; instancia = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
