/*
 * Projet : MyLingo
 * Fichier : DashboardActivity.java
 * Description : Écran réservé aux prochaines étapes
 * Responsable(s) :
 * - Boukrim Hyba
 */
package com.emsi.mylingo;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class DashboardActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_stub);
        setSupportActionBar(findViewById(R.id.toolbar));
        setTitle(R.string.dashboard);
        ((TextView) findViewById(R.id.stub_title)).setText(R.string.dashboard);
    }
}
