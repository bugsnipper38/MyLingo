/*
 * Projet : MyLingo
 * Fichier : NotificationHelper.java
 * Description : Planification et affichage des rappels Android
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

final class NotificationHelper {
    private static final String CANAL = "rappels_revision";
    static final String EXTRA_REVISION_ID = "revision_id";

    private NotificationHelper() {
    }

    static boolean autorisees(Context contexte) {
        return (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(contexte,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
                && NotificationManagerCompat.from(contexte).areNotificationsEnabled();
    }

    static void planifier(Context contexte, long id, long date) {
        if (date <= System.currentTimeMillis() || !autorisees(contexte)) {
            return;
        }
        creerCanal(contexte);
        AlarmManager alarmes = contexte.getSystemService(AlarmManager.class);
        alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date,
                alarme(contexte, id, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    static void annuler(Context contexte, long id) {
        PendingIntent intent = alarme(contexte, id, PendingIntent.FLAG_NO_CREATE);
        if (intent != null) {
            contexte.getSystemService(AlarmManager.class).cancel(intent);
            intent.cancel();
        }
        contexte.getSystemService(NotificationManager.class).cancel((int) id);
    }

    private static PendingIntent alarme(Context contexte, long id, int option) {
        Intent intent = new Intent(contexte, RappelReceiver.class)
                .putExtra(EXTRA_REVISION_ID, id);
        return PendingIntent.getBroadcast(contexte, (int) id, intent,
                option | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void creerCanal(Context contexte) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel canal = new NotificationChannel(CANAL,
                    contexte.getString(R.string.revision_notification_channel),
                    NotificationManager.IMPORTANCE_DEFAULT);
            contexte.getSystemService(NotificationManager.class).createNotificationChannel(canal);
        }
    }

    static void afficher(Context contexte, long id, String langue, int leconId, String titre) {
        if (!autorisees(contexte)) {
            return;
        }
        creerCanal(contexte);
        Intent ouvrir = new Intent(contexte, RevisionsActivity.class)
                .putExtra(Constantes.EXTRA_LANGUE, langue)
                .putExtra(Constantes.EXTRA_LECON_ID, leconId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent action = PendingIntent.getActivity(contexte, (int) id, ouvrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String message = contexte.getString(R.string.revision_notification_body, titre);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(contexte, CANAL)
                .setSmallIcon(R.drawable.ic_calendar)
                .setContentTitle(contexte.getString(R.string.revision_notification_title))
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(action)
                .setAutoCancel(true);
        contexte.getSystemService(NotificationManager.class).notify((int) id, notification.build());
    }
}
