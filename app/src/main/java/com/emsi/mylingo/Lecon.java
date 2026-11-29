/*
 * Projet : MyLingo
 * Fichier : Lecon.java
 * Description : Modèle de leçon et état du favori
 * Responsable(s) :
 * - Boukrim Hyba
 */
package com.emsi.mylingo;

public final class Lecon {
    public enum Niveau {
        DEBUTANT, INTERMEDIAIRE
    }

    final int id;
    final String theme;
    final String vocabulaire;
    final String traduction;
    final String exemple;
    final Niveau niveau;
    boolean favori;

    Lecon(int id, String theme, String vocabulaire, String traduction,
          String exemple, Niveau niveau) {
        this.id = id;
        this.theme = theme;
        this.vocabulaire = vocabulaire;
        this.traduction = traduction;
        this.exemple = exemple;
        this.niveau = niveau;
    }
}
