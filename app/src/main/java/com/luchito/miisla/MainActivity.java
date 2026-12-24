package com.luchito.miisla;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(60, 80, 60, 60);
        TextView t = new TextView(this);
        t.setText("Mi Isla\n\n1. Da permiso de ventana flotante\n2. Activa la isla");
        t.setTextSize(20);
        Button p = new Button(this);
        p.setText("Dar permiso flotante");
        p.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        Button s = new Button(this);
        s.setText("Activar isla");
        s.setOnClickListener(v -> {
            if (Settings.canDrawOverlays(this)) {
                startService(new Intent(this, IslandService.class));
                finish();
            }
        });
        l.addView(t);
        l.addView(p);
        l.addView(s);
        setContentView(l);
    }
}
