package com.luchito.miisla;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class NotifService extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getPackageName().equals(getPackageName())) return;
        Notification n = sbn.getNotification();
        if (n == null || (n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;
        Bundle e = n.extras;
        String titulo = "";
        String texto = "";
        if (e != null) {
            CharSequence t = e.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence x = e.getCharSequence(Notification.EXTRA_TEXT);
            if (t != null) titulo = t.toString();
            if (x != null) texto = x.toString();
        }
        if (titulo.isEmpty()) titulo = "Notificacion";
        IslandService.mostrarNotificacion(this, sbn.getPackageName(), titulo, texto);
    }
}
