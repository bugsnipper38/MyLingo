/*
 * Projet : MyLingo
 * Fichier : QuizActivity.java
 * Description : Quiz, correction et enregistrement des résultats
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public final class QuizActivity extends AppCompatActivity {
    private static final int LIMITE = 10;
    private static final int[] CHOIX = {
            R.id.quiz_choice_0, R.id.quiz_choice_1, R.id.quiz_choice_2, R.id.quiz_choice_3
    };
    private static final String ETAT_ORDRE = "ordre";
    private static final String ETAT_OPTIONS = "options";
    private static final String ETAT_REPONSES = "reponses";
    private static final String ETAT_INDEX = "index";
    private static final String ETAT_SCORE = "score";
    private static final String ETAT_BROUILLON = "brouillon";

    private final ArrayList<Question> questions = new ArrayList<>();
    private final ArrayList<String> reponses = new ArrayList<>();
    private ArrayList<Question> banque;
    private ArrayList<String> ordreOptions = new ArrayList<>();
    private DatabaseHelper base;
    private String langue;
    private int leconId;
    private int index;
    private int score;
    private boolean affichage;
    private EditText saisie;
    private RadioGroup groupe;
    private TextView retour;
    private Button action;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        setContentView(R.layout.activity_quiz);
        setSupportActionBar(findViewById(R.id.toolbar));
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        langue = getIntent().getStringExtra(Constantes.EXTRA_LANGUE);
        if (langue == null) {
            langue = getString(R.string.anglais);
        }
        leconId = getIntent().getIntExtra(Constantes.EXTRA_LECON_ID, -1);
        setTitle(getString(R.string.quiz_title, langue));
        base = new DatabaseHelper(this);
        banque = BanqueQuestions.questions(this, langue, leconId);
        saisie = findViewById(R.id.quiz_input);
        groupe = findViewById(R.id.quiz_options);
        retour = findViewById(R.id.quiz_feedback);
        action = findViewById(R.id.quiz_next);

        // Ces valeurs sont restaurées avec l’ordre des questions.
        saisie.setSaveEnabled(false);
        groupe.setSaveEnabled(false);
        for (int id : CHOIX) {
            findViewById(id).setSaveEnabled(false);
        }
        groupe.setOnCheckedChangeListener((group, id) -> actualiserValidation());
        saisie.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                actualiserValidation();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        action.setOnClickListener(v -> avancer());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmerSortie(false);
            }
        });

        if (etat != null && restaurer(etat)) {
            afficherQuestion(etat.getString(ETAT_BROUILLON, ""));
        } else {
            commencer();
        }
    }

    private void commencer() {
        questions.clear();
        ArrayList<Question> melange = new ArrayList<>(banque);
        Collections.shuffle(melange);
        EnumSet<Question.Type> types = EnumSet.noneOf(Question.Type.class);
        for (Question question : melange) {
            if (types.add(question.type)) {
                questions.add(question);
            }
        }
        melange.removeAll(questions);
        int restantes = Math.min(LIMITE - questions.size(), melange.size());
        questions.addAll(melange.subList(0, restantes));
        Collections.shuffle(questions);
        reponses.clear();
        index = 0;
        score = 0;
        ordreOptions = genererOptions();
        afficherQuestion("");
    }

    private ArrayList<String> genererOptions() {
        ArrayList<String> options = new ArrayList<>();
        if (!questions.isEmpty()) {
            options.addAll(Arrays.asList(questions.get(index).options));
            Collections.shuffle(options);
        }
        return options;
    }

    private boolean restaurer(Bundle etat) {
        ArrayList<Integer> ids = etat.getIntegerArrayList(ETAT_ORDRE);
        ArrayList<String> options = etat.getStringArrayList(ETAT_OPTIONS);
        ArrayList<String> sauvegardees = etat.getStringArrayList(ETAT_REPONSES);
        if (ids == null || ids.isEmpty() || options == null || sauvegardees == null) {
            return false;
        }
        Map<Integer, Question> parId = new HashMap<>();
        for (Question question : banque) {
            parId.put(question.id, question);
        }
        for (Integer id : ids) {
            Question question = parId.get(id);
            if (question == null) {
                return false;
            }
            questions.add(question);
        }
        index = etat.getInt(ETAT_INDEX);
        if (index < 0 || index >= questions.size()
                || sauvegardees.size() < index || sauvegardees.size() > index + 1
                || options.size() != questions.get(index).options.length) {
            return false;
        }
        reponses.addAll(sauvegardees);
        ordreOptions = options;
        score = etat.getInt(ETAT_SCORE);
        return true;
    }

    private void afficherQuestion(String brouillon) {
        affichage = true;
        TextView enonce = findViewById(R.id.quiz_prompt);
        TextView progression = findViewById(R.id.quiz_progress);
        ProgressBar barre = findViewById(R.id.quiz_bar);
        if (questions.isEmpty()) {
            enonce.setText(R.string.quiz_no_questions);
            groupe.setVisibility(View.GONE);
            saisie.setVisibility(View.GONE);
            action.setVisibility(View.GONE);
            progression.setVisibility(View.GONE);
            barre.setVisibility(View.GONE);
            affichage = false;
            return;
        }
        Question question = questions.get(index);
        boolean saisieLibre = question.type == Question.Type.PHRASE_SAISIE;
        boolean verrouillee = reponses.size() > index;
        String reponse = verrouillee ? reponses.get(index) : brouillon;
        enonce.setText(question.enonce);
        progression.setText(getString(R.string.quiz_progress, index + 1, questions.size()));
        barre.setMax(questions.size());
        barre.setProgress(index + (verrouillee ? 1 : 0));
        groupe.setVisibility(saisieLibre ? View.GONE : View.VISIBLE);
        saisie.setVisibility(saisieLibre ? View.VISIBLE : View.GONE);
        groupe.clearCheck();
        saisie.setText(saisieLibre ? reponse : "");
        saisie.setEnabled(!verrouillee);
        if (!saisieLibre) {
            for (int i = 0; i < CHOIX.length; i++) {
                RadioButton bouton = findViewById(CHOIX[i]);
                String option = ordreOptions.get(i);
                bouton.setText(option);
                bouton.setEnabled(!verrouillee);
                bouton.setBackgroundResource(verrouillee && correcte(question, option)
                        ? R.drawable.bg_option_selected : R.drawable.bg_option);
                if (option.equals(reponse)) {
                    groupe.check(bouton.getId());
                }
            }
        }
        retour.setVisibility(verrouillee ? View.VISIBLE : View.GONE);
        if (verrouillee) {
            retour.setText(correcte(question, reponse)
                    ? getString(R.string.quiz_feedback_right, question.explication)
                    : getString(R.string.quiz_feedback_wrong, question.reponseCorrecte, question.explication));
            if (saisieLibre && correcte(question, reponse)) {
                saisie.setBackgroundResource(R.drawable.bg_option_selected);
            }
        }
        if (saisieLibre && (!verrouillee || !correcte(question, reponse))) {
            saisie.setBackgroundResource(R.drawable.bg_option);
        }
        action.setText(verrouillee
                ? (index == questions.size() - 1 ? R.string.quiz_finish : R.string.quiz_next)
                : R.string.quiz_validate);
        affichage = false;
        actualiserValidation();
    }

    private void actualiserValidation() {
        if (!affichage && !questions.isEmpty()) {
            action.setEnabled(reponses.size() > index || !lireReponse().trim().isEmpty());
        }
    }

    private String lireReponse() {
        if (questions.get(index).type == Question.Type.PHRASE_SAISIE) {
            return saisie.getText().toString();
        }
        int id = groupe.getCheckedRadioButtonId();
        return id == View.NO_ID ? "" : ((RadioButton) findViewById(id)).getText().toString();
    }

    private static boolean correcte(Question question, String reponse) {
        return question.reponseCorrecte.equalsIgnoreCase(reponse.trim());
    }

    private void avancer() {
        if (reponses.size() == index) {
            String reponse = lireReponse().trim();
            if (reponse.isEmpty()) {
                return;
            }
            reponses.add(reponse);
            if (correcte(questions.get(index), reponse)) {
                score++;
            }
            getSystemService(InputMethodManager.class)
                    .hideSoftInputFromWindow(saisie.getWindowToken(), 0);
            afficherQuestion("");
        } else if (index + 1 < questions.size()) {
            index++;
            ordreOptions = genererOptions();
            afficherQuestion("");
        } else {
            terminer();
        }
    }

    private void terminer() {
        ArrayList<String> corrections = new ArrayList<>();
        String titre = BanqueQuestions.titre(this, leconId);
        long maintenant = System.currentTimeMillis();
        try {
            SQLiteDatabase db = base.getWritableDatabase();
            db.beginTransaction();
            try {
                long id = base.insererScore(langue, leconId, titre, score, questions.size(), maintenant);
                base.validerRevisionsDuJour(langue, leconId);
                for (int i = 0; i < questions.size(); i++) {
                    Question question = questions.get(i);
                    String reponse = reponses.get(i);
                    base.insererReponse(id, question.type.name(), question.leconId,
                            correcte(question, reponse));
                    corrections.add(getString(R.string.quiz_correction,
                            question.enonce, reponse, question.reponseCorrecte));
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (SQLiteException erreur) {
            Toast.makeText(this, R.string.save_error, Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent(this, ResultatActivity.class);
        intent.putExtra(Constantes.EXTRA_LANGUE, langue);
        intent.putExtra(Constantes.EXTRA_LECON_ID, leconId);
        intent.putExtra(Constantes.EXTRA_SCORE, score);
        intent.putExtra(Constantes.EXTRA_TOTAL, questions.size());
        intent.putStringArrayListExtra(Constantes.EXTRA_CORRECTIONS, corrections);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        ArrayList<Integer> ids = new ArrayList<>();
        for (Question question : questions) {
            ids.add(question.id);
        }
        etat.putIntegerArrayList(ETAT_ORDRE, ids);
        etat.putStringArrayList(ETAT_OPTIONS, ordreOptions);
        etat.putStringArrayList(ETAT_REPONSES, reponses);
        etat.putInt(ETAT_INDEX, index);
        etat.putInt(ETAT_SCORE, score);
        if (!questions.isEmpty()) {
            etat.putString(ETAT_BROUILLON, lireReponse());
        }
        super.onSaveInstanceState(etat);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_quiz, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.quiz_restart) {
            new AlertDialog.Builder(this).setTitle(R.string.quiz_restart)
                    .setMessage(R.string.quiz_restart_message)
                    .setNegativeButton(R.string.no, null)
                    .setPositiveButton(R.string.yes, (dialogue, choix) -> commencer()).show();
            return true;
        }
        if (id == R.id.quiz_abandon || id == android.R.id.home) {
            confirmerSortie(id == R.id.quiz_abandon);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmerSortie(boolean accueil) {
        new AlertDialog.Builder(this).setTitle(R.string.quiz_quit)
                .setMessage(R.string.quiz_quit_message).setNegativeButton(R.string.no, null)
                .setPositiveButton(R.string.yes, (dialogue, choix) -> {
                    if (accueil) {
                        startActivity(new Intent(this, AccueilActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                    }
                    finish();
                }).show();
    }

    @Override
    protected void onDestroy() {
        base.close();
        super.onDestroy();
    }
}
