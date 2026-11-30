# plantia-relay

Cloudflare Worker qui garde les clés API de Plantia côté serveur. L'application ne contient **aucune clé**. Elle appelle ce relais avec le jeton Firebase de l'utilisateur ; le relais ajoute la bonne clé et transmet la requête telle quelle au fournisseur.

## Ce que fait le relais

| Route | Fournisseur | Compté dans le quota |
|---|---|---|
| `POST /gemini/v1beta/models/{model}:generateContent` | Google Gemini (modèles autorisés par `GEMINI_MODELS`) | oui (`gemini`) |
| `POST /plantnet/identify/all` | Pl@ntNet v2 | oui (`plantnet`) |
| `GET /perenual/species-list`, `GET /perenual/species/details/{id}` | Perenual | non |
| `GET /trefle/plants/search` | Trefle | non |
| `GET /health` | — | — |

Toute autre route renvoie 404 : le relais ne peut pas servir de proxy ouvert.

### Protections

- **Jeton Firebase obligatoire** : signature RS256, émetteur, audience et date d'expiration sont vérifiés. Les invités utilisent la connexion anonyme Firebase.
- **Quotas quotidiens** : par utilisateur (plus bas pour les invités) et globaux. Les compteurs sont stockés dans D1.
- **Comptes suspendus bloqués** sur les routes d'IA. Le relais lit le profil Firestore avec le jeton de l'utilisateur lui-même, donc il n'a besoin d'aucun secret Firebase.
- **Interrupteur d'urgence** : `RELAY_ENABLED=false` coupe toutes les routes.
- **Rien de sensible dans les journaux** : ni clé, ni jeton, ni image, ni uid en clair.

## Déployer

```bash
cd relay
npm install
npx wrangler login
npx wrangler d1 create plantia-usage          # copiez l'id dans wrangler.toml
npx wrangler d1 migrations apply plantia-usage --remote
npx wrangler secret put GEMINI_API_KEY        # répétez pour chaque secret ci-dessous
npx wrangler secret put PLANTNET_API_KEY
npx wrangler secret put PERENUAL_API_KEY
npx wrangler secret put TREFLE_API_KEY
npx wrangler secret put FIREBASE_PROJECT_ID
npm run deploy
```

Mettez ensuite l'adresse affichée (`https://plantia-relay.<compte>.workers.dev/`) dans `RELAY_URL`, dans le fichier `.env` de l'application.

> Utilisez une clé Gemini **sans facturation activée** : en cas d'abus, le quota gratuit s'épuise, mais aucune facture n'est possible.

## Développer en local

```bash
cp .dev.vars.example .dev.vars   # mettez-y vos clés de développement
npm run dev                      # écoute sur http://0.0.0.0:8787
npm test                         # tests vitest (fournisseurs simulés)
```

Depuis l'émulateur Android, mettez `RELAY_URL=http://10.0.2.2:8787/`. `DEV_ALLOW_UNAUTHENTICATED=true` désactive la vérification du jeton, **uniquement** pour les requêtes adressées à `localhost`, `127.0.0.1` ou `10.0.2.2`.
