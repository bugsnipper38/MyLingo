# MyLingo

Responsable : Boukrim Hyba

Projet de TP1 Android à l’EMSI. L’accueil et les leçons sont fonctionnels. Quiz, Révisions, Résultat et Tableau de bord sont intégrés. Le vocabulaire est fictif et les favoris sont conservés dans l’état de l’écran pendant sa recréation.

## Arborescence

| Chemin depuis la racine MyLingo | Contenu |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | Les six activités et le point d’entrée. |
| `app/src/main/java/com/emsi/mylingo/` | Activités, modèle `Lecon` et clés des extras. |
| `app/src/main/res/layout/` | Interfaces XML et Toolbar commune. |
| `app/src/main/res/layout-land/activity_accueil.xml` | Accueil en paysage. |
| `app/src/main/res/menu/` | Menus de la Toolbar et raccourcis. |
| `app/src/main/res/values/` et `values-night/` | Textes, thème et palette. |
| `app/src/main/res/drawable/` | Icônes et fonds. |

## Lancement et APK

1. Dans Android Studio, ouvrez le dossier `MyLingo`, puis synchronisez Gradle. Utilisez le JDK embarqué et installez la plateforme Android SDK 37 si Android Studio le demande.
2. Sélectionnez la configuration `app` et un appareil ou émulateur sous Android 7.0 (API 24) ou ultérieur. Cliquez sur **Run**.
3. Pour générer l’APK, utilisez **Build → Build APK(s)**, ou **Build → Generate App Bundles or APKs → Generate APKs** selon la version de Studio. En terminal Windows, lancez `.gradlew.bat :app:assembleDebug`. L’APK de débogage se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

## Rotation et cycle de vie

1. Lancez l’accueil et sélectionnez **Espagnol**. Dans Logcat, filtrez avec `tag:MyLingo_Cycle`.
2. Faites pivoter l’appareil en paysage. L’accueil passe sur deux colonnes et le Spinner conserve **Espagnol**. Logcat affiche `onPause`, `onStop` et `onDestroy` pour l’ancienne instance, puis `onStart` et `onResume` pour la nouvelle.
3. Ouvrez **Leçons** et vérifiez le titre **Leçons - Espagnol**. Cherchez `voyage`, sélectionnez **Intermédiaire**, puis ouvrez la leçon. Cochez **Favori** et décochez-le pour vérifier le dialogue de confirmation.

## Dépôt GitHub

Créez un dépôt vide, puis exécutez les commandes suivantes depuis la racine de MyLingo après avoir remplacé l’adresse d’exemple.

    git init -b main
    git add .
    git commit -m "Ajoute les interfaces du TP1 MyLingo"
    git remote add origin https://github.com/VOTRE-COMPTE/MyLingo.git
    git push -u origin main

## Quiz et révisions

Responsable des écrans F3 et F4 : Ait Rai Salma.

| Table SQLite | Contenu |
| --- | --- |
| `score` | Un résultat par quiz terminé, avec score, total et pourcentage. |
| `reponse_quiz` | Type, leçon et réussite de chaque réponse, reliés au résultat. |
| `revision` | Séances classées par date et heure, avec ou sans rappel. |

- **Quiz.** Depuis Accueil, choisis une langue et ouvre **Quiz**. Les trois types sont la correspondance de mot, la phrase à trou à choix et la phrase à trou avec saisie. Vérifie le retour après validation et pivote l’appareil avant de continuer. Le quiz général contient jusqu’à dix questions. Depuis une leçon, il se limite au thème sélectionné. **Terminer** enregistre le score et les réponses, puis ouvre Résultat avec les extras.
- **Révisions.** Choisis une leçon et une date-heure future, puis utilise **Ajouter la séance**. Rouvre l’écran pour vérifier la persistance. Touche une séance pour la modifier ou la supprimer. **Planning conseillé** propose J+1, J+3 et J+7, à 18 h.
- **Notifications.** Coche le rappel et ajoute une séance future. Sur Android 13 ou plus, accepte l’autorisation pour tester la réception. Une notification ouvre les révisions de la langue et présélectionne la leçon. Les rappels approximatifs peuvent être différés par Android. En cas de refus, la séance reste en base.

### Fichiers F3 et F4

Chemins depuis la racine du projet Android.

