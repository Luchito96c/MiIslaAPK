package com.luchito.miisla;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    SharedPreferences p;
    LinearLayout contenido;
    final int FONDO = Color.rgb(23,16,8), TARJETA = Color.rgb(42,29,13);
    final int DORADO = Color.rgb(255,196,0), GRIS = Color.rgb(190,175,155);

    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    GradientDrawable fondo(int color,int radio){
        GradientDrawable g=new GradientDrawable(); g.setColor(color);
        g.setCornerRadius(dp(radio)); return g;
    }
    TextView tv(String s,int sp,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(sp);
        t.setTextColor(color); if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD);
        return t;
    }
    LinearLayout caja(LinearLayout padre){
        LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(fondo(TARJETA,18)); c.setPadding(dp(16),dp(12),dp(16),dp(12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(6),0,dp(12)); padre.addView(c,lp); return c;
    }
    void seccion(LinearLayout padre,String s){
        TextView t=tv(s,13,DORADO,true); t.setPadding(dp(4),dp(14),0,dp(2));
        padre.addView(t);
    }
    void interruptor(LinearLayout padre,String titulo,String sub,String clave,boolean def){
        LinearLayout fila=new LinearLayout(this); fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(0,dp(8),0,dp(8));
        LinearLayout textos=new LinearLayout(this); textos.setOrientation(LinearLayout.VERTICAL);
        textos.addView(tv(titulo,16,Color.WHITE,false));
        if(!sub.isEmpty()) textos.addView(tv(sub,12,GRIS,false));
        fila.addView(textos,new LinearLayout.LayoutParams(0,-2,1));
        Switch sw=new Switch(this); sw.setChecked(p.getBoolean(clave,def));
        sw.setOnCheckedChangeListener((b,v)->{ p.edit().putBoolean(clave,v).apply(); refrescar(); });
        fila.addView(sw); padre.addView(fila);
    }
    Button boton(String s,View.OnClickListener click){
        Button b=new Button(this); b.setText(s); b.setTextColor(Color.BLACK);
        b.setBackground(fondo(DORADO,24)); b.setOnClickListener(click);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));
        lp.setMargins(0,dp(6),0,dp(6)); b.setLayoutParams(lp); return b;
    }
    void deslizador(LinearLayout padre,String titulo,String clave,int min,int max,int def){
        TextView etiqueta=tv(titulo+": "+p.getInt(clave,def),15,Color.WHITE,false);
        padre.addView(etiqueta);
        SeekBar s=new SeekBar(this); s.setMax(max-min);
        s.setProgress(p.getInt(clave,def)-min);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int prog,boolean user){
                int v=min+prog; etiqueta.setText(titulo+": "+v);
                p.edit().putInt(clave,v).apply(); refrescar();
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        padre.addView(s);
    }
    void refrescar(){
        if(p.getBoolean("activada",true) && Settings.canDrawOverlays(this)){
            Intent i=new Intent(this,IslandService.class);
            if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
        }
    }
    LinearLayout pagina(String titulo){
        contenido.removeAllViews();
        ScrollView scroll=new ScrollView(this);
        LinearLayout raiz=new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(dp(18),dp(18),dp(18),dp(24));
        raiz.addView(tv(titulo,28,Color.WHITE,true));
        scroll.addView(raiz);
        contenido.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
        return raiz;
    }

    void home(){
        LinearLayout r=pagina("Dynamic Island");
        LinearLayout vista=caja(r); vista.setGravity(Gravity.CENTER);
        TextView isla=tv("●  "+p.getString("texto","12:30")+"    78%",16,Color.WHITE,true);
        isla.setGravity(Gravity.CENTER); isla.setBackground(fondo(Color.BLACK,30));
        isla.setPadding(dp(22),dp(12),dp(22),dp(12)); vista.addView(isla);
        vista.addView(tv("Vista previa de tu isla",12,GRIS,false));
        LinearLayout c=caja(r);
        interruptor(c,"Activar Dynamic Island","Muestra la isla sobre otras apps","activada",true);
        c.addView(boton("Dar permiso de superposición",v->{
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:"+getPackageName())));
        }));
                c.addView(boton(p.getBoolean("activada",true)?"Detener isla":"Iniciar isla",v->{
            boolean on=!p.getBoolean("activada",true);
            p.edit().putBoolean("activada",on).apply();
            if(on) refrescar(); else stopService(new Intent(this,IslandService.class));
            home();
        }));
        seccion(r,"ORIENTACIÓN"); LinearLayout o=caja(r);
        interruptor(o,"Portrait","Isla en vertical","portrait",true);
        interruptor(o,"Landscape","Isla en horizontal","landscape",false);
        seccion(r,"POWER"); LinearLayout pw=caja(r);
        interruptor(pw,"Battery","Nivel y carga de batería","power_battery",true);
        interruptor(pw,"Charging animation","Animación al cargar","charging_anim",true);
        interruptor(pw,"Low battery","Aviso de batería baja","low_battery",true);
        seccion(r,"CONNECTIVITY"); LinearLayout cn=caja(r);
        interruptor(cn,"Wi-Fi","Conexión Wi-Fi","wifi",true);
        interruptor(cn,"Mobile data","Datos móviles","datos",true);
        interruptor(cn,"Bluetooth","Dispositivos Bluetooth","bluetooth",true);
        interruptor(cn,"Airplane mode","Modo avión","avion",true);
        interruptor(cn,"Silent / DND","Silencio y No molestar","dnd",true);
        seccion(r,"ACTIVITIES"); LinearLayout a=caja(r);
        String[][] acts={{"Music","Reproducción de música"},{"Calls","Llamadas entrantes"},
            {"Messages","WhatsApp y mensajes"},{"Timer","Temporizador y cronómetro"},
            {"Face unlock","Desbloqueo facial"},{"Flashlight","Linterna"},
            {"Recording","Grabación de pantalla"},{"Navigation","Indicaciones de ruta"},
            {"Weather","Clima"},{"Alarms","Alarmas y recordatorios"}};
        for(String[] x:acts) interruptor(a,x[0],x[1],"act_"+x[0],true);
    }

    void ati(){
        LinearLayout r=pagina("A ti");
        seccion(r,"ESTILO"); LinearLayout e=caja(r);
        e.addView(boton("Pill compacta",v->{ guardarEstilo(180,42,30); ati(); }));
        e.addView(boton("Muesca / Notch",v->{ guardarEstilo(230,36,18); ati(); }));
        seccion(r,"PRESETS"); LinearLayout pr=caja(r);
        pr.addView(boton("Compacto",v->{ guardarEstilo(150,38,28); ati(); }));
        pr.addView(boton("Clásico",v->{ guardarEstilo(190,44,30); ati(); }));
        pr.addView(boton("Grande",v->{ guardarEstilo(250,54,34); ati(); }));
        seccion(r,"TAMAÑO Y POSICIÓN"); LinearLayout t=caja(r);
        deslizador(t,"Ancho","ancho",110,320,180);
        deslizador(t,"Alto","alto",30,80,42);
        deslizador(t,"Posición horizontal","posX",-120,120,0);
        deslizador(t,"Posición vertical","posY",0,120,4);
        deslizador(t,"Radio de esquinas","radio",0,45,30);
        deslizador(t,"Opacidad %","opacidad",30,100,100);
        deslizador(t,"Velocidad de animación","velocidad",1,10,5);
        seccion(r,"CORTE DE CÁMARA Y SOMBRA"); LinearLayout s=caja(r);
        interruptor(s,"Ajustar al corte de cámara","Pegar la isla a la cámara","cutout",true);
        interruptor(s,"Sombra","Sombra bajo la isla","sombra",true);
        interruptor(s,"Expandir al tocar","Tocar fuera para cerrar","expandir",true);
        seccion(r,"TEXTO PERSONALIZADO"); LinearLayout tx=caja(r);
        EditText texto=new EditText(this); texto.setText(p.getString("texto",""));
        texto.setHint("Ej. Hola Luchito"); texto.setTextColor(Color.WHITE);
        texto.setHintTextColor(GRIS); tx.addView(texto);
        tx.addView(boton("Guardar texto",v->{
            p.edit().putString("texto",texto.getText().toString()).apply(); refrescar();
            Toast.makeText(this,"Texto guardado",Toast.LENGTH_SHORT).show();
        }));
    }
    void guardarEstilo(int ancho,int alto,int radio){
        p.edit().putInt("ancho",ancho).putInt("alto",alto).putInt("radio",radio).apply();
        refrescar();
    }    void demo(){
        LinearLayout r=pagina("Demo");
        r.addView(tv("Toca Show y mira la isla real arriba",13,GRIS,false));
        Object[][] demos={
            {"💬","WhatsApp","María: ¿Ya llegaste?","WhatsApp",Color.GREEN},
            {"🎵","Spotify","Blinding Lights · The Weeknd","Spotify",Color.GREEN},
            {"📞","Llamada entrante","Mamá · móvil","Llamada",Color.GREEN},
            {"☀️","Clima","24° · Soleado en Cajamarca","Clima",Color.YELLOW},
            {"🔋","Batería","Cargando · 78%","Batería",Color.GREEN},
            {"⏱️","Temporizador","04:59 restante","Timer",Color.rgb(255,165,0)},
            {"🔦","Linterna","Encendida","Linterna",Color.YELLOW},
            {"✈️","Modo avión","Activado","Avión",Color.rgb(255,165,0)},
            {"🎧","Bluetooth","Audífonos conectados","Bluetooth",Color.CYAN},
            {"🔓","Face unlock","Desbloqueado","Face ID",Color.GREEN}};
        LinearLayout c=caja(r);
        for(Object[] d:demos){
            LinearLayout fila=new LinearLayout(this); fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(0,dp(8),0,dp(8));
            LinearLayout textos=new LinearLayout(this); textos.setOrientation(LinearLayout.VERTICAL);
            textos.addView(tv(d[0]+"  "+d[1],16,Color.WHITE,false));
            textos.addView(tv((String)d[2],12,GRIS,false));
            fila.addView(textos,new LinearLayout.LayoutParams(0,-2,1));
            Button show=new Button(this); show.setText("Show"); show.setTextColor(Color.BLACK);
            show.setBackground(fondo(DORADO,20));
            show.setOnClickListener(v->{
                Intent i=new Intent(this,IslandService.class); i.setAction("DEMO");
                i.putExtra("icono",(String)d[0]); i.putExtra("titulo",(String)d[3]);
                i.putExtra("sub",(String)d[2]); i.putExtra("color",(Integer)d[4]);
                if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
            });
            fila.addView(show); c.addView(fila);
        }
        r.addView(boton("Limpiar demo",v->{
            Intent i=new Intent(this,IslandService.class); i.setAction("LIMPIAR");
            startService(i);
        }));
    }

    void ajustes(){
        LinearLayout r=pagina("Ajustes");
        seccion(r,"MODOS"); LinearLayout m=caja(r);
        interruptor(m,"Modo compacto","Isla más pequeña","modo_compacto",false);
        interruptor(m,"Ocultar en pantalla completa","Juegos y videos","ocultar_full",true);
        interruptor(m,"Ocultar en pantalla de bloqueo","No mostrar bloqueado","ocultar_lock",false);
        interruptor(m,"Vibración al tocar","Respuesta háptica","vibracion",true);
        seccion(r,"CORTE DE CÁMARA"); LinearLayout cc=caja(r);
        deslizador(cc,"Desplazamiento vertical","posY",0,120,4);
        deslizador(cc,"Desplazamiento horizontal","posX",-120,120,0);
        seccion(r,"COLORES"); LinearLayout col=caja(r);
        int[] colores={Color.BLACK,Color.rgb(40,25,10),Color.rgb(10,30,70),
            Color.rgb(10,60,35),Color.rgb(80,15,25)};
        String[] nombres={"Negro","Marrón","Azul","Verde","Rojo"};
        for(int i=0;i<nombres.length;i++){
            final int color=colores[i];
            col.addView(boton(nombres[i],v->{
                p.edit().putInt("colorIsla",color).apply(); refrescar();
            }));
        }
        seccion(r,"IDIOMA"); LinearLayout id=caja(r);
        id.addView(boton("Español",v->p.edit().putString("idioma","es").apply()));
        id.addView(boton("English",v->p.edit().putString("idioma","en").apply()));
        seccion(r,"COMPATIBILIDAD"); LinearLayout cp=caja(r);
        interruptor(cp,"Xiaomi / Redmi / POCO","Ajustes para MIUI e HyperOS","xiaomi",true);
        interruptor(cp,"Mostrar sobre pantalla de bloqueo","Compatibilidad extra","sobre_lock",false);
        seccion(r,"PERMISOS"); LinearLayout pe=caja(r);
        pe.addView(boton("Superposición sobre otras apps",v->
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:"+getPackageName())))));
        pe.addView(boton("Notificaciones",v->
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()))));
        pe.addView(boton("Sin restricción de batería",v->
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))));
        pe.addView(boton("Inicio automático Xiaomi",v->{
            try{
                Intent i=new Intent(); i.setClassName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity");
                startActivity(i);
            }catch(Exception ex){
                Toast.makeText(this,"Ábrelo desde Seguridad > Inicio automático",
                    Toast.LENGTH_LONG).show();
            }
        }));
        r.addView(tv("Mi Isla · hecho por Luchito",12,GRIS,false));
    }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        p=getSharedPreferences("isla",MODE_PRIVATE);
        if(Build.VERSION.SDK_INT>=33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
        LinearLayout raiz=new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(FONDO);
        contenido=new LinearLayout(this);
        raiz.addView(contenido,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=new LinearLayout(this); nav.setBackgroundColor(TARJETA);
        String[] tabs={"⌂\nHome","✦\nA ti","▶\nDemo","⚙\nAjustes"};
        for(int i=0;i<tabs.length;i++){
            final int tab=i; Button btn=new Button(this); btn.setText(tabs[i]);
            btn.setTextColor(DORADO); btn.setBackgroundColor(Color.TRANSPARENT);
            btn.setOnClickListener(v->{
                if(tab==0)home(); else if(tab==1)ati();
                else if(tab==2)demo(); else ajustes();
            });
            nav.addView(btn,new LinearLayout.LayoutParams(0,dp(68),1));
        }
        raiz.addView(nav); setContentView(raiz); home(); refrescar();
    }
    @Override protected void onResume(){ super.onResume(); refrescar(); }
}
