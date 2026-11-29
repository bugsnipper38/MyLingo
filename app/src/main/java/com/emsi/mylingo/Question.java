/*
 * Projet : MyLingo
 * Fichier : Question.java
 * Description : Modèle des trois types de questions
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

public final class Question {
    public enum Type {
        MOT_CORRESPONDANT, PHRASE_CHOIX, PHRASE_SAISIE
    }

    final int id;
    final Type type;
    final String enonce;
    final String[] options;
    final String reponseCorrecte;
    final int leconId;
    final String explication;

    Question(int id, Type type, String enonce, String[] options, String reponseCorrecte,
             int leconId, String explication) {
        this.id = id;
        this.type = type;
        this.enonce = enonce;
        this.options = options;
        this.reponseCorrecte = reponseCorrecte;
        this.leconId = leconId;
        this.explication = explication;
    }
}
