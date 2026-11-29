/*
 * Projet : MyLingo
 * Fichier : BanqueQuestions.java
 * Description : Sélection des questions par langue et thème
 * Responsable(s) :
 * - Ait Rai Salma
 */
package com.emsi.mylingo;

import android.content.Context;
import android.content.res.Resources;

import java.util.ArrayList;

public final class BanqueQuestions {
    private static final int[] THEMES = {
            R.string.greetings, R.string.numbers, R.string.family,
            R.string.travel, R.string.colors, R.string.food
    };

    private BanqueQuestions() {
    }

    static int nombreLecons() {
        return THEMES.length;
    }

    static String titre(Context contexte, int leconId) {
        return leconId >= 1 && leconId <= THEMES.length
                ? contexte.getString(THEMES[leconId - 1]) : null;
    }

    static ArrayList<Question> questions(Context contexte, String langue, int leconId) {
        int vocabulaire = R.array.en_word;
        int phrases = R.array.quiz_en_examples;
        int nomLangue = R.string.quiz_language_en;
        int traduction = R.array.fr_word;
        if (langue.equals(contexte.getString(R.string.espagnol))) {
            vocabulaire = R.array.es_word;
            phrases = R.array.quiz_es_examples;
            nomLangue = R.string.quiz_language_es;
        } else if (langue.equals(contexte.getString(R.string.allemand))) {
            vocabulaire = R.array.de_word;
            phrases = R.array.quiz_de_examples;
            nomLangue = R.string.quiz_language_de;
        } else if (langue.equals(contexte.getString(R.string.italien))) {
            vocabulaire = R.array.it_word;
            phrases = R.array.quiz_it_examples;
            nomLangue = R.string.quiz_language_it;
        } else if (langue.equals(contexte.getString(R.string.francais))) {
            vocabulaire = R.array.fr_word;
            phrases = R.array.quiz_fr_examples;
            nomLangue = R.string.quiz_language_fr;
            traduction = R.array.en_word;
        }

        Resources ressources = contexte.getResources();
        String[] mots = ressources.getStringArray(vocabulaire);
        String[] traductions = ressources.getStringArray(traduction);
        String[] phrasesATrous = ressources.getStringArray(phrases);
        String[] indices = ressources.getStringArray(
                traduction == R.array.en_word ? R.array.quiz_en_hints : R.array.quiz_fr_hints);
        ArrayList<Question> banque = new ArrayList<>();
        for (int i = 0; i < THEMES.length; i++) {
            int theme = i + 1;
            if (leconId != -1 && leconId != theme) {
                continue;
            }
            String[] termes = mots[i].split("\\n");
            String[] sens = traductions[i].split("\\n");
            for (int j = 0; j < 4; j++) {
                Question.Type type = Question.Type.MOT_CORRESPONDANT;
                String enonce = contexte.getString(R.string.quiz_prompt_word, sens[j],
                        contexte.getString(nomLangue));
                if (j >= 2) {
                    type = j == 2 ? Question.Type.PHRASE_CHOIX : Question.Type.PHRASE_SAISIE;
                    int phraseIndex = 2 * i + j - 2;
                    enonce = contexte.getString(R.string.quiz_prompt_sentence,
                            phrasesATrous[phraseIndex], indices[phraseIndex]);
                }
                String[] options = type == Question.Type.PHRASE_SAISIE
                        ? new String[0] : new String[]{termes[0], termes[1], termes[2], termes[3]};
                banque.add(new Question(theme * 10 + j, type, enonce, options, termes[j], theme,
                        contexte.getString(R.string.quiz_explanation, termes[j], sens[j])));
            }
        }
        return banque;
    }
}
