/*
 * Projet : MyLingo
 * Fichier : RevisionsActivity.java
 * Description : Planification, édition et rappels des séances
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;

import java.util.ArrayList;
import java.util.Calendar;

public final class RevisionsActivity extends AppCompatActivity {
    private static final String ETAT_DATE = "jour";
    private static final String ETAT_MINUTES = "minutes";
    private static final String ETAT_EDITION = "edition";
    private static final String ETAT_LECON = "lecon";
    private static final String ETAT_RAPPEL = "rappel";
    private static final int[] INTERVALLES = {1, 3, 7};

    private DatabaseHelper base;
    private final ArrayList<Seance> seances = new ArrayList<>();
    private final ActivityResultLauncher<String> permissionNotifications = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), autorisee -> {
                if (autorisee) {
                    try (Cursor curseur = base.getToutesLesRevisions()) {
                        while (curseur.moveToNext()) {
                            Seance seance = new Seance(curseur);
                            if (seance.rappel) {
                                NotificationHelper.planifier(this, seance.id, seance.timestamp);
                            }
                        }
                    }
                } else {
                    informer(R.string.revision_notification_permission);
                }
            });

    private ArrayAdapter<String> adapter;
    private Spinner lecons;
    private EditText date;
    private EditText heure;
    private CheckBox rappel;
    private Button enregistrer;
    private Button conseiller;
    private String langue;
    private Calendar jour;
    private int minutes = -1;
    private long edition = -1;
    private int leconChoisie;
    private String langueFormulaire;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        setContentView(R.layout.activity_revisions);
        setSupportActionBar(findViewById(R.id.toolbar));
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        langue = getIntent().getStringExtra(Constantes.EXTRA_LANGUE);
        if (langue == null) {
            langue = getString(R.string.anglais);
        }
        langueFormulaire = langue;
        setTitle(getString(R.string.revision_title, langue));
        base = new DatabaseHelper(this);
        lecons = findViewById(R.id.revision_lessons);
        date = findViewById(R.id.revision_date);
        heure = findViewById(R.id.revision_time);
        rappel = findViewById(R.id.revision_reminder);
        enregistrer = findViewById(R.id.revision_save);
        conseiller = findViewById(R.id.revision_suggest);
        ListView liste = findViewById(R.id.revision_list);
        lecons.setSaveEnabled(false);
        date.setSaveEnabled(false);
        heure.setSaveEnabled(false);
        rappel.setSaveEnabled(false);

        ArrayList<String> titres = new ArrayList<>();
        titres.add(getString(R.string.revision_choose));
        for (int id = 1; id <= BanqueQuestions.nombreLecons(); id++) {
            titres.add(BanqueQuestions.titre(this, id));
        }
        ArrayAdapter<String> choix = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, titres);
        choix.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        lecons.setAdapter(choix);

        int presel = getIntent().getIntExtra(Constantes.EXTRA_LECON_ID, 0);
        leconChoisie = presel >= 1 && presel < titres.size() ? presel : 0;
        if (etat != null) {
            leconChoisie = etat.getInt(ETAT_LECON, leconChoisie);
            minutes = etat.getInt(ETAT_MINUTES, -1);
            edition = etat.getLong(ETAT_EDITION, -1);
            rappel.setChecked(etat.getBoolean(ETAT_RAPPEL));
            if (etat.containsKey(ETAT_DATE)) {
                jour = Calendar.getInstance();
                jour.setTimeInMillis(etat.getLong(ETAT_DATE));
            }
            if (edition != -1) {
                try (Cursor curseur = base.getRevision(edition)) {
                    if (curseur.moveToFirst()) {
                        langueFormulaire = new Seance(curseur).langue;
                    } else {
                        edition = -1;
                    }
                }
            }
        }
        lecons.setSelection(leconChoisie);
        lecons.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View vue, int position, long id) {
                leconChoisie = position;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                leconChoisie = 0;
            }
        });

        date.setOnClickListener(v -> choisirDate());
        heure.setOnClickListener(v -> choisirHeure());
        enregistrer.setOnClickListener(v -> valider());
        conseiller.setOnClickListener(v -> proposerPlanning());
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        liste.setAdapter(adapter);
        liste.setEmptyView(findViewById(R.id.revision_empty));
        liste.setOnItemClickListener((parent, vue, position, id) ->
                ouvrirMenuSeance(vue, seances.get(position)));
        liste.setOnItemLongClickListener((parent, vue, position, id) -> {
            ouvrirMenuSeance(vue, seances.get(position));
            return true;
        });
        afficherFormulaire();
        recharger();
    }

    private void choisirDate() {
        Calendar selection = jour == null ? Calendar.getInstance() : jour;
        DatePickerDialog calendrier = new DatePickerDialog(this, (vue, annee, mois, numero) -> {
            jour = Calendar.getInstance();
            jour.clear();
            jour.set(annee, mois, numero);
            afficherFormulaire();
        }, selection.get(Calendar.YEAR), selection.get(Calendar.MONTH),
                selection.get(Calendar.DAY_OF_MONTH));
        calendrier.getDatePicker().setMinDate(System.currentTimeMillis());
        calendrier.show();
    }

    private void choisirHeure() {
        Calendar maintenant = Calendar.getInstance();
        int h = minutes < 0 ? maintenant.get(Calendar.HOUR_OF_DAY) : minutes / 60;
        int m = minutes < 0 ? maintenant.get(Calendar.MINUTE) : minutes % 60;
        new TimePickerDialog(this, (vue, heures, minute) -> {
            minutes = heures * 60 + minute;
            afficherFormulaire();
        }, h, m, true).show();
    }

    private void afficherFormulaire() {
        date.setText(jour == null ? "" : DatabaseHelper.formaterDate(jour.getTimeInMillis()));
        heure.setText(minutes < 0 ? "" : DatabaseHelper.formaterHeure(
                fixerHeure(Calendar.getInstance(), minutes)));
        enregistrer.setText(edition == -1 ? R.string.revision_add : R.string.revision_save);
        conseiller.setEnabled(edition == -1);
    }

    private void valider() {
        if (leconChoisie == 0 || jour == null || minutes < 0) {
            informer(R.string.revision_missing);
            return;
        }
        long timestamp = fixerHeure((Calendar) jour.clone(), minutes);
        if (timestamp <= System.currentTimeMillis()) {
            informer(R.string.revision_past);
            return;
        }
        if (edition == -1) {
            sauvegarder(timestamp);
        } else {
            confirmer(R.string.revision_edit_confirm, () -> sauvegarder(timestamp));
        }
    }

    private void sauvegarder(long timestamp) {
        if (timestamp <= System.currentTimeMillis()) {
            informer(R.string.revision_past);
            return;
        }
        String titre = BanqueQuestions.titre(this, leconChoisie);
        boolean avecRappel = rappel.isChecked();
        long id = edition;
        try {
            if (id == -1) {
                id = base.insererRevision(langueFormulaire, leconChoisie, titre, timestamp, avecRappel);
            } else {
                if (base.modifierRevision(id, langueFormulaire, leconChoisie,
                        titre, timestamp, avecRappel) == 0) {
                    informer(R.string.save_error);
                    reinitialiserFormulaire();
                    recharger();
                    return;
                }
                NotificationHelper.annuler(this, id);
            }
        } catch (SQLiteException erreur) {
            informer(R.string.save_error);
            return;
        }
        reinitialiserFormulaire();
        recharger();
        if (avecRappel) {
            programmerRappels(new long[]{id}, new long[]{timestamp});
        }
    }

    private void reinitialiserFormulaire() {
        edition = -1;
        langueFormulaire = langue;
        jour = null;
        minutes = -1;
        rappel.setChecked(false);
        afficherFormulaire();
    }

    private void recharger() {
        ((MyLingoApp) getApplication()).actualiserSeancesManquees();
        seances.clear();
        adapter.setNotifyOnChange(false);
        adapter.clear();
        try (Cursor curseur = base.getToutesLesRevisions()) {
            while (curseur.moveToNext()) {
                Seance seance = new Seance(curseur);
                if (langue.equals(seance.langue)) {
                    seances.add(seance);
                    adapter.add(getString(R.string.revision_row_status, seance.titre,
                            seance.date, seance.heure, getString(libelleStatut(seance.statut))));
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    private static int libelleStatut(String statut) {
        if (Constantes.STATUT_FAITE.equals(statut)) {
            return R.string.revision_done;
        }
        if (Constantes.STATUT_MANQUEE.equals(statut)) {
            return R.string.revision_missed;
        }
        return R.string.revision_pending;
    }

    @Override
    protected void onResume() {
        super.onResume();
        recharger();
    }

    private void ouvrirMenuSeance(View vue, Seance seance) {
        PopupMenu menu = new PopupMenu(this, vue);
        menu.inflate(R.menu.popup_seance);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.revision_mark_done) {
                if (base.marquerRevisionFaite(seance.id)) {
                    NotificationHelper.annuler(this, seance.id);
                } else {
                    informer(R.string.revision_only_today);
                }
                recharger();
                return true;
            }
            if (id == R.id.revision_edit) {
                if (!Constantes.STATUT_PLANIFIEE.equals(seance.statut)) {
                    informer(R.string.revision_locked);
                    return true;
                }
                edition = seance.id;
                langueFormulaire = seance.langue;
                leconChoisie = seance.leconId;
                lecons.setSelection(leconChoisie);
                jour = Calendar.getInstance();
                jour.setTimeInMillis(seance.timestamp);
                minutes = jour.get(Calendar.HOUR_OF_DAY) * 60 + jour.get(Calendar.MINUTE);
                rappel.setChecked(seance.rappel);
                afficherFormulaire();
                return true;
            }
            if (id == R.id.revision_delete) {
                confirmer(R.string.revision_delete_confirm, () -> supprimer(seance));
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void supprimer(Seance seance) {
        try {
            base.supprimerRevision(seance.id);
        } catch (SQLiteException erreur) {
            informer(R.string.save_error);
            return;
        }
        NotificationHelper.annuler(this, seance.id);
        if (edition == seance.id) {
            reinitialiserFormulaire();
        }
        recharger();
    }

    private void supprimerTout() {
        ArrayList<Long> ids = new ArrayList<>();
        try {
            SQLiteDatabase db = base.getWritableDatabase();
            db.beginTransaction();
            try {
                try (Cursor curseur = base.getToutesLesRevisions()) {
                    while (curseur.moveToNext()) {
                        ids.add(curseur.getLong(curseur.getColumnIndexOrThrow("id")));
                    }
                }
                base.supprimerToutesLesRevisions();
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (SQLiteException erreur) {
            informer(R.string.save_error);
            return;
        }
        for (long id : ids) {
            NotificationHelper.annuler(this, id);
        }
        reinitialiserFormulaire();
        recharger();
    }

    private void proposerPlanning() {
        if (leconChoisie == 0) {
            informer(R.string.revision_missing_lesson);
            return;
        }
        int lecon = leconChoisie;
        String titre = BanqueQuestions.titre(this, lecon);
        boolean avecRappel = rappel.isChecked();
        long[] dates = new long[INTERVALLES.length];
        ArrayList<String> libelles = new ArrayList<>();
        Calendar maintenant = Calendar.getInstance();
        for (int i = 0; i < dates.length; i++) {
            Calendar seance = (Calendar) maintenant.clone();
            seance.add(Calendar.DAY_OF_MONTH, INTERVALLES[i]);
            dates[i] = fixerHeure(seance, 18 * 60);
            libelles.add(getString(R.string.revision_schedule_slot,
                    DatabaseHelper.formaterDate(dates[i]), DatabaseHelper.formaterHeure(dates[i])));
        }
        confirmer(getString(R.string.revision_suggest_message, titre, TextUtils.join("\n", libelles)),
                () -> enregistrerPlanning(lecon, titre, dates, avecRappel));
    }

    private void enregistrerPlanning(int lecon, String titre, long[] dates, boolean avecRappel) {
        long[] ids = new long[dates.length];
        try {
            SQLiteDatabase db = base.getWritableDatabase();
            db.beginTransaction();
            try {
                for (int i = 0; i < dates.length; i++) {
                    ids[i] = base.insererRevision(langue, lecon, titre, dates[i], avecRappel);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (SQLiteException erreur) {
            informer(R.string.save_error);
            return;
        }
        recharger();
        if (avecRappel) {
            programmerRappels(ids, dates);
        }
    }

    private void programmerRappels(long[] ids, long[] dates) {
        if (NotificationHelper.autorisees(this)) {
            for (int i = 0; i < ids.length; i++) {
                NotificationHelper.planifier(this, ids[i], dates[i]);
            }
        } else if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permissionNotifications.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            informer(R.string.revision_notification_permission);
        }
    }

    private static long fixerHeure(Calendar calendrier, int minutes) {
        calendrier.set(Calendar.HOUR_OF_DAY, minutes / 60);
        calendrier.set(Calendar.MINUTE, minutes % 60);
        calendrier.set(Calendar.SECOND, 0);
        calendrier.set(Calendar.MILLISECOND, 0);
        return calendrier.getTimeInMillis();
    }

    private void informer(int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void confirmer(int message, Runnable action) {
        confirmer(getString(message), action);
    }

    private void confirmer(String message, Runnable action) {
        new AlertDialog.Builder(this).setMessage(message).setNegativeButton(R.string.no, null)
                .setPositiveButton(R.string.yes, (dialogue, choix) -> action.run()).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_revisions, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.revision_clear) {
            confirmer(R.string.revision_clear_confirm, this::supprimerTout);
            return true;
        }
        if (id == R.id.revision_home || id == android.R.id.home) {
            startActivity(new Intent(this, AccueilActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        if (jour != null) {
            etat.putLong(ETAT_DATE, jour.getTimeInMillis());
        }
        etat.putInt(ETAT_MINUTES, minutes);
        etat.putLong(ETAT_EDITION, edition);
        etat.putInt(ETAT_LECON, leconChoisie);
        etat.putBoolean(ETAT_RAPPEL, rappel.isChecked());
        super.onSaveInstanceState(etat);
    }

    @Override
    protected void onDestroy() {
        base.close();
        super.onDestroy();
    }

    private static final class Seance {
        final long id;
        final String langue;
        final int leconId;
        final String titre;
        final String date;
        final String heure;
        final long timestamp;
        final boolean rappel;
        final String statut;

        Seance(Cursor curseur) {
            id = curseur.getLong(curseur.getColumnIndexOrThrow("id"));
            langue = curseur.getString(curseur.getColumnIndexOrThrow("langue"));
            leconId = curseur.getInt(curseur.getColumnIndexOrThrow("lecon_id"));
            titre = curseur.getString(curseur.getColumnIndexOrThrow("lecon_titre"));
            date = curseur.getString(curseur.getColumnIndexOrThrow("date"));
            heure = curseur.getString(curseur.getColumnIndexOrThrow("heure"));
            timestamp = curseur.getLong(curseur.getColumnIndexOrThrow("timestamp"));
            rappel = curseur.getInt(curseur.getColumnIndexOrThrow("rappel")) == 1;
            statut = curseur.getString(curseur.getColumnIndexOrThrow("statut"));
        }
    }
}
