/*
 * Projet : MyLingo
 * Fichier : AccueilActivity.java
 * Description : Sélection de la langue et navigation principale
 * Responsable(s) :
 * - Boukrim Hyba
 */
package com.emsi.mylingo;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;

public class AccueilActivity extends AppCompatActivity {
    private static final String TAG = "MyLingo_Cycle";
    private static final String STATE_LANGUAGE = "position_langue";
    private Spinner language;
    private String[] languages;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_accueil);
        setSupportActionBar(findViewById(R.id.toolbar));
        setTitle(R.string.app_name);

        languages = getResources().getStringArray(R.array.languages);
        language = findViewById(R.id.language);
        language.setSaveEnabled(false);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, languages);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        language.setAdapter(adapter);
        language.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Log.d(TAG, Constantes.EXTRA_LANGUE + "=" + languages[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // La liste des langues est fixe.
            }
        });

        findViewById(R.id.lessons).setOnClickListener(v -> ouvrir(LeconsActivity.class));
        findViewById(R.id.quiz).setOnClickListener(v -> ouvrir(QuizActivity.class));
        findViewById(R.id.revisions).setOnClickListener(v -> ouvrir(RevisionsActivity.class));
        findViewById(R.id.dashboard).setOnClickListener(v -> ouvrir(DashboardActivity.class));
        findViewById(R.id.shortcuts).setOnClickListener(this::afficherRaccourcis);
    }

    private void ouvrir(Class<?> destination) {
        Intent intent = new Intent(this, destination);
        if (destination != DashboardActivity.class) {
            int position = Math.max(0, language.getSelectedItemPosition());
            intent.putExtra(Constantes.EXTRA_LANGUE, languages[position]);
        }
        startActivity(intent);
    }

    private void afficherRaccourcis(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.popup_accueil);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.lessons) {
                ouvrir(LeconsActivity.class);
            } else if (id == R.id.quiz) {
                ouvrir(QuizActivity.class);
            } else if (id == R.id.revisions) {
                ouvrir(RevisionsActivity.class);
            } else if (id == R.id.dashboard) {
                ouvrir(DashboardActivity.class);
            } else {
                return false;
            }
            return true;
        });
        menu.show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_accueil, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.about) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.about)
                    .setMessage(R.string.about_message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return true;
        }
        if (item.getItemId() == R.id.quit) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.quit)
                    .setMessage(R.string.quit_message)
                    .setNegativeButton(R.string.no, null)
                    .setPositiveButton(R.string.yes, (dialog, which) -> finish())
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putInt(STATE_LANGUAGE, language.getSelectedItemPosition());
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onRestoreInstanceState(Bundle state) {
        super.onRestoreInstanceState(state);
        language.setSelection(Math.max(0, state.getInt(STATE_LANGUAGE)));
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
