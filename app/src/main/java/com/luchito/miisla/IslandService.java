package com.luchito.miisla;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class IslandService extends Service {
    WindowManager wm;
    TextView isla;
    boolean abierta = false;
    BroadcastReceiver reloj;

    public IBinder onBind(Intent i) { return null; }

    public int onStartCommand(Intent i, int f, int id) {
        if (isla != null) return START_STICKY;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        isla = new TextView(this);
        isla.setTextColor(Color.WHITE);
        isla.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.BLACK);
        g.setCornerRadius(80);
        isla.setBackground(g);
        isla.setOnClickListener(v -> { abierta = !abierta; actualizar(); });

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                420, 110,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = 20;
        wm.addView(isla,
 p);
        return START_STICKY;
    }

       private void actualizar() {
        if (isla == null) return;
        WindowManager.LayoutParams p = (WindowManager.LayoutParams) isla.getLayoutParams();
        p.width = abierta ? 700 : 420;
        p.height = abierta ? 220 : 110;
        isla.setText(abierta ? "Mi Isla" : "");
        wm.updateViewLayout(isla, p);
       }
    public void onDestroy() {
        if (isla != null) wm.removeView(isla);
        super.onDestroy();
    }
}
