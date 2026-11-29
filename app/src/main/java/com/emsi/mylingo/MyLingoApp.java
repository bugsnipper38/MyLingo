/*
 * Projet : MyLingo
 * Fichier : MyLingoApp.java
 * Description : Mesure du temps au premier plan et suivi des séances
 * Responsable(s) :
 * - Zarria Abderrahman
 */
package com.emsi.mylingo;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;

import java.util.Calendar;

public final class MyLingoApp extends Application implements Application.ActivityLifecycleCallbacks {
    private DatabaseHelper base;
    private int demarrees;
    private long repereReel;
    private long repereMonotone;
    private int nouvellesSeancesManquees;

    @Override
    public void onCreate() {
        super.onCreate();
        base = new DatabaseHelper(this);
        registerActivityLifecycleCallbacks(this);
    }

    @Override
    public void onActivityStarted(Activity activite) {
        if (demarrees++ == 0) {
            repereReel = System.currentTimeMillis();
            repereMonotone = SystemClock.elapsedRealtime();
            actualiserSeancesManquees();
        }
    }

    @Override
    public void onActivityStopped(Activity activite) {
        if (demarrees == 1) {
            enregistrerUsageEnCours();
        }
        demarrees--;
    }

    void enregistrerUsageEnCours() {
        if (demarrees == 0) {
            return;
        }
        long secondes = (SystemClock.elapsedRealtime() - repereMonotone) / 1000;
        long fin = repereReel + 1000 * secondes;
        while (repereReel < fin) {
            Calendar lendemain = DatabaseHelper.debutJour(repereReel);
            lendemain.add(Calendar.DAY_OF_YEAR, 1);
            long borne = Math.min(fin, lendemain.getTimeInMillis());
            int duree = (int) ((borne - repereReel) / 1000);
            // La fraction de seconde chevauchant minuit est attribuée au jour suivant.
            if (duree == 0) {
                base.ajouterUsage(DatabaseHelper.dateIso(borne), 1);
                duree = 1;
            } else {
                base.ajouterUsage(DatabaseHelper.dateIso(repereReel), duree);
            }
            repereReel += 1000L * duree;
            repereMonotone += 1000L * duree;
        }
    }

    void actualiserSeancesManquees() {
        nouvellesSeancesManquees += base.marquerRevisionsManquees();
    }

    int prendreAvertissement() {
        int nouvelles = nouvellesSeancesManquees;
        nouvellesSeancesManquees = 0;
        return nouvelles;
    }

    @Override public void onActivityCreated(Activity activite, Bundle etat) { }
    @Override public void onActivityResumed(Activity activite) { }
    @Override public void onActivityPaused(Activity activite) { }
    @Override public void onActivitySaveInstanceState(Activity activite, Bundle etat) { }
    @Override public void onActivityDestroyed(Activity activite) { }
}
