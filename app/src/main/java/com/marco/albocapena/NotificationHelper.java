package com.marco.albocapena;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import java.util.List;

/** Notifica per le nuove pubblicazioni all'albo. */
public class NotificationHelper {

    private static final String CHANNEL = "nuove_pubblicazioni";
    private static final int ID_NUOVE = 1001;

    public static void ensureChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                c.getString(R.string.canale_notifiche),
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(c.getString(R.string.canale_notifiche_desc));
        nm.createNotificationChannel(ch);
    }

    public static void notificaNuove(Context c, List<Publication> nuove) {
        if (nuove.isEmpty()) {
            return;
        }
        ensureChannel(c);

        Intent apri = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, apri,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String titolo = c.getResources().getQuantityString(
                R.plurals.notifica_titolo, nuove.size(), nuove.size());

        NotificationCompat.InboxStyle stile = new NotificationCompat.InboxStyle();
        int mostrate = 0;
        for (Publication p : nuove) {
            if (mostrate++ >= 5) {
                break;
            }
            stile.addLine("[" + p.tipo + "] " + p.titolo);
        }

        Notification n = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notifica)
                .setContentTitle(titolo)
                .setContentText(nuove.get(0).titolo)
                .setStyle(stile)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();

        try {
            c.getSystemService(NotificationManager.class).notify(ID_NUOVE, n);
        } catch (SecurityException ignored) {
            // Permesso notifiche negato: il controllo resta silenzioso
        }
    }
}
