/*
 * Projet : MyLingo
 * Fichier : LeconsActivity.java
 * Description : Affichage, filtrage et sélection des leçons
 * Responsable(s) :
 * - Boukrim Hyba
 */
package com.emsi.mylingo;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;

public class LeconsActivity extends AppCompatActivity {
    private static final String STATE_SELECTED = "lecon_selectionnee";
    private static final String STATE_FAVORITES = "favoris";
    private static final int[] THEMES = {
            R.string.greetings, R.string.numbers, R.string.family,
            R.string.travel, R.string.colors, R.string.food
    };
    private static final Lecon.Niveau[] NIVEAUX = {
            Lecon.Niveau.DEBUTANT, Lecon.Niveau.DEBUTANT, Lecon.Niveau.DEBUTANT,
            Lecon.Niveau.INTERMEDIAIRE, Lecon.Niveau.DEBUTANT, Lecon.Niveau.INTERMEDIAIRE
    };

    private final ArrayList<Lecon> lecons = new ArrayList<>();
    private final ArrayList<Lecon> visibles = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ArrayAdapter<String> adapter;
    private EditText search;
    private RadioGroup levels;
    private ListView list;
    private CheckBox favorite;
    private Lecon selection;
    private OnBackPressedCallback retourAuxThemes;
    private String langue;
    private Locale langueAudio;
    private TextToSpeech synthese;
    private Integer statutSynthese;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_lecons);
        setSupportActionBar(findViewById(R.id.toolbar));
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        langue = getIntent().getStringExtra(Constantes.EXTRA_LANGUE);
        if (langue == null) {
            langue = getString(R.string.anglais);
        }
        setTitle(getString(R.string.lessons_title, langue));

        initialiserLecons();
        synthese = new TextToSpeech(this, statut -> statutSynthese = statut);
        if (state != null) {
            ArrayList<Integer> favoris = state.getIntegerArrayList(STATE_FAVORITES);
            int selectedId = state.getInt(STATE_SELECTED);
            for (Lecon lecon : lecons) {
                lecon.favori = favoris != null && favoris.contains(lecon.id);
                if (lecon.id == selectedId) {
                    selection = lecon;
                }
            }
        }

        search = findViewById(R.id.search);
        levels = findViewById(R.id.levels);
        list = findViewById(R.id.lesson_list);
        favorite = findViewById(R.id.favorite);
        favorite.setSaveEnabled(false);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_activated_1);
        list.setAdapter(adapter);
        list.setEmptyView(findViewById(R.id.empty_lessons));
        list.setOnItemClickListener((parent, view, position, id) -> {
            selection = visibles.get(position);
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(search.getWindowToken(), 0);
            search.clearFocus();
            afficherSelection();
        });
        retourAuxThemes = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                revenirAuxThemes();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, retourAuxThemes);
        findViewById(R.id.back_to_lessons).setOnClickListener(v -> revenirAuxThemes());
        favorite.setOnClickListener(v -> modifierFavori());
        findViewById(R.id.take_quiz).setOnClickListener(v -> ouvrir(QuizActivity.class));
        findViewById(R.id.plan_revision).setOnClickListener(v -> ouvrir(RevisionsActivity.class));
        rafraichir();
    }

    @Override
    protected void onPostCreate(Bundle state) {
        super.onPostCreate(state);
        // Les vues ont déjà retrouvé leurs valeurs sauvegardées.
        rafraichir();
        levels.setOnCheckedChangeListener((group, id) -> rafraichir());
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                rafraichir();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void initialiserLecons() {
        int mots = R.array.fr_word;
        int exemples = R.array.fr_example;
        int traductions = R.array.en_word;
        langueAudio = Locale.FRANCE;
        if (langue.equals(getString(R.string.anglais))) {
            langueAudio = Locale.UK;
            mots = R.array.en_word;
            exemples = R.array.en_example;
            traductions = R.array.fr_word;
        } else if (langue.equals(getString(R.string.espagnol))) {
            langueAudio = Locale.forLanguageTag("es-ES");
            mots = R.array.es_word;
            exemples = R.array.es_example;
            traductions = R.array.fr_word;
        }

        if (langue.equals(getString(R.string.allemand))) {
            langueAudio = Locale.GERMANY;
            mots = R.array.de_word;
            exemples = R.array.de_example;
            traductions = R.array.fr_word;
        } else if (langue.equals(getString(R.string.italien))) {
            langueAudio = Locale.ITALY;
            mots = R.array.it_word;
            exemples = R.array.it_example;
            traductions = R.array.fr_word;
        }

        String[] vocabulaire = getResources().getStringArray(mots);
        String[] traduction = getResources().getStringArray(traductions);
        String[] exemple = getResources().getStringArray(exemples);
        for (int i = 0; i < THEMES.length; i++) {
            lecons.add(new Lecon(i + 1, getString(THEMES[i]), vocabulaire[i],
                    traduction[i], exemple[i], NIVEAUX[i]));
        }
    }

    private void rafraichir() {
        String terme = normaliser(search.getText().toString().trim());
        int niveau = levels.getCheckedRadioButtonId();
        visibles.clear();
        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (Lecon lecon : lecons) {
            boolean niveauCorrespond =
                    (niveau != R.id.beginner && niveau != R.id.intermediate)
                    || (niveau == R.id.beginner && lecon.niveau == Lecon.Niveau.DEBUTANT)
                    || (niveau == R.id.intermediate && lecon.niveau == Lecon.Niveau.INTERMEDIAIRE);
            if (niveauCorrespond && normaliser(lecon.theme).contains(terme)) {
                visibles.add(lecon);
                adapter.add(lecon.theme);
            }
        }

        adapter.notifyDataSetChanged();
        int position = visibles.indexOf(selection);
        list.clearChoices();
        if (position == -1) {
            selection = null;
        } else {
            list.setItemChecked(position, true);
        }
        afficherSelection();
    }

    private static String normaliser(String texte) {
        return Normalizer.normalize(texte.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private void afficherSelection() {
        boolean active = selection != null;
        int catalogue = active ? View.GONE : View.VISIBLE;
        search.setVisibility(catalogue);
        findViewById(R.id.lesson_filters).setVisibility(catalogue);
        findViewById(R.id.lesson_catalog).setVisibility(catalogue);
        findViewById(R.id.back_to_lessons).setVisibility(active ? View.VISIBLE : View.GONE);
        findViewById(R.id.lesson_detail).setVisibility(active ? View.VISIBLE : View.GONE);
        retourAuxThemes.setEnabled(active);
        findViewById(R.id.details).setVisibility(active ? View.VISIBLE : View.GONE);
        findViewById(R.id.take_quiz).setEnabled(active);
        findViewById(R.id.plan_revision).setEnabled(active);
        if (active) {
            ((TextView) findViewById(R.id.selected_theme)).setText(selection.theme);
            int niveau = selection.niveau == Lecon.Niveau.DEBUTANT
                    ? R.string.beginner : R.string.intermediate;
            ((TextView) findViewById(R.id.selected_context))
                    .setText(getString(R.string.lesson_context, langue, getString(niveau)));
            afficherVocabulaire();
            ((TextView) findViewById(R.id.value_example)).setText(selection.exemple);
            favorite.setChecked(selection.favori);
        }
    }

    private void revenirAuxThemes() {
        selection = null;
        if (synthese != null) {
            synthese.stop();
        }
        rafraichir();
    }

    private void afficherVocabulaire() {
        LinearLayout liste = findViewById(R.id.vocabulaire);
        liste.removeAllViews();
        String[] mots = selection.vocabulaire.split("\n");
        String[] traductions = selection.traduction.split("\n");
        for (int i = 0; i < mots.length; i++) {
            String mot = mots[i];
            View ligne = getLayoutInflater().inflate(R.layout.item_vocabulaire, liste, false);
            ((TextView) ligne.findViewById(R.id.word)).setText(mot);
            ((TextView) ligne.findViewById(R.id.word_translation)).setText(traductions[i]);
            View ecouter = ligne.findViewById(R.id.speak_word);
            ecouter.setContentDescription(getString(R.string.voice_word, mot));
            ecouter.setOnClickListener(v -> prononcer(mot));
            liste.addView(ligne);
        }
        findViewById(R.id.lesson_detail_scroll).scrollTo(0, 0);
    }

    private void prononcer(String mot) {
        if (statutSynthese == null) {
            Toast.makeText(this, R.string.voice_loading, Toast.LENGTH_SHORT).show();
            return;
        }
        if (statutSynthese != TextToSpeech.SUCCESS
                || synthese.setLanguage(langueAudio) < TextToSpeech.LANG_AVAILABLE
                || synthese.speak(mot, TextToSpeech.QUEUE_FLUSH, null, mot) == TextToSpeech.ERROR) {
            Toast.makeText(this, R.string.voice_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onStop() {
        if (synthese != null) {
            synthese.stop();
        }
        super.onStop();
    }

    private void modifierFavori() {
        Lecon lecon = selection;
        if (lecon == null) {
            return;
        }
        if (favorite.isChecked()) {
            lecon.favori = true;
            rafraichir();
            return;
        }

        favorite.setChecked(true);
        new AlertDialog.Builder(this)
                .setTitle(R.string.remove_favorite)
                .setMessage(R.string.remove_message)
                .setNegativeButton(R.string.no, null)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    lecon.favori = false;
                    rafraichir();
                })
                .show();
    }

    private void ouvrir(Class<?> destination) {
        if (selection != null) {
            Intent intent = new Intent(this, destination);
            intent.putExtra(Constantes.EXTRA_LANGUE, langue);
            intent.putExtra(Constantes.EXTRA_LECON_ID, selection.id);
            intent.putExtra(Constantes.EXTRA_LECON_TITRE, selection.theme);
            startActivity(intent);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_lecons, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home && selection != null) {
            revenirAuxThemes();
            return true;
        }
        if (id == R.id.home || id == android.R.id.home) {
            finish();
            return true;
        }
        if (id == R.id.more_content) {
            simulerChargement();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void simulerChargement() {
        View loading = findViewById(R.id.loading);
        View error = findViewById(R.id.connection_error);
        handler.removeCallbacksAndMessages(null);
        loading.setVisibility(View.VISIBLE);
        error.setVisibility(View.GONE);
        handler.postDelayed(() -> {
            loading.setVisibility(View.GONE);
            error.setVisibility(View.VISIBLE);
        }, 2000);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        ArrayList<Integer> favoris = new ArrayList<>();
        for (Lecon lecon : lecons) {
            if (lecon.favori) {
                favoris.add(lecon.id);
            }
        }
        state.putIntegerArrayList(STATE_FAVORITES, favoris);
        if (selection != null) {
            state.putInt(STATE_SELECTED, selection.id);
        }
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        if (synthese != null) {
            synthese.shutdown();
        }
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
