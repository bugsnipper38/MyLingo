/*
 * Projet : MyLingo
 * Fichier : DatabaseHelper.java
 * Description : Stockage des résultats et des révisions dans SQLite
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class DatabaseHelper extends SQLiteOpenHelper {
    private static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context.getApplicationContext(), "mylingo.db", null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE score (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "langue TEXT NOT NULL, lecon_id INTEGER NOT NULL, lecon_titre TEXT, "
                + "score INTEGER NOT NULL, total INTEGER NOT NULL, pourcentage INTEGER NOT NULL, "
                + "date TEXT NOT NULL, timestamp INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE reponse_quiz (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "score_id INTEGER NOT NULL REFERENCES score(id) ON DELETE CASCADE, "
                + "type_question TEXT NOT NULL, lecon_id INTEGER NOT NULL, correcte INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE revision (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "langue TEXT NOT NULL, lecon_id INTEGER NOT NULL, lecon_titre TEXT NOT NULL, "
                + "date TEXT NOT NULL, heure TEXT NOT NULL, rappel INTEGER NOT NULL, "
                + "timestamp INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX reponse_quiz_score ON reponse_quiz(score_id)");
        db.execSQL("CREATE INDEX revision_timestamp ON revision(timestamp)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int ancienneVersion, int nouvelleVersion) {
        // Ajouter ici les migrations à mesure que le schéma évolue.
        throw new IllegalStateException("Migration SQLite absente : "
                + ancienneVersion + " -> " + nouvelleVersion);
    }

    public long insererScore(String langue, int leconId, String titre, int score, int total,
                             long timestamp) {
        ContentValues valeurs = new ContentValues();
        valeurs.put("langue", langue);
        valeurs.put("lecon_id", leconId);
        valeurs.put("lecon_titre", titre);
        valeurs.put("score", score);
        valeurs.put("total", total);
        valeurs.put("pourcentage", total == 0 ? 0 : Math.round(100f * score / total));
        valeurs.put("date", formaterDate(timestamp));
        valeurs.put("timestamp", timestamp);
        return getWritableDatabase().insertOrThrow("score", null, valeurs);
    }

    public long insererReponse(long scoreId, String type, int leconId, boolean correcte) {
        ContentValues valeurs = new ContentValues();
        valeurs.put("score_id", scoreId);
        valeurs.put("type_question", type);
        valeurs.put("lecon_id", leconId);
        valeurs.put("correcte", correcte ? 1 : 0);
        return getWritableDatabase().insertOrThrow("reponse_quiz", null, valeurs);
    }

    /** Le code appelant ferme les curseurs retournés après lecture. */
    public Cursor getTousLesScores() {
        return getReadableDatabase().query("score", null, null, null, null, null,
                "timestamp DESC, id DESC");
    }

    public int getMeilleurScore() {
        return (int) statistique("SELECT COALESCE(MAX(pourcentage), 0) FROM score");
    }

    public int getPireScore() {
        return (int) statistique("SELECT COALESCE(MIN(pourcentage), 0) FROM score");
    }

    public double getMoyenne() {
        return statistique("SELECT COALESCE(AVG(pourcentage), 0) FROM score");
    }

    public int getNombreQuiz() {
        return (int) statistique("SELECT COUNT(*) FROM score");
    }

    private double statistique(String sql) {
        try (Cursor curseur = getReadableDatabase().rawQuery(sql, null)) {
            return curseur.moveToFirst() ? curseur.getDouble(0) : 0;
        }
    }

    public Map<String, Double> getTauxReussiteParType() {
        Map<String, Double> taux = new LinkedHashMap<>();
        try (Cursor curseur = getReadableDatabase().rawQuery("SELECT type_question, "
                + "100.0 * AVG(correcte) FROM reponse_quiz GROUP BY type_question "
                + "ORDER BY type_question", null)) {
            while (curseur.moveToNext()) {
                taux.put(curseur.getString(0), curseur.getDouble(1));
            }
        }
        return taux;
    }

    public long insererRevision(String langue, int leconId, String titre, long timestamp,
                                boolean rappel) {
        return getWritableDatabase().insertOrThrow("revision", null,
                valeursRevision(langue, leconId, titre, timestamp, rappel));
    }

    public int modifierRevision(long id, String langue, int leconId, String titre, long timestamp,
                                boolean rappel) {
        return getWritableDatabase().update("revision",
                valeursRevision(langue, leconId, titre, timestamp, rappel),
                "id = ?", new String[]{Long.toString(id)});
    }

    public int supprimerRevision(long id) {
        return getWritableDatabase().delete("revision", "id = ?", new String[]{Long.toString(id)});
    }

    public int supprimerToutesLesRevisions() {
        return getWritableDatabase().delete("revision", null, null);
    }

    public Cursor getToutesLesRevisions() {
        return getReadableDatabase().query("revision", null, null, null, null, null,
                "timestamp ASC, id ASC");
    }

    public Cursor getRevision(long id) {
        return getReadableDatabase().query("revision", null, "id = ?",
                new String[]{Long.toString(id)}, null, null, null);
    }

    private ContentValues valeursRevision(String langue, int leconId, String titre, long timestamp,
                                          boolean rappel) {
        ContentValues valeurs = new ContentValues();
        valeurs.put("langue", langue);
        valeurs.put("lecon_id", leconId);
        valeurs.put("lecon_titre", titre);
        valeurs.put("date", formaterDate(timestamp));
        valeurs.put("heure", formaterHeure(timestamp));
        valeurs.put("rappel", rappel ? 1 : 0);
        valeurs.put("timestamp", timestamp);
        return valeurs;
    }

    static String formaterDate(long timestamp) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(timestamp));
    }

    static String formaterHeure(long timestamp) {
        return new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date(timestamp));
    }
}
