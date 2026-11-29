/*
 * Projet : MyLingo
 * Fichier : DashboardActivity.java
 * Description : Tableau de bord des scores, de l’activité et des révisions
 * Responsable(s) :
 * - Zarria Abderrahman
 */
package com.emsi.mylingo;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public final class DashboardActivity extends AppCompatActivity {
    private static final String TAG = "MyLingo_Cycle";
    private static final String ETAT_FILTRE = "historique_filtre";
    private static final int[] OBJECTIFS = {5, 10, 15, 20, 30, 45, 60};
    private static final int[] LIBELLES_FILTRES = {
            R.string.dash_filter_all, R.string.dash_filter_week, R.string.dash_filter_best
    };

    private DatabaseHelper base;
    private Spinner objectifs;
    private HistoriqueAdapter historique;
    private DatabaseHelper.FiltreHistorique filtre = DatabaseHelper.FiltreHistorique.TOUS;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        setContentView(R.layout.activity_dashboard);
        setSupportActionBar(findViewById(R.id.toolbar));
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle(R.string.dashboard);
        base = new DatabaseHelper(this);
        if (etat != null) {
            filtre = DatabaseHelper.FiltreHistorique.values()[etat.getInt(ETAT_FILTRE)];
        }

        objectifs = findViewById(R.id.dashboard_goal);
        objectifs.setSaveEnabled(false);
        ArrayList<String> choix = new ArrayList<>();
        int objectif = base.getObjectifQuotidienMinutes();
        int position = 2;
        for (int i = 0; i < OBJECTIFS.length; i++) {
            choix.add(getString(R.string.stats_minutes, OBJECTIFS[i]));
            if (OBJECTIFS[i] == objectif) {
                position = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, choix);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        objectifs.setAdapter(adapter);
        objectifs.setSelection(position);
        objectifs.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View vue, int indice, long id) {
                int minutes = OBJECTIFS[indice];
                if (minutes != base.getObjectifQuotidienMinutes()) {
                    base.setObjectifQuotidienMinutes(minutes);
                }
                actualiserUsage();
            }

            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        historique = new HistoriqueAdapter();
        ListView liste = findViewById(R.id.dashboard_history);
        liste.setAdapter(historique);
        liste.setEmptyView(findViewById(R.id.dashboard_empty));
        findViewById(R.id.dashboard_filter).setOnClickListener(this::ouvrirFiltres);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "Dashboard onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "Dashboard onResume");
        MyLingoApp application = (MyLingoApp) getApplication();
        application.actualiserSeancesManquees();
        actualiserTout();
        int nouvelles = application.prendreAvertissement();
        if (nouvelles > 0) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.dash_discipline)
                    .setMessage(getString(R.string.dash_missed_warning, nouvelles,
                            nouvelles * ReglesPenalite.PENALITE_PAR_SEANCE_MANQUEE))
                    .setPositiveButton(android.R.string.ok, null).show();
        }
    }

    private void actualiserUsage() {
        ((MyLingoApp) getApplication()).enregistrerUsageEnCours();
        Date maintenant = new Date();
        texte(R.id.dashboard_date, DateFormat.getDateInstance(DateFormat.FULL, Locale.FRANCE)
                .format(maintenant));
        int secondes = base.getUsageDuJour(DatabaseHelper.dateIso(maintenant.getTime()));
        int minutes = secondes / 60;
        int objectif = base.getObjectifQuotidienMinutes();
        int objectifSecondes = objectif * 60;
        int pourcentage = Math.round(100f * secondes / objectifSecondes);
        texte(R.id.dashboard_today, getString(R.string.dash_today, minutes));
        texte(R.id.dashboard_goal_status, getString(R.string.dash_goal_progress, minutes, objectif, pourcentage));
        ProgressBar barre = findViewById(R.id.dashboard_progress);
        barre.setMax(objectifSecondes);
        barre.setProgress(Math.min(secondes, objectifSecondes));
        int[] semaine = base.getUsageSemaine();
        int total = 0;
        for (int i = 0; i < semaine.length; i++) {
            total += semaine[i];
            semaine[i] /= 60;
        }
        ((ActivityChartView) findViewById(R.id.dashboard_chart)).setData(semaine);
        texte(R.id.dashboard_week, getString(R.string.stats_minutes, total / 60));
        nombre(R.id.dashboard_streak, base.getJoursConsecutifs());
    }

    private void actualiserTout() {
        actualiserUsage();
        texte(R.id.dashboard_best, getString(R.string.stats_pct, base.getMeilleurScore()));
        texte(R.id.dashboard_worst, getString(R.string.stats_pct, base.getPireScore()));
        texte(R.id.dashboard_average, getString(R.string.stats_pct_decimal, base.getMoyenne()));
        nombre(R.id.dashboard_count, base.getNombreQuiz());
        nombre(R.id.dashboard_done, base.getNombreRevisionsFaites());
        nombre(R.id.dashboard_missed, base.getNombreRevisionsManquees());
        nombre(R.id.dashboard_pending, base.getNombreRevisionsAVenir());
        texte(R.id.dashboard_penalties, getString(R.string.stats_points, base.getTotalPenalites()));
        texte(R.id.dashboard_global, getString(R.string.stats_global_value, base.getScoreGlobal()));
        afficherHistorique();
    }

    private void ouvrirFiltres(View ancre) {
        PopupMenu menu = new PopupMenu(this, ancre);
        menu.inflate(R.menu.popup_historique);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.history_all) {
                filtre = DatabaseHelper.FiltreHistorique.TOUS;
            } else if (id == R.id.history_week) {
                filtre = DatabaseHelper.FiltreHistorique.SEMAINE;
            } else if (id == R.id.history_best) {
                filtre = DatabaseHelper.FiltreHistorique.MEILLEURS;
            } else {
                return false;
            }
            afficherHistorique();
            return true;
        });
        menu.show();
    }

    private void afficherHistorique() {
        historique.setNotifyOnChange(false);
        historique.clear();
        try (Cursor curseur = base.getHistoriqueScores(filtre)) {
            while (curseur.moveToNext()) {
                String langue = curseur.getString(curseur.getColumnIndexOrThrow("langue"));
                String lecon = curseur.getString(curseur.getColumnIndexOrThrow("lecon_titre"));
                if (lecon == null || lecon.trim().isEmpty()) {
                    lecon = getString(R.string.stats_all_lessons);
                }
                String detail = getString(R.string.dash_history_detail,
                        curseur.getInt(curseur.getColumnIndexOrThrow("score")),
                        curseur.getInt(curseur.getColumnIndexOrThrow("total")),
                        curseur.getInt(curseur.getColumnIndexOrThrow("pourcentage")),
                        curseur.getString(curseur.getColumnIndexOrThrow("date")));
                historique.add(new Ligne(getString(R.string.dash_history_title, langue, lecon), detail));
            }
        }
        historique.notifyDataSetChanged();
        ((Button) findViewById(R.id.dashboard_filter)).setText(getString(R.string.dash_filter_current,
                getString(LIBELLES_FILTRES[filtre.ordinal()])));
    }

    private void texte(int id, String texte) {
        ((TextView) findViewById(id)).setText(texte);
    }

    private void nombre(int id, int valeur) {
        texte(id, getString(R.string.stats_value, valeur));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.dashboard_reset) {
            new AlertDialog.Builder(this).setTitle(R.string.dash_reset)
                    .setMessage(R.string.dash_reset_confirm)
                    .setNegativeButton(R.string.no, null)
                    .setPositiveButton(R.string.yes, (dialogue, choix) -> {
                        ((MyLingoApp) getApplication()).enregistrerUsageEnCours();
                        base.reinitialiserStatistiques();
                        actualiserTout();
                    }).show();
            return true;
        }
        if (id == R.id.dashboard_menu_home || id == android.R.id.home) {
            startActivity(new Intent(this, AccueilActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        etat.putInt(ETAT_FILTRE, filtre.ordinal());
        super.onSaveInstanceState(etat);
    }

    @Override
    protected void onPause() {
        Log.d(TAG, "Dashboard onPause");
        super.onPause();
    }

    @Override
    protected void onStop() {
        Log.d(TAG, "Dashboard onStop");
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Log.d(TAG, "Dashboard onDestroy");
        base.close();
        super.onDestroy();
    }

    private static final class Ligne {
        final String titre;
        final String detail;

        Ligne(String titre, String detail) {
            this.titre = titre;
            this.detail = detail;
        }
    }

    private final class HistoriqueAdapter extends ArrayAdapter<Ligne> {
        HistoriqueAdapter() {
            super(DashboardActivity.this, R.layout.item_historique);
        }

        @Override
        public View getView(int position, View vue, ViewGroup parent) {
            if (vue == null) {
                vue = LayoutInflater.from(getContext()).inflate(R.layout.item_historique, parent, false);
            }
            Ligne ligne = getItem(position);
            ((TextView) vue.findViewById(R.id.history_title)).setText(ligne.titre);
            ((TextView) vue.findViewById(R.id.history_detail)).setText(ligne.detail);
            return vue;
        }
    }
}
