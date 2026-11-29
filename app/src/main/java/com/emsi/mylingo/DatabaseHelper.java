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
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class DatabaseHelper extends SQLiteOpenHelper {
    private static final int DB_VERSION = 2;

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
                + "timestamp INTEGER NOT NULL, statut TEXT NOT NULL DEFAULT 'PLANIFIEE', "
                + "date_realisation TEXT, penalite INTEGER NOT NULL DEFAULT 0)");
        creerTablesStatistiques(db);
        db.execSQL("CREATE INDEX reponse_quiz_score ON reponse_quiz(score_id)");
        db.execSQL("CREATE INDEX revision_timestamp ON revision(timestamp)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int ancienneVersion, int nouvelleVersion) {
        if (ancienneVersion < 2) {
            db.execSQL("ALTER TABLE revision ADD COLUMN statut TEXT NOT NULL DEFAULT 'PLANIFIEE'");
            db.execSQL("ALTER TABLE revision ADD COLUMN date_realisation TEXT");
            db.execSQL("ALTER TABLE revision ADD COLUMN penalite INTEGER NOT NULL DEFAULT 0");
            creerTablesStatistiques(db);
        }
    }

    private static void creerTablesStatistiques(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_quotidien (date TEXT PRIMARY KEY, secondes INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS parametre (cle TEXT PRIMARY KEY, valeur TEXT NOT NULL)");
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
                "id = ? AND statut = ?", new String[]{Long.toString(id), Constantes.STATUT_PLANIFIEE});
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

    public enum FiltreHistorique { TOUS, SEMAINE, MEILLEURS }

    public Cursor getHistoriqueScores(FiltreHistorique filtre) {
        String selection = null;
        String[] arguments = null;
        String ordre = "timestamp DESC, id DESC";
        if (filtre == FiltreHistorique.SEMAINE) {
            selection = "timestamp >= ? AND timestamp < ?";
            Calendar debut = debutSemaine();
            String minimum = Long.toString(debut.getTimeInMillis());
            debut.add(Calendar.DAY_OF_YEAR, 7);
            arguments = new String[]{minimum, Long.toString(debut.getTimeInMillis())};
        } else if (filtre == FiltreHistorique.MEILLEURS) {
            ordre = "pourcentage DESC, " + ordre;
        }
        return getReadableDatabase().query("score", null, selection, arguments, null, null, ordre,
                filtre == FiltreHistorique.MEILLEURS ? "10" : null);
    }

    public boolean getDernierRecord() {
        try (Cursor scores = getTousLesScores()) {
            if (!scores.moveToFirst()) {
                return false;
            }
            int colonne = scores.getColumnIndexOrThrow("pourcentage");
            int dernier = scores.getInt(colonne);
            while (scores.moveToNext()) {
                if (scores.getInt(colonne) >= dernier) {
                    return false;
                }
            }
            return true;
        }
    }

    public void ajouterUsage(String date, int secondes) {
        if (secondes <= 0) {
            return;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("INSERT OR IGNORE INTO usage_quotidien(date, secondes) VALUES (?, 0)",
                    new Object[]{date});
            db.execSQL("UPDATE usage_quotidien SET secondes = secondes + ? WHERE date = ?",
                    new Object[]{secondes, date});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public int getUsageDuJour(String date) {
        try (Cursor curseur = getReadableDatabase().rawQuery(
                "SELECT secondes FROM usage_quotidien WHERE date = ?", new String[]{date})) {
            return curseur.moveToFirst() ? curseur.getInt(0) : 0;
        }
    }

    /** Sept durées en secondes, du lundi au dimanche de la semaine en cours. */
    public int[] getUsageSemaine() {
        int[] usage = new int[7];
        Calendar jour = debutSemaine();
        for (int i = 0; i < usage.length; i++) {
            usage[i] = getUsageDuJour(dateIso(jour.getTimeInMillis()));
            jour.add(Calendar.DAY_OF_YEAR, 1);
        }
        return usage;
    }

    public int getTempsTotalSemaine() {
        int total = 0;
        for (int secondes : getUsageSemaine()) {
            total += secondes;
        }
        return total;
    }

    public int getJoursConsecutifs() {
        Calendar jour = Calendar.getInstance();
        if (getUsageDuJour(dateIso(jour.getTimeInMillis())) < ReglesPenalite.SEUIL_USAGE_SECONDES) {
            jour.add(Calendar.DAY_OF_YEAR, -1);
        }
        int jours = 0;
        while (getUsageDuJour(dateIso(jour.getTimeInMillis())) >= ReglesPenalite.SEUIL_USAGE_SECONDES) {
            jours++;
            jour.add(Calendar.DAY_OF_YEAR, -1);
        }
        return jours;
    }

    public int marquerRevisionsManquees() {
        ContentValues valeurs = new ContentValues();
        valeurs.put("statut", Constantes.STATUT_MANQUEE);
        valeurs.put("penalite", ReglesPenalite.PENALITE_PAR_SEANCE_MANQUEE);
        return getWritableDatabase().update("revision", valeurs, "statut = ? AND timestamp < ?",
                new String[]{Constantes.STATUT_PLANIFIEE,
                        Long.toString(debutJour(System.currentTimeMillis()).getTimeInMillis())});
    }

    public int validerRevisionsDuJour(String langue, int leconId) {
        long maintenant = System.currentTimeMillis();
        Calendar jour = debutJour(maintenant);
        String debut = Long.toString(jour.getTimeInMillis());
        jour.add(Calendar.DAY_OF_YEAR, 1);
        String fin = Long.toString(jour.getTimeInMillis());
        String condition = "statut = ? AND timestamp >= ? AND timestamp < ? AND langue = ?";
        String[] arguments = leconId == -1
                ? new String[]{Constantes.STATUT_PLANIFIEE, debut, fin, langue}
                : new String[]{Constantes.STATUT_PLANIFIEE, debut, fin, langue, Integer.toString(leconId)};
        return getWritableDatabase().update("revision", revisionFaite(maintenant),
                leconId == -1 ? condition : condition + " AND lecon_id = ?", arguments);
    }

    public boolean marquerRevisionFaite(long id) {
        long maintenant = System.currentTimeMillis();
        Calendar jour = debutJour(maintenant);
        String debut = Long.toString(jour.getTimeInMillis());
        jour.add(Calendar.DAY_OF_YEAR, 1);
        return getWritableDatabase().update("revision", revisionFaite(maintenant),
                "id = ? AND statut = ? AND timestamp >= ? AND timestamp < ?",
                new String[]{Long.toString(id), Constantes.STATUT_PLANIFIEE, debut,
                        Long.toString(jour.getTimeInMillis())}) == 1;
    }

    private static ContentValues revisionFaite(long maintenant) {
        ContentValues valeurs = new ContentValues();
        valeurs.put("statut", Constantes.STATUT_FAITE);
        valeurs.put("date_realisation", dateIso(maintenant));
        return valeurs;
    }

    public int getNombreRevisionsFaites() {
        return (int) statistique("SELECT COUNT(*) FROM revision WHERE statut = 'FAITE'");
    }

    public int getNombreRevisionsManquees() {
        return (int) statistique("SELECT COUNT(*) FROM revision WHERE statut = 'MANQUEE'");
    }

    public int getNombreRevisionsAVenir() {
        return (int) statistique("SELECT COUNT(*) FROM revision WHERE statut = 'PLANIFIEE'");
    }

    public int getTotalPenalites() {
        return (int) statistique("SELECT COALESCE(SUM(penalite), 0) FROM revision");
    }

    public Cursor getRevisionsManquees() {
        return getReadableDatabase().query("revision", null, "statut = ?",
                new String[]{Constantes.STATUT_MANQUEE}, null, null, "timestamp DESC, id DESC");
    }

    public double getScoreGlobal() {
        return ReglesPenalite.scoreGlobal(getMoyenne(), getTotalPenalites());
    }

    public int getObjectifQuotidienMinutes() {
        try (Cursor curseur = getReadableDatabase().rawQuery(
                "SELECT CAST(valeur AS INTEGER) FROM parametre WHERE cle = ?",
                new String[]{"objectif_quotidien"})) {
            return curseur.moveToFirst() && curseur.getInt(0) > 0
                    ? curseur.getInt(0) : ReglesPenalite.OBJECTIF_PAR_DEFAUT;
        }
    }

    public void setObjectifQuotidienMinutes(int minutes) {
        if (minutes <= 0) {
            throw new IllegalArgumentException("Objectif quotidien invalide");
        }
        ContentValues valeurs = new ContentValues();
        valeurs.put("cle", "objectif_quotidien");
        valeurs.put("valeur", Integer.toString(minutes));
        getWritableDatabase().insertWithOnConflict("parametre", null, valeurs,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void reinitialiserStatistiques() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("reponse_quiz", null, null);
            db.delete("score", null, null);
            db.delete("usage_quotidien", null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    static Calendar debutJour(long timestamp) {
        Calendar jour = Calendar.getInstance();
        jour.setTimeInMillis(timestamp);
        jour.set(Calendar.HOUR_OF_DAY, 0);
        jour.set(Calendar.MINUTE, 0);
        jour.set(Calendar.SECOND, 0);
        jour.set(Calendar.MILLISECOND, 0);
        return jour;
    }

    private static Calendar debutSemaine() {
        Calendar jour = debutJour(System.currentTimeMillis());
        int ecart = (jour.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        jour.add(Calendar.DAY_OF_YEAR, -ecart);
        return jour;
    }

    static String dateIso(long timestamp) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(timestamp));
    }}
