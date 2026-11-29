# AMPITAMBE CONNECT

Plateforme communautaire des élèves et étudiants originaires d'Ampitambe.
Dossier de conception complet : voir le document « Phase 1 : Analyse et conception ».

**État : Phase 2 (initialisation).** Le squelette démarre et communique de bout en bout. Les fonctionnalités
(inscription, fil, messagerie…) arrivent aux phases suivantes.

## Architecture retenue

| Élément | Hébergement | Remarque |
| --- | --- | --- |
| Frontend React + Vite | Vercel (ou autre hébergeur statique gratuit) | Voir la condition d'usage associatif de l'offre gratuite |
| Backend Java 21 + Spring Boot | Render, via `backend/Dockerfile` | Se met en veille après 15 min sans trafic |
| Base PostgreSQL | Supabase | 500 Mo, pause après 1 semaine d'inactivité |
| Fichiers | Supabase Storage (Phase 4) | Quota de 1 Go |
| Authentification | Spring Security + JWT (Phase 3) | Pas de Supabase Auth |

## Structure

```
backend/    Spring Boot (Maven), migrations Flyway dans src/main/resources/db/migration
frontend/   React + Vite + Tailwind, organisé par fonctionnalités (src/features)
compose.yaml  PostgreSQL + backend + frontend pour le développement local
.env.example  Variables d'environnement documentées
```

## Prérequis

- Java 21 et Maven 3.9+
- Node.js 22+ et npm
- Docker et Docker Compose (pour l'exécution locale complète et les tests d'intégration)

## Lancer en local avec Docker Compose

```bash
cp .env.example .env        # adapter DB_PASSWORD
docker compose up --build
```

- Application : http://localhost:3000 (la page d'accueil affiche « Serveur connecté »)
- API : http://localhost:8080/api/v1/public/ping et http://localhost:8080/actuator/health
- Swagger (profil dev) : http://localhost:8080/swagger-ui.html

## Lancer sans Docker pour le backend et le frontend

```bash
# 1. PostgreSQL local sur le port 5432 (base, utilisateur et mot de passe : ampitambe), ou : docker compose up db
# 2. Backend
cd backend && SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
# 3. Frontend (autre terminal) : /api est relayé vers http://localhost:8080
cd frontend && npm install && npm run dev      # http://localhost:5173
```

## Tests

```bash
cd backend  && mvn verify          # tests unitaires et web ; le test de démarrage utilise Testcontainers (Docker requis, sinon ignoré)
cd frontend && npm test && npm run lint && npm run build
```

## Déploiement (résumé, détails complets en Phase 9)

1. **Supabase** : créer le projet ; noter l'URL JDBC (connexion directe ou pooler en mode session, pas en mode transaction, à cause de Flyway) ; ne pas utiliser l'API REST de Supabase.
2. **Render** : nouveau Web Service depuis le dépôt GitHub, dossier racine `backend`, environnement Docker, plan gratuit. Variables : `SPRING_PROFILES_ACTIVE=prod`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `CORS_ALLOWED_ORIGINS` (URL Vercel). Chemin de santé : `/actuator/health`.
3. **Vercel** : importer le dépôt, dossier racine `frontend` (préréglage Vite). Dans `frontend/vercel.json`, remplacer `REMPLACER-PAR-VOTRE-SERVICE.onrender.com` par l'adresse du service Render : les appels `/api` sont relayés vers Render, ce qui garde le cookie de rafraîchissement du même site.
4. **Sonde de disponibilité** (gérée par l'administrateur) : un service gratuit de surveillance appelle `/actuator/health` environ toutes les 10 minutes pour éviter la mise en veille de Render et de la base.

## Conventions

- Aucun secret dans Git : `.env` est ignoré, les secrets de production se saisissent dans Render et Vercel.
- Chaque évolution du schéma = une nouvelle migration Flyway (`V2__...`), jamais de modification d'une migration déjà appliquée.
- Les erreurs de l'API suivent le format ProblemDetail avec un champ `code` stable, traduit côté frontend (français et malgache).
