# Relais sécurisé des clés API et analyse fiable — Conception

- **Date :** 2026-11-30
- **Statut :** en attente de validation
- **Projet :** Plantia AI (Android, Kotlin + Jetpack Compose)

## 1. Intention

Le dépôt GitHub `plante-AI` devient public pour servir de vitrine (portfolio). L'application ira un jour sur le Play Store.

Aujourd'hui, les quatre clés (Gemini, Pl@ntNet, Perenual, Trefle) sont compilées dans `BuildConfig`. N'importe qui peut donc les extraire d'une APK en quelques minutes. Par ailleurs, quand une analyse échoue, l'app fabrique une fiche plausible et la présente comme une vraie analyse.

Ce projet vise trois choses :

1. **Plus aucune clé dans l'app ni dans le dépôt** : un relais Cloudflare Worker les garde et ajoute la clé à chaque appel.
2. **Une analyse honnête** : un échec s'affiche comme un échec, et l'app n'invente jamais de diagnostic, de score de santé ni de toxicité.
3. **Un dépôt présentable et sûr à rendre public** : règles Firestore versionnées, rôle admin et Premium non contournables, CI avec détection de secrets, README de portfolio.

## 2. Objectifs, non-objectifs, anti-objectifs

**Objectifs**
- L'APK de release ne contient aucune clé de fournisseur. `.env` ne contient plus que `RELAY_URL` et `SUPPORT_EMAIL`.
- Seule une instance de l'app connectée à Firebase (compte ou invité anonyme) peut utiliser le relais.
- Il y a un quota par utilisateur et par jour, un plafond global quotidien, et un interrupteur pour tout couper.
- Toute la logique d'analyse actuelle reste en Kotlin : Pl@ntNet → Gemini → vérification croisée → réconciliation → enrichissement Perenual/Trefle. Seules les adresses appelées changent.
- Les échecs (réseau, quota, plante non identifiée) arrivent jusqu'à l'utilisateur avec un message clair. La santé « non évaluée » se distingue d'un score.
- La mise à jour de l'app ne perd pas l'historique local des scans.
- Un nouveau venu peut cloner, lancer le relais en local et tester sans aucun secret du propriétaire.

**Non-objectifs (pour plus tard)**
- La vraie facturation Google Play et la vérification serveur des achats.
- Firebase App Check / Play Integrity. Il exige une app publiée sur le Play Store ; le relais est conçu pour l'ajouter plus tard (§4.6).
- Le passage à `targetSdk` 35/36, le renommage du paquet `com.aistudio…` et de l'espace de noms `com.example` : à faire au moment du Play Store.
- Le découpage des gros fichiers (`PlantiaRepository.kt` fait 1 666 lignes).
- L'intégration des 16 branches `ai/ux-…` (thème, typographie, écrans). C'est un chantier séparé, mais la CI de l'une d'elles est réutilisée (§7.3).
- Faire passer iNaturalist par le relais : son API ne demande pas de clé.
- Déplacer la logique d'analyse sur le serveur (approche « orchestrateur », §3).

**Anti-objectifs (échec même si « ça marche »)**
- Une clé, un identifiant de projet Firebase ou un email personnel qui se retrouve dans le dépôt ou dans l'APK.
- Une fiche inventée présentée comme une analyse réelle.
- Le relais utilisable comme proxy ouvert : n'importe quelle adresse, n'importe quel modèle, sans authentification.
- Une mise à jour qui efface l'historique des scans de l'utilisateur.

## 3. Approches envisagées

| Approche | Principe | Avantages | Inconvénients |
|---|---|---|---|
| **1. Relais sécurisé (retenue)** | Cloudflare Worker d'environ 150 lignes : il vérifie le jeton Firebase, contrôle le quota, ajoute la clé et transmet la requête telle quelle | Logique inchangée côté app ; le relais ne lit pas les images, donc il tient dans le plan gratuit (10 ms de calcul) ; gratuit | Les prompts restent dans l'app ; les photos partent deux fois (Pl@ntNet et Gemini), comme aujourd'hui |
| 2. Serveur orchestrateur | Tout le pipeline tourne sur le serveur ; l'app appelle « analyse cette plante » | Prompts cachés, une seule montée de photos, changement de modèle sans mise à jour | Environ 800 lignes à porter en TypeScript ; le traitement des images dépasse probablement le plan gratuit (5 $/mois) |
| 3. Firebase AI Logic + relais pour les API botaniques | Gemini via le SDK officiel de Firebase, un relais pour les trois autres | Rien à coder pour Gemini | Deux systèmes à maintenir ; App Check est quand même nécessaire pour être vraiment protégé |

