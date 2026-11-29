/*
 * Projet : MyLingo
 * Fichier : ReglesPenalite.java
 * Description : Seuils et calcul du score global
 * Responsable(s) :
 * - Zarria Abderrahman
 */
package com.emsi.mylingo;

final class ReglesPenalite {
    static final int PENALITE_PAR_SEANCE_MANQUEE = 5;
    static final int SEUIL_USAGE_SECONDES = 60;
    static final int OBJECTIF_PAR_DEFAUT = 15;

    private ReglesPenalite() {
    }

    static double scoreGlobal(double moyenne, int penalites) {
        return Math.max(0, moyenne - penalites);
    }
}
