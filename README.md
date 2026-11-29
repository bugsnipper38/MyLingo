# MyLingo

Responsable : Boukrim Hyba

Projet de TP1 Android à l’EMSI. L’accueil et les leçons sont fonctionnels. Les écrans Quiz, Révisions, Tableau de bord et Résultat servent de points d’entrée pour les étapes suivantes. Le vocabulaire est fictif et les favoris sont conservés dans l’état de l’écran pendant sa recréation.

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
