# Plantia AI 🌿

> **EN —** Android app (Kotlin, Jetpack Compose) that identifies a plant from photos, assesses its health and gives a care guide. Gemini is grounded by Pl@ntNet and the two are cross-checked. Provider API keys never ship in the app: a Cloudflare Worker relay keeps them server-side, behind Firebase auth and daily quotas.

Plantia AI identifie une plante à partir d'une à quatre photos, évalue sa santé critère par critère et propose un guide d'entretien animé, propre à l'espèce. L'application est **gratuite**.

## Fonctionnalités

- **Identification fiable.** Pl@ntNet propose des espèces candidates, puis Gemini analyse les photos en s'appuyant dessus. Si les deux sources ne sont pas d'accord sur le genre, un second passage tranche, et l'app indique « double vérification », « source unique » ou « incertain ».
- **Diagnostic de santé expliqué.** Un score de vitalité justifié critère par critère, les problèmes détectés et des recommandations priorisées.
- **Guide d'entretien animé.** Arrosage, lumière, engrais, taille et rempotage, avec une illustration animée et un niveau d'intensité (texte + jauge). Les animations s'arrêtent si l'utilisateur a désactivé les animations du système.
- **Assistant botanique.** Un chat avec Gemini, contextualisé par la dernière plante analysée.
- **Honnêteté.** L'app n'invente jamais de résultat. Un échec s'affiche comme un échec, une santé non évaluée est signalée comme telle, une toxicité inconnue est dite inconnue, et les plantes d'exemple sont marquées « Exemple de démonstration ».
- **Historique local, favoris, export PDF**, thème clair ou sombre, mode invité ou compte Firebase.

## Architecture

```mermaid
flowchart LR
  App[App Android<br/>Compose · Room · Retrofit] -- jeton Firebase --> Relais[Cloudflare Worker<br/>vérifie le jeton + quota<br/>ajoute la clé]
  App -- compte ou invité anonyme --> Auth[Firebase Auth]
  App -- profil, compteur --> FS[(Firestore<br/>+ règles versionnées)]
  Relais --> Gemini[Gemini 2.5 Flash]
  Relais --> PlantNet[Pl@ntNet v2]
  Relais --> Perenual[Perenual]
  Relais --> Trefle[Trefle]
  Relais -- compte suspendu ? --> FS
  Relais --> D1[(D1 : quotas)]
  App --> iNat[iNaturalist<br/>photos, sans clé]
```

| Dossier | Rôle |
|---|---|
| `app/` | Application Android : Kotlin, Jetpack Compose, Material 3, Room (migrations versionnées), Retrofit / OkHttp, Firebase Auth et Firestore |
| `relay/` | Relais Cloudflare Worker en TypeScript, avec ses tests vitest — voir [relay/README.md](relay/README.md) |
| `firebase/` | Règles de sécurité Firestore et leurs tests sur l'émulateur |
| `docs/` | Documents de conception |

## Sécurité

- **Aucune clé de fournisseur dans l'APK ni dans le dépôt.** L'app ne connaît que l'adresse du relais (`RELAY_URL`). Gemini, Pl@ntNet, Perenual et Trefle sont appelés par le relais, qui garde les clés dans les secrets Cloudflare.
- **Chaque appel au relais porte un jeton Firebase vérifié** (signature, émetteur, audience, expiration). Les invités utilisent la connexion anonyme Firebase.
- **Le relais n'est pas un proxy ouvert** : seules quelques routes sont autorisées, avec des quotas par utilisateur et globaux, un interrupteur d'urgence et le blocage des comptes suspendus.
- **Règles Firestore testées.** Personne ne peut se donner les droits d'administrateur, lever sa propre suspension ou modifier son compteur à volonté. Les administrateurs sont listés à la main dans `admins/{uid}`.
- **Position approximative seulement.** Elle est arrondie à environ 11 km avant d'être envoyée à Gemini, et l'app ne demande pas la position précise.
- **La CI bloque tout secret commité** (gitleaks).

## Installation

**Prérequis :** Android Studio, Node.js 20+, un projet Firebase (Authentication avec les méthodes *E-mail* et *Anonyme* activées, et Firestore), un compte Cloudflare gratuit.

1. **Firebase** : placez votre `google-services.json` dans `app/` (il est ignoré par git), puis déployez les règles :
   ```bash
   cp .firebaserc.example .firebaserc   # renseignez l'id de votre projet
   npx firebase-tools deploy --only firestore:rules
   ```
2. **Relais** : suivez [relay/README.md](relay/README.md) pour le déployer, ou pour le lancer en local avec `npm run dev`.
3. **Application** : copiez `.env.example` en `.env`, puis renseignez `RELAY_URL` (par exemple `http://10.0.2.2:8787/` depuis l'émulateur). Ouvrez le projet dans Android Studio et lancez-le.

Sans relais configuré, l'application fonctionne avec les plantes d'exemple. Les fonctions d'IA expliquent alors qu'elles sont indisponibles.

## Tests

| Partie | Commande |
|---|---|
| App (unitaires + captures Roborazzi) | `./gradlew testDebugUnitTest` |
| Relais | `cd relay && npm test` |
| Règles Firestore | `cd firebase && npm test` (Java requis pour l'émulateur) |

## Feuille de route

- Firebase App Check (Play Integrity) vérifié par le relais
- Publication sur le Play Store : passage à `targetSdk` 35+ et identifiant d'application définitif
- Rappels d'arrosage

---

Pour compiler une APK pas à pas sous Windows, voir [BUILD.md](BUILD.md).
