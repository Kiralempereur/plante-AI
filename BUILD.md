# Compiler Plantia AI et l'installer sur votre téléphone

Ce guide part de zéro. Deux méthodes : **Android Studio** (la plus simple, recommandée)
et **ligne de commande** (un double-clic sur un script).

> ⚠️ **Important — version de Java.** L'outil de build Android (AGP) **ne fonctionne pas
> avec Java 25** (installé sur votre PC). Il faut le **JDK 21**, qui est déjà fourni dans
> Android Studio (dossier `jbr`). Les deux méthodes ci-dessous utilisent ce JDK 21.

---

## Vos clés API

Elles sont déjà en place dans le fichier `.env` à la racine du projet et sont injectées
automatiquement à la compilation (plugin *secrets*). Vous n'avez rien à configurer.

Le fichier `.env.example` (versionné) ne contient volontairement **que des placeholders** :
ne remettez jamais de vraies clés dedans.

---

## Méthode 1 — Android Studio (recommandée)

1. **Ouvrir le projet**
   - Lancez **Android Studio**.
   - `File > Open` → choisissez le dossier `plante AI`.
   - Laissez la synchronisation Gradle se terminer (barre de progression en bas). Android
     Studio télécharge tout seul ce qu'il faut et utilise son JDK 21 intégré.
   - Si une bannière propose de mettre à jour Gradle ou l'AGP, acceptez : Android Studio
     ajuste les versions automatiquement.

2. **Brancher le téléphone**
   - Sur le téléphone : `Paramètres > À propos` → tapez 7 fois sur **Numéro de build**
     pour activer le **mode développeur**.
   - `Paramètres > Options pour les développeurs` → activez **Débogage USB**.
   - Branchez le téléphone en USB, et acceptez la fenêtre « Autoriser le débogage USB ».
   - Le nom de l'appareil doit apparaître en haut d'Android Studio, dans le menu déroulant
     à côté du bouton ▶.

3. **Installer directement (le plus simple)**
   - Cliquez sur le bouton **▶ Run** (ou `Shift+F10`).
   - Android Studio compile, installe et lance l'app sur le téléphone.

4. **Ou : générer le fichier APK à partager**
   - `Build > Build App Bundle(s) / APK(s) > Build APK(s)`.
   - À la fin, cliquez sur **locate** dans la notification : l'APK est ici :
     `app/build/outputs/apk/debug/app-debug.apk`
   - Copiez ce fichier sur le téléphone (USB, Google Drive, etc.), ouvrez-le depuis un
     explorateur de fichiers, et autorisez « Installer des applications inconnues ».

---

## Méthode 2 — Ligne de commande (double-clic)

Tout est déjà préparé : le wrapper Gradle et un script prêt à l'emploi.

1. Dans l'explorateur Windows, ouvrez le dossier du projet.
2. Double-cliquez sur **`build-apk.bat`**.
   - Le script force le JDK 21 d'Android Studio et compile l'APK de debug.
   - Première exécution : quelques minutes (téléchargement des dépendances).
3. À la fin, l'APK se trouve ici :
   ```
   app\build\outputs\apk\debug\app-debug.apk
   ```

### Installer via USB avec adb (optionnel)
Téléphone branché + débogage USB activé (voir Méthode 1, étape 2), puis :
```
"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

### En cas d'erreur « SDK location not found »
Le fichier `local.properties` (déjà créé) indique le chemin du SDK. S'il manque, créez-le
à la racine avec :
```
sdk.dir=C:/Users/VOTRE_NOM/AppData/Local/Android/Sdk
```

### En cas d'erreur liée à Java / « 25.0.1 »
Cela veut dire que Gradle a utilisé Java 25 au lieu du JDK 21. Vérifiez que
`build-apk.bat` pointe bien vers le JDK d'Android Studio :
```
C:\Program Files\Android\Android Studio\jbr
```


### Choisir le JDK utilisé par Gradle
Le chemin du JDK dépend de chaque machine : il ne va pas dans le dépôt. Mettez-le dans
votre fichier Gradle personnel, `%USERPROFILE%\.gradle\gradle.properties` :
```
org.gradle.java.home=C:/Program Files/Android/Android Studio/jbr
```

### En cas d'erreur « Unable to establish loopback connection »
Sous Windows, Java n'arrive pas à créer ses sockets internes quand le nom d'utilisateur
contient un caractère spécial (une apostrophe, par exemple). Indiquez-lui un dossier
temporaire simple avant de lancer Gradle :
```
set JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:/tmp-nio
```
(créez d'abord le dossier `C:\tmp-nio`).

---

## Debug ou Release ?

- **Debug** (`app-debug.apk`) : signé automatiquement, installable tout de suite. **C'est
  celui qu'il vous faut** pour tester sur votre téléphone.
- **Release** (`assembleRelease`) : pour publier sur le Play Store. Sans clé de signature,
  le build retombe automatiquement sur la signature debug (configuré dans
  `app/build.gradle.kts`). Pour une vraie release signée, définissez les variables
  d'environnement `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

---

## Récapitulatif express

| Objectif | Action |
|----------|--------|
| Tester vite sur mon tél. | Android Studio → brancher le tél. → bouton ▶ |
| Obtenir un fichier .apk | `build-apk.bat` **ou** `Build > Build APK(s)` |
| Emplacement de l'APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Installer en USB | `adb install -r <chemin de l'APK>` |
