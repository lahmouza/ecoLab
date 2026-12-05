# EcoLab — Choix de conception

> Journal des décisions importantes : **choix**, **justification**, **alternative écartée**.
> Mis à jour à chaque étape (voir [ROADMAP.md](ROADMAP.md)).

---

## Choix globaux

| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| G1 | **Monorepo** (`backend/` + `frontend/`) | Un seul `git clone` ; une évolution d'API et son écran dans le même commit ; un seul `docker-compose`. | 2 dépôts : réaliste en grande équipe, trop lourd en solo. |
| G2 | **SPA Angular + API REST** séparées | Architecture standard des applis métier en ESN ; back réutilisable par d'autres clients ; chaque partie testable seule. | Thymeleaf (rendu serveur) : plus simple mais l'offre demande Angular et l'UI est moins interactive. |
| G3 | **Spring Boot** | Standard chez Schneider / Sopra / Capgemini / Thales ; sécurité, `@Scheduled`, JPA inclus. | Node/Express, .NET : moins présents dans les offres visées. |
| G4 | **PostgreSQL** | Données relationnelles (users ↔ plannings ↔ équipements, N–N) ; open source ; bon sur les requêtes par plage de dates. | MongoDB (relations mal adaptées) ; H2 (comportement différent de la prod, masque des bugs). |

---

## Étape 0 — Mise en place

### Outillage & Git
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 0.1 | Angular CLI global | Commande `ng` disponible partout ; le projet embarque ensuite sa propre version. | `npx @angular/cli` : valable aussi. |
| 0.2 | Git dès le début + Conventional Commits | L'historique fait partie du livrable ; filet de sécurité ; historique lisible. | Init à la fin / messages libres. |
| 0.3 | `.gitignore` : `target/`, `node_modules/`, `dist/`, `.env`, IDE | Fichiers générés = reconstruits ; **secrets jamais dans Git** (historique permanent). | — |

### Base de données (Docker Compose)
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 0.4 | Postgres **dans Docker** | Environnement reproductible, démarrage/suppression en une commande, prépare la conteneurisation complète. | Installation Windows native : service permanent, difficile à réinitialiser. |
| 0.5 | **Docker Compose** | Configuration déclarative et versionnée ; on y ajoutera back et front. | `docker run` avec de longues options. |
| 0.6 | Image **`postgres:16` (version fixée)** | Pas de changement de version majeure surprise qui rendrait le volume incompatible. | `latest`. |
| 0.7 | **Volume nommé** `ecolab-data` | Données conservées entre redémarrages ; pas de problème de droits sous Windows. | Bind mount `./data` ; pas de volume. |
| 0.8 | Identifiants en clair | Acceptable **en dev local uniquement** (données fictives, base non exposée). | En prod : variables d'environnement / `.env` (étape 12). |
| 0.8b | **Port hôte 5433** → conteneur 5432 | Un PostgreSQL 18 Windows natif (service `postgresql-x64-18`) occupe déjà 5432 sur la machine : Spring s'y connectait à la place du conteneur → « authentification échouée ». Décaler le port hôte évite le conflit sans toucher au service existant. | Arrêter/désinstaller le Postgres natif (peut servir à d'autres projets). |
| 0.8c | **Healthcheck** `pg_isready` | Docker sait quand la base est réellement prête ; servira à `depends_on: condition: service_healthy` pour le backend (étape 12). | Aucun : le backend pourrait démarrer avant la base. |
| 0.9 | Pas de pgAdmin | YAGNI : IntelliJ / DBeaver / `psql` suffisent. | — |

### Backend (Spring Initializr)
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 0.10 | **Maven** | Majoritaire dans les projets clients des ESN ; explicite. | Gradle : plus rapide, moins courant chez ces clients. |
| 0.11 | **Java 25 LTS** | Support long terme, déjà installé, `record` et pattern matching. | Java 21 (défendable aussi) ; Java 17 (trop ancien). |
| 0.12 | **Jar** + Tomcat embarqué | `java -jar` suffit, idéal pour Docker. | War sur serveur d'applications (ancien modèle). |
| 0.13 | **Spring Web** (MVC) | Un thread par requête, simple à déboguer, charge faible. | WebFlux : complexité réactive inutile ici. |
| 0.14 | **Spring Data JPA** | Moins de code répétitif pour le CRUD ; standard en entreprise. | JDBC / jOOQ : plus de code. |
| 0.15 | **Spring Security** | Sécurité éprouvée (filtres, BCrypt, `@PreAuthorize`). | Filtre maison : risque de failles. |
| 0.16 | **Bean Validation** | Entrées validées de façon déclarative à la frontière de l'API. | `if` manuels répétés. |
| 0.17 | **Flyway** | Schéma versionné, relu, identique partout ; migrations en SQL pur et lisible. | `ddl-auto=update` (incontrôlé) ; Liquibase (plus verbeux). |
| 0.18 | **Lombok** pour les entités, **`record`** pour les DTO | Moins de code répétitif ; les records sont natifs et immuables. | Getters et setters écrits à la main. |
| 0.19 | **springdoc-openapi** (Swagger) | Doc de l'API générée automatiquement + interface de test sans front. | Postman seul. |

### Configuration (`application.yml`)
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 0.20 | YAML | Structure hiérarchique plus lisible. | `.properties`. |
| 0.21 | **`ddl-auto: validate`** | Flyway **crée** le schéma, Hibernate **vérifie** : un écart bloque le démarrage au lieu de casser en prod. | `update`, `create-drop`, `none`. |
| 0.22 | **`open-in-view: false`** | Force à charger les données dans le service (transaction) et à renvoyer des DTO ; évite N+1 cachés et `LazyInitializationException` masquées. | Le laisser activé (mauvaise pratique connue). |
| 0.23 | Spring Security tout fermé par défaut | Sécurisé par défaut ; les routes publiques seront ouvertes explicitement (étape 2). | Désactiver temporairement la sécurité (risque d'oubli). |

### Frontend (Angular)
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 0.24 | **Angular** | Demandé par l'offre ; framework complet (routing, forms, HTTP, DI, TypeScript). | React (déjà connu, mais hors cible). |
| 0.25 | **Pas de SSR** | Application interne derrière un login : SEO inutile, déploiement plus simple. | SSR (pour sites publics). |
| 0.26 | **Composants standalone** | Direction officielle d'Angular, moins de code répétitif. | NgModules (ancien style). |
| 0.27 | **Angular Material** | Composants accessibles et prêts à l'emploi, maintenus par l'équipe Angular. | PrimeNG (lourd), Tailwind (tout à construire). |
| 0.28 | `apiUrl` dans `environment.ts` | Aucune URL écrite en dur, change facilement entre dev et prod. | URL codée dans chaque service. |
| 0.29 | **CORS côté Spring** plutôt que proxy Angular | Comprendre et maîtriser CORS (question d'entretien fréquente) ; configuration proche de la prod. | `proxy.conf.json` (plus simple en dev, mais masque CORS). |

---

## Étape 1 — Entités & CRUD
_À compléter._
