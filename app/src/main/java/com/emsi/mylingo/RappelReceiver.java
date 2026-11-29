/*
 * Projet : MyLingo
 * Fichier : RappelReceiver.java
 * Description : Réception des alarmes de révision
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;

public final class RappelReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context contexte, Intent intent) {
        long id = intent.getLongExtra(NotificationHelper.EXTRA_REVISION_ID, -1);
        if (id < 0 || !NotificationHelper.autorisees(contexte)) {
            return;
        }
        try (DatabaseHelper base = new DatabaseHelper(contexte);
             Cursor entree = base.getRevision(id)) {
            if (entree.moveToFirst() && entree.getInt(entree.getColumnIndexOrThrow("rappel")) == 1
                    && Constantes.STATUT_PLANIFIEE.equals(
                            entree.getString(entree.getColumnIndexOrThrow("statut")))
                    && entree.getLong(entree.getColumnIndexOrThrow("timestamp")) <= System.currentTimeMillis()) {
                NotificationHelper.afficher(contexte, id,
                        entree.getString(entree.getColumnIndexOrThrow("langue")),
                        entree.getInt(entree.getColumnIndexOrThrow("lecon_id")),
                        entree.getString(entree.getColumnIndexOrThrow("lecon_titre")));
            }
        }
    }
}
