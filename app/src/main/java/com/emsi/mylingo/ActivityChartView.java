/*
 * Projet : MyLingo
 * Fichier : ActivityChartView.java
 * Description : Graphique hebdomadaire dessiné sur Canvas
 * Responsable(s) :
 * - Zarria Abderrahman
 */
package com.emsi.mylingo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import java.util.Calendar;

public final class ActivityChartView extends View {
    private final int[] minutes = new int[7];
    private final String[] jours;
    private final Paint peinture = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int accent;
    private final int barre;
    private final int texte;
    private final float unite;
    private int aujourdHui;
    private int maximum = 1;

    public ActivityChartView(Context contexte, AttributeSet attributs) {
        super(contexte, attributs);
        jours = getResources().getStringArray(R.array.dash_chart_days);
        accent = ContextCompat.getColor(contexte, R.color.primaire);
        barre = ContextCompat.getColor(contexte, R.color.stat_chart_bar);
        texte = ContextCompat.getColor(contexte, R.color.texte);
        unite = getResources().getDisplayMetrics().density;
        peinture.setTextAlign(Paint.Align.CENTER);
        peinture.setTextSize(13 * unite);
    }

    public void setData(int[] donnees) {
        maximum = 1;
        for (int i = 0; i < minutes.length; i++) {
            minutes[i] = i < donnees.length ? Math.max(0, donnees[i]) : 0;
            maximum = Math.max(maximum, minutes[i]);
        }
        aujourdHui = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7;
        setContentDescription(getContext().getString(R.string.dash_chart_summary,
                minutes[0], minutes[1], minutes[2], minutes[3], minutes[4], minutes[5], minutes[6]));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float colonne = getWidth() / 7f;
        float zero = getHeight() - 30 * unite;
        float hauteur = Math.max(0, zero - 28 * unite);
        float demiLargeur = Math.min(colonne * .32f, 20 * unite);
        for (int i = 0; i < minutes.length; i++) {
            float centre = (i + .5f) * colonne;
            float haut = zero - Math.max(3 * unite, hauteur * minutes[i] / maximum);
            peinture.setColor(i == aujourdHui ? accent : barre);
            canvas.drawRoundRect(centre - demiLargeur, haut,
                    centre + demiLargeur, zero, 6 * unite, 6 * unite, peinture);
            peinture.setColor(i == aujourdHui ? accent : texte);
            canvas.drawText(Integer.toString(minutes[i]), centre, haut - 6 * unite, peinture);
            canvas.drawText(jours[i], centre, zero + 22 * unite, peinture);
        }
    }
}