- `app/src/main/java/com/emsi/mylingo/RevisionsActivity.java`
- `app/src/main/java/com/emsi/mylingo/QuizActivity.java`
- `app/src/main/java/com/emsi/mylingo/DatabaseHelper.java`
- `app/src/main/java/com/emsi/mylingo/BanqueQuestions.java`
- `app/src/main/java/com/emsi/mylingo/Question.java`
- `app/src/main/java/com/emsi/mylingo/NotificationHelper.java`
- `app/src/main/java/com/emsi/mylingo/RappelReceiver.java`
- `app/src/main/java/com/emsi/mylingo/Constantes.java`
- `app/src/main/res/layout/activity_revisions.xml`
- `app/src/main/res/layout/activity_quiz.xml`
- `app/src/main/res/menu/menu_revisions.xml`
- `app/src/main/res/menu/menu_quiz.xml`
- `app/src/main/res/menu/popup_seance.xml`
- `app/src/main/res/drawable/bg_option.xml`
- `app/src/main/res/drawable/bg_option_selected.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values-night/colors.xml`
- `app/src/main/AndroidManifest.xml`

## Résultat, tableau de bord et discipline

Responsable des écrans F5 et F6 : Zarria Abderrahman.

SQLite v2 conserve `score` et `reponse_quiz`. La migration de `revision` ajoute `statut`, `date_realisation` et `penalite` aux séances existantes, initialement planifiées. `usage_quotidien` cumule les secondes par date ISO et `parametre` conserve l’objectif quotidien. Le temps est mesuré au premier plan et réparti par jour.

- **Discipline.** Une séance devient **Faite** uniquement à sa date prévue. Termine un quiz de la leçon ce jour-là ou utilise **Marquer comme faite** dans **Mes révisions**. Un quiz général valide les séances du jour de la langue choisie. Après minuit, une séance toujours planifiée devient **Manquée** et vaut 5 points de pénalité. Le score global est la moyenne des pourcentages de quiz moins les pénalités, au minimum zéro.
- **Résultat.** Termine un quiz, vérifie le score et les corrections, active **Afficher seulement les erreurs**, puis pivote l’écran. **Partager mon résultat** ouvre le sélecteur Android. En dessous de 70 %, **Planifier une révision** s’affiche.
- **Tableau de bord.** Passe au moins une minute dans l’application, mets-la en arrière-plan et rouvre le tableau de bord. Vérifie l’activité du jour, le graphique, la série de jours et la progression. Change l’objectif, rouvre le tableau et vérifie la valeur. Le filtre **Meilleurs scores** affiche jusqu’à dix résultats triés par pourcentage.
- **Réinitialisation.** Dans le menu du tableau de bord, la confirmation efface les quiz, leurs réponses et le temps d’usage. Elle conserve les séances, leurs pénalités et l’objectif.
- **Migration.** Installe l’APK sur la version v1 avec la même signature. Vérifie que les révisions existantes apparaissent. Une séance déjà passée doit apparaître comme **Manquée**, avec une pénalité cumulée de cinq points par séance. Le tableau de bord affiche un avertissement à la première consultation dans la même session d’application.

### Chemins des fichiers F5 et F6

- `app/src/main/java/com/emsi/mylingo/ResultatActivity.java`
- `app/src/main/java/com/emsi/mylingo/DashboardActivity.java`
- `app/src/main/java/com/emsi/mylingo/MyLingoApp.java`
- `app/src/main/java/com/emsi/mylingo/ActivityChartView.java`
- `app/src/main/java/com/emsi/mylingo/ReglesPenalite.java`
- `app/src/main/java/com/emsi/mylingo/DatabaseHelper.java`
- `app/src/main/java/com/emsi/mylingo/Constantes.java`
- `app/src/main/java/com/emsi/mylingo/QuizActivity.java`
- `app/src/main/java/com/emsi/mylingo/RevisionsActivity.java`
- `app/src/main/java/com/emsi/mylingo/RappelReceiver.java`
- `app/src/main/res/layout/activity_resultat.xml`
- `app/src/main/res/layout/activity_dashboard.xml`
- `app/src/main/res/layout/item_historique.xml`
- `app/src/main/res/menu/menu_resultat.xml`
- `app/src/main/res/menu/menu_dashboard.xml`
- `app/src/main/res/menu/popup_historique.xml`
- `app/src/main/res/menu/popup_seance.xml`
- `app/src/main/res/drawable/bg_stat_card.xml`
- `app/src/main/res/drawable/ic_share.xml`
- `app/src/main/res/drawable/ic_trophy.xml`
- `app/src/main/res/drawable/ic_flame.xml`
- `app/src/main/res/drawable/ic_warning.xml`
- `app/src/main/res/drawable/ic_chart.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values-night/colors.xml`
- `app/src/main/AndroidManifest.xml`