**Choix du propriétaire : l'approche 1.** Elle retire toutes les clés avec peu de code et sans coût. Elle pourra évoluer vers l'approche 2 sans changer le contrat côté app : les routes du relais restent les mêmes.

## 4. Le relais (`relay/`)

### 4.1 Emplacement et outils
- Dossier `relay/` à la racine du dépôt : TypeScript, Cloudflare Workers, `wrangler`, tests avec `vitest` et `@cloudflare/vitest-pool-workers`.
- Dépendance d'exécution : `jose`, pour vérifier les JWT.
- Fichiers versionnés : `wrangler.toml`, `src/`, `test/`, `package.json`, `package-lock.json`, `.dev.vars.example`, `README.md`.
- Jamais versionné : `.dev.vars` (ajouté au `.gitignore`).

### 4.2 Routes autorisées (toutes les autres → 404)

| Route du relais | Méthode | Service appelé | Où va la clé |
|---|---|---|---|
| `/gemini/v1beta/models/{model}:generateContent` | POST | `https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` | en-tête `x-goog-api-key` |
| `/plantnet/identify/all` | POST (multipart) | `https://my.plantnet.org/api/v1/identify/all` (adresse actuelle de l'app ; la base est réglable par variable) | paramètre `api-key` |
| `/perenual/species-list` | GET | `https://perenual.com/api/species-list` | paramètre `key` |
| `/perenual/species/details/{id}` | GET | `https://perenual.com/api/species/details/{id}` | paramètre `key` |
| `/trefle/plants/search` | GET | `https://trefle.io/api/v1/plants/search` | paramètre `token` |

Règles communes :
- `{model}` doit figurer dans la variable `GEMINI_MODELS`, par défaut `gemini-2.5-flash`. `{id}` doit être un entier.
- Seuls des paramètres de requête précis sont transmis :
  - Pl@ntNet : `include-common-names`, `lang`, `nb-results` ;
  - Perenual : `q` ;
  - Trefle : `q`.
- Tout paramètre `key`, `api-key` ou `token` envoyé par l'app est retiré.
- Le corps de la requête est transmis en flux, sans être lu ni modifié. Taille maximale : 15 Mo (vérifiée sur `Content-Length`), sinon 413.
- La réponse du service est renvoyée telle quelle (statut, corps, `Content-Type`).

### 4.3 Authentification
- En-tête obligatoire `Authorization: Bearer <jeton d'identité Firebase>`, sinon 401.
- Vérification avec `jose` :
  - signature RS256 contre les clés publiques de `https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com` (`createRemoteJWKSet`, mises en cache par l'isolat) ;
  - `iss = https://securetoken.google.com/<FIREBASE_PROJECT_ID>` et `aud = <FIREBASE_PROJECT_ID>` ;
  - `exp` dans le futur et `sub` non vide.
- La méthode de connexion `firebase.sign_in_provider` distingue les **invités** (`anonymous`) des **comptes**.
- **Compte suspendu.** Pour les comptes, sur les routes Gemini et Pl@ntNet uniquement, le relais lit `users/{uid}` via l'API REST Firestore, avec le jeton de l'utilisateur lui-même (les règles l'y autorisent). Si `suspended == true` → 403 `{"error":"suspended"}`. Le résultat est gardé 5 minutes en mémoire de l'isolat. Un document absent ou une erreur de lecture laisse passer : l'objectif est de ne pas bloquer à tort.

### 4.4 Quotas et coupure d'urgence
- Base D1 `plantia-usage`, table :
  `usage(day TEXT, subject TEXT, bucket TEXT, n INTEGER, PRIMARY KEY(day, subject, bucket))`.
- **Ce qui est compté** : un compteur `gemini` (chaque appel Gemini) et un compteur `plantnet`. Perenual et Trefle ne sont pas comptés.
- **Ordre des opérations** : le compteur est incrémenté *avant* de transmettre, de façon atomique (`INSERT … ON CONFLICT DO UPDATE SET n = n + 1 RETURNING n`). Il n'est pas remboursé si le service échoue.
- **Limites** (variables d'environnement, valeurs de départ) :
  - invité : `QUOTA_GUEST_GEMINI=15`, `QUOTA_GUEST_PLANTNET=10` par jour ;
  - compte : `QUOTA_USER_GEMINI=60`, `QUOTA_USER_PLANTNET=40` par jour ;
  - global : `GLOBAL_DAILY_GEMINI=200`, `GLOBAL_DAILY_PLANTNET=450`. Le plafond Gemini doit rester **sous le quota journalier de la clé gratuite** (quelques centaines de requêtes par jour pour `gemini-2.5-flash`, à vérifier dans AI Studio). Sinon, c'est Google qui coupe, avec des erreurs moins claires. Le quota gratuit de Pl@ntNet est d'environ 500 par jour.
- **Dépassement** → 429 `{"error":"quota_exceeded","scope":"user"|"global"}`.
- **Coupure d'urgence** : `RELAY_ENABLED=false` → 503 `{"error":"disabled"}` sur toutes les routes.
- **Le jour** se calcule en UTC.

### 4.5 Configuration et secrets
- **Secrets** (`wrangler secret put`, jamais dans le dépôt) : `GEMINI_API_KEY`, `PLANTNET_API_KEY`, `PERENUAL_API_KEY`, `TREFLE_API_KEY`, `FIREBASE_PROJECT_ID`.
  - L'identifiant du projet Firebase n'est pas sensible en soi, mais il reste hors du dépôt public pour que le code soit générique.
- **Variables non secrètes** dans `wrangler.toml` : `GEMINI_MODELS`, les quotas, `RELAY_ENABLED`, `PLANTNET_BASE_URL`, la liaison D1. L'identifiant de la base D1 n'est pas sensible : il peut être versionné.
- **Développement local** : `npx wrangler dev`, avec les clés de développement dans `relay/.dev.vars` (ignoré par git ; modèle dans `.dev.vars.example`).
  - `DEV_ALLOW_UNAUTHENTICATED=true` désactive la vérification du jeton **uniquement** si le nom d'hôte de la requête est `localhost`, `127.0.0.1` ou `10.0.2.2` (l'émulateur Android). Un relais déployé ne peut donc jamais être ouvert par erreur.
- **Journaux** : route, statut, durée, et une empreinte courte de l'uid (8 premiers caractères d'un SHA-256). Jamais les corps de requête, les images, les jetons ni les clés.

### 4.6 Évolution prévue
Un en-tête optionnel `X-Firebase-AppCheck` sera vérifié de la même façon, avec les clés publiques d'App Check, quand l'app sera sur le Play Store. Il n'est pas implémenté maintenant : seul l'emplacement est prévu dans le code (un middleware de vérification).

### 4.7 Tests du relais (vitest, services externes simulés)
- 401 sans jeton ou avec un jeton invalide, expiré ou d'un autre projet.
- 404 pour une route ou un modèle non autorisé.
- La clé est bien ajoutée, et celle envoyée par l'app est retirée.
- Seuls les paramètres autorisés sont transmis.
- 413 au-delà de 15 Mo.
- 429 quand le quota utilisateur ou global est dépassé.
- 503 quand l'interrupteur est coupé.
- 403 pour un compte suspendu.
- Le contournement de développement est refusé sur un autre nom d'hôte que localhost.

## 5. Côté application

### 5.1 Configuration
- `.env.example` ne garde que `RELAY_URL=` (vide par défaut) et `SUPPORT_EMAIL=support@example.com`.
- Disparaissent de `.env.example`, du code et de `BuildConfig` : `GEMINI_API_KEY`, `PLANTNET_API_KEY`, `PERENUAL_API_KEY`, `TREFLE_API_KEY` et `ADMIN_EMAIL`.
- `RELAY_URL` se termine par `/`. En développement sur émulateur : `http://10.0.2.2:8787/`.
  - Le trafic en clair est autorisé uniquement pour `10.0.2.2` et `localhost`, via un `network_security_config` limité au build debug.

### 5.2 Jeton et connexion invité
- **Connexion anonyme.** `FirebaseAuthManager` gagne une fonction `ensureSignedIn()` : si personne n'est connecté, elle appelle `signInAnonymously()`.
- **Affichage.** Un utilisateur anonyme reste affiché comme **Invité** : `authStateFlow` renvoie `AuthState.Guest` quand `user.isAnonymous`.
  - Aucun document `users/{uid}` n'est créé pour un invité, et son compteur de scans n'est pas incrémenté.
- **Passage invité → compte.** Lors d'une inscription ou d'une connexion depuis un invité, l'app se connecte simplement au compte. Pas de fusion de compte : l'historique est local (Room) et ne dépend pas de l'uid.
- **Intercepteur `RelayAuthInterceptor`** (OkHttp) :
  - il appelle `ensureSignedIn()`, puis `getIdToken(false)`, et ajoute `Authorization: Bearer …` ;
  - sur une réponse 401, il force `getIdToken(true)` et réessaie **une** fois.
- **Un seul `OkHttpClient`** est partagé pour le relais (Gemini, Pl@ntNet, Perenual, Trefle), avec les délais actuels du client Gemini : connexion 20 s, écriture 60 s, lecture 90 s, total 120 s.

### 5.3 Appels
- **Gemini.** `GeminiApiService.generateContent` perd son paramètre `@Query("key")`. La base Retrofit devient `RELAY_URL + "gemini/"`, et le chemin `v1beta/models/gemini-2.5-flash:generateContent` ne change pas.
- **Les trois autres.** `PlantApisService` construit ses adresses sur le relais :
  - `RELAY_URL/plantnet/identify/all`
  - `RELAY_URL/perenual/species-list`
  - `RELAY_URL/perenual/species/details/{id}`
  - `RELAY_URL/trefle/plants/search`

  Il n'y a plus aucun paramètre de clé. iNaturalist reste en appel direct.
- **Relais indisponible.** Si `RELAY_URL` est vide ou Firebase non configuré, les fonctions d'IA renvoient une erreur `RelayNotConfiguredException` (« Analyse indisponible : service non configuré »). Les **exemples de démonstration** (les plantes d'exemple déjà présentes) continuent de fonctionner sans réseau.

### 5.4 Messages d'erreur
`AnalysisErrors.humanize` reconnaît :
- 429 `scope=user` → « Limite quotidienne d'analyses atteinte. Réessayez demain ou connectez-vous pour en avoir plus. » (cette seconde phrase seulement pour un invité) ;
- 429 `scope=global` et 503 `disabled` → « Le service d'analyse est temporairement indisponible. » ;
- 403 `suspended` → le message de suspension existant ;
- les erreurs réseau, en conservant les messages actuels.

## 6. Analyse honnête

- **Échec du pipeline.** Le `catch` général de `analyzePlantImages` renvoie `Result.failure(e)`, et non plus une fiche inventée.
  - Les messages passent par `AnalysisErrors.humanize`. L'écran de chargement affiche l'erreur avec « Réessayer ».
- **Aucune identification.** Si ni Gemini ni Pl@ntNet ne donnent de candidat (étape 4 actuelle), l'app renvoie `Result.failure(PlantNotIdentifiedException)` : « Impossible d'identifier cette plante. Essayez une photo plus nette, ou de la feuille ou de la fleur seule. »
- **Repli sur Pl@ntNet seul** (Gemini indisponible) : il est conservé, car c'est une vraie identification. Mais `healthAssessed = false`, et l'écran de résultat affiche « Santé non évaluée » au lieu d'un score. Le `healthScore = 90` fixé en dur disparaît.
- **Identification manuelle par nom** (`manuallyIdentifyPlant`) :
  - si Gemini échoue ou manque, on garde les vraies données Perenual/Trefle quand elles existent (avec `healthAssessed = false`) ;
  - sinon → `Result.failure`. Les trois appels à `generateUniversalFallbackAnalysis` disparaissent, ainsi que la fonction elle-même.
- **Chat.** Tout échec renvoie `Result.failure`. L'écran affiche une bulle d'erreur avec « Réessayer ». `getLocalBotanistResponse` est supprimée.
- **Toxicité inconnue.** Si aucune source ne la fournit : `toxicity = "Inconnue"` et `toxicityDetails = "Aucune source fiable. Par précaution, tenez la plante hors de portée des enfants et des animaux."`
  - Plus aucun texte du type « 100 % inoffensif » ou « sans aucun danger ».
  - Pour le basilic de démonstration : « Généralement considéré comme non toxique pour les humains, les chiens et les chats. »
- **Exemples de démonstration.** Les fiches issues d'un exemple portent `isDemo = true`, et l'écran de résultat affiche un bandeau « Exemple de démonstration ». Le délai artificiel de 1,8 s est conservé.
- **Position.** Latitude et longitude sont arrondies à 1 décimale (environ 11 km) avant d'aller dans le prompt, qui parle de « région approximative ».
  - `ACCESS_FINE_LOCATION` est retirée du manifeste, puisque le code n'utilise que `NETWORK_PROVIDER` et la position approximative.
- **Base Room (sans perte d'historique).**
  - Version 5 → 6, avec une vraie `Migration(5, 6)` :
    - `ALTER TABLE … ADD COLUMN healthAssessed INTEGER NOT NULL DEFAULT 1`
    - `ALTER TABLE … ADD COLUMN isDemo INTEGER NOT NULL DEFAULT 0`
  - `exportSchema = true`, avec le schéma exporté dans `app/schemas/` et versionné.
  - `fallbackToDestructiveMigration(dropAllTables = true)` est remplacé par `fallbackToDestructiveMigrationFrom(1, 2, 3, 4)`. Les très anciennes versions n'ont jamais eu de migration ; seules celles-là restent effaçables.
  - Un test de migration Room (`MigrationTestHelper`) vérifie le passage 5 → 6.

## 7. Durcissement Firebase et dépôt

### 7.1 Règles Firestore (`firebase/firestore.rules`, `firebase.json`)
- `.firebaserc` (qui contient l'identifiant du projet) est ignoré par git ; un `.firebaserc.example` est fourni.
- `users/{uid}` :
  - **lecture** : par soi-même ou par un admin. La lecture couvre la liste, nécessaire pour le panneau admin.
  - **création** : par soi-même seulement, avec exactement `uid`, `email`, `displayName`, `createdAt`, `scanCount == 0` et `suspended == false`. L'`email` doit être égal à `request.auth.token.email`.
  - **mise à jour** :
    - soit par soi-même, si **seul** `scanCount` change, **exactement de +1**, et que le compte n'est pas suspendu ;
    - soit par un admin, si **seul** `suspended` change.
  - **suppression** : interdite.
- `admins/{uid}` : lecture par soi-même seulement. Aucune écriture depuis l'app : le document est créé à la main dans la console Firebase.
- `isAdmin()` = connecté ET `exists(/databases/$(database)/documents/admins/$(request.auth.uid))`.
- Tout le reste est refusé.
- **Côté app** :
  - l'app ne lit et n'écrit plus le champ `isAdmin` dans `users/{uid}` (les champs `isAdmin` existants sont ignorés) ;
  - `AuthState.Authenticated.isAdmin` vient de l'existence de `admins/{uid}` ;
  - `ADMIN_EMAIL` disparaît.
- **Tests des règles** avec l'émulateur Firestore (`@firebase/rules-unit-testing`, dossier `firebase/test/`), exécutés en CI.

### 7.2 Premium
- **Dans les builds de release**, le bouton « Activer / Désactiver Premium » du profil est masqué, et l'écran Premium affiche « Bientôt disponible » à la place de l'achat.
- `SimulatedBillingManager` n'est utilisé qu'en debug (`BuildConfig.DEBUG`).
- La vraie facturation reste hors du périmètre (§2). Le chat (réservé au Premium) reste de toute façon limité par les quotas du relais.

### 7.3 Dépôt et portfolio
- **Premier commit** : le travail non commité actuel, tel quel (robustesse Gemini, écran scanner, écran Premium, échantillons, tests). Puis un commit séparé pour `SUPPORT_EMAIL`, le `.gitignore` et `.env.example`.
- **`gradle.properties`** : retirer `org.gradle.java.home`, qui est propre à une machine.
  - `BUILD.md` explique comment le mettre dans `%USERPROFILE%\.gradle\gradle.properties`.
  - Il décrit aussi le contournement Windows de l'erreur « Unable to establish loopback connection » quand le nom d'utilisateur contient une apostrophe : `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=D:/tmp-nio`.
- **CI** : partir du fichier `.github/workflows/android-ci.yml` de la branche `ai/ux-2026-09-21-step2-ci-full-diagnostics` (compilation, lint, tests unitaires, rapports), et y ajouter :
  - un job **gitleaks** (`gitleaks/gitleaks-action`) qui fait échouer la CI si un secret apparaît ;
  - un job **relay** : `npm ci` puis `npx vitest run` dans `relay/` ;
  - un job **firestore-rules** : tests des règles avec l'émulateur Firebase.
- **README.md** réécrit en français, avec un résumé en anglais en tête :
  - présentation, fonctionnalités, captures d'écran (générées par les tests Roborazzi existants ou fournies par le propriétaire) ;
  - un schéma d'architecture (Mermaid, ci-dessous) ;
  - une section **Sécurité** (comment les clés sont protégées) ;
  - l'installation : Firebase, relais, `.env` ;
  - la stack technique et la feuille de route.
  - Pas de licence ajoutée sans décision du propriétaire.

```mermaid
flowchart LR
  App[App Android] -- jeton Firebase --> Relais[Cloudflare Worker<br/>vérifie jeton + quota<br/>ajoute la clé]
  App -- connexion / invité --> Auth[Firebase Auth]
  App -- profil, compteur --> FS[(Firestore + règles)]
  Relais --> Gemini[Gemini]
  Relais --> PlantNet[Pl@ntNet]
  Relais --> Perenual[Perenual]
  Relais --> Trefle[Trefle]
  Relais -- suspension --> FS
  Relais --> D1[(D1 : quotas)]
  App --> iNat[iNaturalist<br/>sans clé]
```

## 8. Ordre de réalisation

Tout se fait sur une branche `feat/relais-securise`, avec des commits par étape, puis une pull request vers `main`. Les étapes 1 et 3 sont indépendantes ; la 2 dépend de la 1.

0. **Commiter le travail existant** (§7.3).
1. **Relais** : code, tests, déploiement (le déploiement dépend des actions du propriétaire, §9).
2. **App → relais** : intercepteur, connexion anonyme, suppression des clés, messages d'erreur.
3. **Analyse honnête** : migration Room, suppression des fiches inventées, toxicité, démonstration, position.
4. **Firebase** : règles et leurs tests, admin, Premium en release.
5. **Dépôt** : `gradle.properties`, `BUILD.md`, CI, README.

Chaque étape doit compiler (`assembleDebug`) et passer les tests unitaires avant la suivante.

## 9. Actions du propriétaire (impossibles pour Claude)

1. **Clés** :
   - changer les clés PlantNet, Perenual et Trefle (obligatoire : les anciennes ont fuité) ;
   - créer une nouvelle clé Gemini dans Google AI Studio, sur un projet **sans facturation**, pour qu'un abus ne puisse jamais coûter d'argent.
2. **Cloudflare** : créer un compte gratuit, puis lancer `npx wrangler login`.
   - Claude peut ensuite lancer `wrangler d1 create`, `wrangler secret put` (les valeurs sont tapées par le propriétaire) et `wrangler deploy`.
3. **Firebase (console)** :
   - activer la méthode de connexion **Anonyme** ;
   - créer le document `admins/<votre uid>` ;
   - installer la CLI Firebase et faire `firebase login`. Claude peut ensuite déployer les règles.
4. **Configuration locale** : renseigner `RELAY_URL` dans `.env` une fois le relais déployé.
5. **GitHub** : passer `plante-AI` en public, puis supprimer `plante-AI-archive`.

## 10. Laissé au constructeur
- **Adresse Pl@ntNet.** L'app appelle aujourd'hui `my.plantnet.org/api/v1/identify/all`. L'API documentée actuelle est `my-api.plantnet.org/v2/identify/all`.
  - Avant de câbler le relais, vérifier avec la nouvelle clé laquelle répond. Si l'ancienne ne répond plus, c'est que l'ancrage par Pl@ntNet ne fonctionnait plus en silence (l'app ignore l'échec et renvoie `null`).
  - Régler `PLANTNET_BASE_URL` en conséquence et adapter le modèle de réponse si la v2 diffère.
- La structure interne de `relay/src/` (routeur, middlewares) et le nom des classes Kotlin.
- La forme exacte des écrans d'erreur et du bandeau de démonstration, en respectant le thème existant.
- Le cache des clés publiques JWKS et la durée du cache de suspension, dans les limites du §4.3.
- Le découpage des commits à l'intérieur de chaque étape.

## 11. Décisions prises par Claude (à vérifier par le propriétaire)
- **Les invités gardent l'analyse IA** grâce à la connexion anonyme, avec un quota plus petit. C'est le comportement le plus proche de l'app actuelle, utilisable sans compte.
- **Valeurs de départ des quotas** (§4.4), réglables sans redéployer le code via les variables.
- **D1 plutôt que KV pour les compteurs** : KV gratuit est limité à 1 000 écritures par jour, D1 à 100 000.
- **Le relais lit la suspension avec le jeton de l'utilisateur**, plutôt qu'avec un compte de service Firebase. Il n'y a ainsi aucun secret Firebase supplémentaire à gérer.
- **L'admin est désigné par un document `admins/{uid}`**, pas par un email, pour qu'aucun email n'apparaisse dans les règles publiques.
- **README en français** avec un résumé en anglais ; **pas de licence** sans décision du propriétaire.
- **Les 16 branches `ai/ux`** sont laissées de côté, sauf la CI réutilisée.
