/*
 * Projet : MyLingo
 * Fichier : ResultatActivity.java
 * Description : Récapitulatif, corrections et partage d’un résultat
 * Responsable(s) :
 * - Zarria Abderrahman
 */
package com.emsi.mylingo;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public final class ResultatActivity extends AppCompatActivity {
    private static final String ETAT_ERREURS = "erreurs";
    private String langue;
    private int leconId;
    private String lecon;
    private int score;
    private int total;
    private int pourcentage;
    private DatabaseHelper base;
    private CheckBox erreurs;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> corrections;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        setContentView(R.layout.activity_resultat);
        setSupportActionBar(findViewById(R.id.toolbar));
        setTitle(R.string.result);
        Intent entree = getIntent();
        langue = entree.getStringExtra(Constantes.EXTRA_LANGUE);
        if (langue == null || langue.trim().isEmpty()) {
            langue = getString(R.string.anglais);
        }
        leconId = entree.getIntExtra(Constantes.EXTRA_LECON_ID, -1);
        lecon = BanqueQuestions.titre(this, leconId);
        if (lecon == null) {
            lecon = getString(R.string.stats_all_lessons);
            leconId = -1;
        }
        total = Math.max(0, entree.getIntExtra(Constantes.EXTRA_TOTAL, 0));
        score = Math.max(0, Math.min(total, entree.getIntExtra(Constantes.EXTRA_SCORE, 0)));
        pourcentage = total == 0 ? 0 : Math.round(100f * score / total);
        corrections = entree.getStringArrayListExtra(Constantes.EXTRA_CORRECTIONS);
        if (corrections == null) {
            corrections = new ArrayList<>();
        }
        base = new DatabaseHelper(this);
        texte(R.id.result_score, getString(R.string.stats_score, score, total));
        String pct = getString(R.string.stats_pct, pourcentage);
        texte(R.id.result_percentage, pct);
        ((TextView) findViewById(R.id.result_message)).setText(pourcentage >= 80
                ? R.string.result_excellent : pourcentage >= 50 ? R.string.result_good : R.string.result_review);
        texte(R.id.result_language, langue);
        texte(R.id.result_lesson, lecon);
        texte(R.id.result_correct, getString(R.string.stats_value, score));
        texte(R.id.result_wrong, getString(R.string.stats_value, total - score));
        texte(R.id.result_pct_row, pct);
        texte(R.id.result_best, getString(R.string.stats_pct, base.getMeilleurScore()));
        findViewById(R.id.result_record).setVisibility(
                total > 0 && pourcentage == base.getMeilleurScore() && base.getDernierRecord()
                        ? View.VISIBLE : View.GONE);

        ListView liste = findViewById(R.id.result_list);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        liste.setAdapter(adapter);
        liste.setEmptyView(findViewById(R.id.result_empty));
        erreurs = findViewById(R.id.result_errors_only);
        erreurs.setSaveEnabled(false);
        erreurs.setChecked(etat != null && etat.getBoolean(ETAT_ERREURS));
        erreurs.setOnCheckedChangeListener((bouton, active) -> afficherCorrections());
        afficherCorrections();
        findViewById(R.id.result_share).setOnClickListener(v -> partager());
        findViewById(R.id.result_restart).setOnClickListener(v -> ouvrir(QuizActivity.class));
        View revision = findViewById(R.id.result_revision);
        revision.setVisibility(pourcentage < 70 ? View.VISIBLE : View.GONE);
        revision.setOnClickListener(v -> ouvrir(RevisionsActivity.class));
        findViewById(R.id.result_home).setOnClickListener(v -> accueil());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                accueil();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        ((MyLingoApp) getApplication()).actualiserSeancesManquees();
        TextView bandeau = findViewById(R.id.result_penalty);
        int manquees = base.getNombreRevisionsManquees();
        bandeau.setVisibility(manquees == 0 ? View.GONE : View.VISIBLE);
        if (manquees > 0) {
            bandeau.setText(getString(R.string.result_penalty, manquees,
                    base.getTotalPenalites(), base.getScoreGlobal()));
        }
    }

    private void texte(int id, String valeur) {
        ((TextView) findViewById(id)).setText(valeur);
    }

    private void afficherCorrections() {
        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (String ligne : corrections) {
            String[] parties = ligne.split("\\s+\\|\\s+", 3);
            boolean correcte = parties.length == 3 && parties[1].trim().equalsIgnoreCase(parties[2].trim());
            if (!erreurs.isChecked() || !correcte) {
                adapter.add(parties.length == 3
                        ? getString(R.string.result_correction_line, parties[0], parties[1], parties[2])
                        : ligne);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void partager() {
        Intent envoyer = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, getString(R.string.result_share_text,
                        score, total, pourcentage, langue, lecon));
        startActivity(Intent.createChooser(envoyer, getString(R.string.result_share_title)));
    }

    private void ouvrir(Class<?> destination) {
        startActivity(new Intent(this, destination)
                .putExtra(Constantes.EXTRA_LANGUE, langue)
                .putExtra(Constantes.EXTRA_LECON_ID, leconId));
        if (destination == QuizActivity.class) {
            finish();
        }
    }

    private void accueil() {
        startActivity(new Intent(this, AccueilActivity.class)
                .putExtra(Constantes.EXTRA_LANGUE, langue)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_resultat, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.result_dashboard) {
            startActivity(new Intent(this, DashboardActivity.class));
            return true;
        }
        if (id == R.id.result_menu_home) {
            accueil();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        etat.putBoolean(ETAT_ERREURS, erreurs.isChecked());
        super.onSaveInstanceState(etat);
    }

    @Override
    protected void onDestroy() {
        base.close();
        super.onDestroy();
    }
}
