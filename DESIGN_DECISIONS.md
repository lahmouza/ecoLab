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

## Étape 1 — Entités & CRUD équipements

### Organisation du code
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 1.1 | **Packages par couche** : `domain`, `repository`, `service`, `controller`, `dto`, `exception`, `config` | Application petite avec peu de fonctionnalités ; structure immédiatement lisible par un recruteur ou un développeur d'ESN. | Packages par fonctionnalité (`equipment/`, `schedule/`) : meilleur passage à l'échelle, à envisager si le projet grossit. |
| 1.2 | **Contrôleur sans logique** → délègue au **service** (`@Transactional`) → **repository** | Séparation des responsabilités : HTTP d'un côté, règles métier de l'autre, accès aux données à part ; le service est réutilisable (le scheduler l'appellera à l'étape 5). | Logique dans le contrôleur : impossible à réutiliser, difficile à tester. |
| 1.3 | Service en **`@Transactional(readOnly = true)` par défaut**, écritures en `@Transactional` | Lecture optimisée (pas de vérification des modifications par Hibernate) ; on voit tout de suite quelles méthodes écrivent. | `@Transactional` partout. |

### Base de données
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 1.4 | **Une migration par fonctionnalité** (`V1__create_equipment`) ; la table `users` viendra avec l'étape 2 | Chaque migration correspond à ce qui est réellement implémenté ; pas de table inutilisée. | Créer tout le schéma d'un coup en V1. |
| 1.5 | **Seed dans `db/seed/`, chargé seulement par le profil `dev`** ; convention `Vn_1__seed_...` | Les données de démo n'arrivent **jamais** en prod ; le seed s'exécute juste après la migration qu'il alimente. | Seed dans `db/migration` (se retrouverait en prod) ; `CommandLineRunner` Java (moins lisible que du SQL, non versionné). |
| 1.6 | **`BIGINT GENERATED ALWAYS AS IDENTITY`** | Standard SQL moderne (PostgreSQL 10+), mappé par `GenerationType.IDENTITY`. | `SERIAL` (ancienne syntaxe) ; UUID (inutile ici, moins lisible dans les URLs). |
| 1.7 | **Contraintes en base** (`CHECK` sur type/statut/puissances, index unique `LOWER(name)`) **en plus** des validations Java | Défense en profondeur : la base reste cohérente même si on y écrit sans passer par l'API (script SQL, bug, autre service). | Validation uniquement en Java. |
| 1.8 | **Enums stockés en `VARCHAR`** (`@Enumerated(STRING)`) | Lisible dans la base ; ajouter une valeur ne décale pas les autres. | `ORDINAL` (entier : réordonner l'enum corrompt les données) ; type `ENUM` PostgreSQL (modification plus pénible). |
| 1.9 | **Salle = simple colonne texte** (`room`, `bench`) | Suffisant pour la vue labo (regroupement par salle) ; YAGNI. | Entité `Room` séparée : utile seulement si les salles ont leurs propres attributs. |
| 1.10 | **`TIMESTAMPTZ` ↔ `Instant`** pour les dates | Un instant absolu, indépendant du fuseau ; indispensable pour l'audit et les calculs d'énergie. | `TIMESTAMP` sans fuseau ↔ `LocalDateTime` : ambigu lors des changements d'heure. |
| 1.11 | **`sleep_watts`** en plus de `power_watts` | Calcul réaliste des économies : un appareil en veille consomme encore un peu. | Une seule puissance (la veille compterait comme 0 W, économies surestimées). |
| 1.12 | **Verrouillage optimiste** (`@Version`) | L'utilisateur et le scheduler (étape 5) peuvent modifier le même équipement en même temps : la seconde écriture échoue (409) au lieu d'écraser la première silencieusement. | Pas de contrôle (« le dernier qui écrit gagne ») ; verrou pessimiste (bloque des lignes, plus lourd). |

### Modèle Java
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 1.13 | **Entité sans setters publics** ; méthodes métier `update()`, `changeStatus()` ; constructeur JPA `protected` | Les règles (ex. `sleepWatts ≤ powerWatts`) sont garanties à un seul endroit, l'entité ne peut pas être mise dans un état invalide. | `@Data` / setters partout : n'importe quel code peut casser les règles ; `@Data` génère aussi un `equals`/`hashCode` dangereux pour JPA. |
| 1.14 | **DTO en `record`** (`EquipmentRequest`, `EquipmentResponse`) ; l'entité n'est jamais exposée | Le contrat de l'API est découplé de la base ; pas de fuite de champs internes (`version`) ; pas de problème de chargement *lazy* lors de la sérialisation. | Renvoyer l'entité JPA. |
| 1.15 | **Conversion manuelle** (`EquipmentResponse.from(entity)`) | Quelques champs seulement : explicite, sans dépendance supplémentaire. | MapStruct : utile quand il y a beaucoup de DTO. |
| 1.16 | **Même DTO pour POST et PUT** (`EquipmentRequest`) | Les champs modifiables sont identiques ; le statut ne se change que via `PATCH /status`. | Deux DTO identiques. |
| 1.17 | Champ calculé **`currentPowerWatts`** dans la réponse | Le front affiche la consommation actuelle sans dupliquer la règle ON/SLEEP/OFF. | Calcul côté Angular (règle dupliquée). |

### API
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 1.18 | **Filtres via `Specification` JPA** (prédicats ajoutés seulement si le filtre est renseigné) | Combinaison libre de filtres optionnels sans écrire une requête par combinaison. | `@Query` avec `(:param IS NULL OR ...)` : illisible et problèmes de typage avec PostgreSQL ; QueryDSL (dépendance en plus). |
| 1.19 | **Recherche insensible à la casse**, échappement de `%` et `_` | « osc » trouve « Oscilloscope » ; une saisie contenant `%` n'agit pas comme un joker. | `LIKE` brut. |
| 1.20 | **Pagination** (`Pageable`, 20 par défaut, **100 max**) + **`PageResponse`** maison | Performance stable même avec beaucoup d'équipements ; la limite empêche `?size=1000000` ; format JSON maîtrisé (celui de `Page` de Spring n'est pas garanti stable). | Liste complète sans pagination ; sérialiser `Page` directement. |
| 1.21 | **Codes HTTP REST** : 201 + `Location` à la création, 204 à la suppression, 404, 409 | Respect de la sémantique HTTP, comportement prévisible pour le front. | 200 partout. |
| 1.22 | **`PATCH /equipment/{id}/status`** séparé du PUT | Changer l'état est une action différente (autorisée aux USER, auditée, utilisée par le scheduler) de la modification de la fiche (ADMIN). | Changer le statut via PUT. |
| 1.23 | **Méthode unique `changeStatus()`** dans le service | Tout changement d'état (manuel ou scheduler) passe par un seul endroit → l'audit de l'étape 3 s'y branchera. | Changements d'état éparpillés. |
| 1.24 | **Unicité du nom vérifiée dans le service (409 explicite) + index unique en base** | Message clair dans le cas courant ; la base protège contre deux insertions simultanées (attrapées en 409). | Seulement l'un des deux. |

### Erreurs & configuration
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 1.25 | **`@RestControllerAdvice` + `ProblemDetail` (RFC 9457)** ; champs invalides listés dans `errors` | Un seul format d'erreur standard pour toute l'API ; le front peut afficher l'erreur sous chaque champ. | try/catch dans chaque contrôleur ; format d'erreur maison. |
| 1.26 | **Secrets de BDD via variables d'environnement** (`${DB_URL}`) dans `application.yml`, valeurs de dev dans `application-dev.yml` ; **`dev` profil par défaut** | En prod, l'appli refuse de démarrer si la config manque (pas de mot de passe de dev utilisé par erreur) ; en local, rien à configurer. | Valeurs codées en dur dans `application.yml`. |
| 1.27 | **Sécurité temporaire** : HTTP Basic `dev/dev`, CSRF désactivé, sans session, Swagger public | Pouvoir tester l'API dès maintenant sans ouvrir les routes ; CSRF inutile pour une API sans cookie de session. Remplacé par JWT à l'étape 2. | Désactiver la sécurité (risque d'oubli). |
| 1.28 | **springdoc 3.x** | Seule ligne compatible avec Spring Boot 4. | springdoc 2.x (Spring Boot 3). |

### Tests
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 1.29 | **Tests d'intégration** `@SpringBootTest` + MockMvc sur la vraie base PostgreSQL, **`@Transactional` (rollback)** | Teste toute la chaîne (HTTP → validation → service → SQL → contraintes) ; la base reste propre après chaque test. | H2 en mémoire (comportement SQL différent) ; tests unitaires seuls (ne vérifient ni le SQL ni la config). Testcontainers prévu à l'étape 12 pour ne plus dépendre du conteneur de dev. |

---

## Étape 2 — Sécurité : inscription, login JWT, rôles

### Approche d'authentification
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 2.1 | **JWT sans état** (*stateless*) envoyé dans `Authorization: Bearer` | Le serveur ne garde aucune session : simple à faire tourner sur plusieurs instances ; bien adapté à une SPA qui appelle une API REST. | Session serveur + cookie `JSESSIONID` : plus simple à révoquer, mais oblige à gérer CSRF et le partage de session entre instances. |
| 2.2 | **`spring-boot-starter-security-oauth2-resource-server`** (Nimbus) pour **valider** les JWT, `JwtEncoder` pour les **émettre** | Solution officielle de Spring : vérification de signature, expiration et format faite par une bibliothèque éprouvée ; aucun filtre maison. | Bibliothèque `jjwt` + `OncePerRequestFilter` maison : plus de code et plus de risques d'oubli (expiration, algorithme `none`…). Utile pour comprendre le principe, pas pour la prod. |
| 2.3 | **HS256** (clé secrète partagée, ≥ 256 bits) | Une seule application émet et vérifie les jetons : une clé symétrique suffit. | RS256 (paire de clés publique/privée) : utile quand d'autres services doivent vérifier les jetons sans pouvoir en créer. |
| 2.4 | **Clé secrète en variable d'environnement** (`JWT_SECRET`), valeur de dev dans `application-dev.yml` | Le secret n'est jamais dans le code de prod ; une fuite du dépôt ne permet pas de forger des jetons de prod. | Clé codée en dur. |
| 2.5 | **Jeton d'accès de 1 h, sans refresh token** (MVP) | Limite la fenêtre d'utilisation d'un jeton volé ; un refresh token est prévu en bonus. | Jeton de 24 h ou plus (risque accru) ; refresh token dès maintenant (complexité). |
| 2.6 | **Contenu du JWT** : `sub` = email, `roles` = `["ADMIN"]`, `iss`, `iat`, `exp` ; **aucune donnée sensible** | Le JWT est seulement encodé en Base64, **pas chiffré** : tout le monde peut le lire. L'email sert d'identifiant lisible pour l'audit (étape 3). | `sub` = id technique (plus stable si l'email devenait modifiable — non prévu dans le MVP). |
| 2.7 | **Déconnexion côté client** (suppression du jeton) | Conséquence du stateless : le serveur ne peut pas « oublier » un jeton. Durée de vie courte pour compenser. | Liste noire de jetons en base/Redis (on réintroduit un état). |

### Utilisateurs & mots de passe
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 2.8 | Table **`users`** (et non `user`) | `user` est un mot réservé de PostgreSQL. | Guillemets `"user"` partout. |
| 2.9 | **Entité `User` séparée de `UserDetails`** (un adaptateur fait la conversion) | Le domaine ne dépend pas de Spring Security ; l'entité reste simple. | Faire implémenter `UserDetails` à l'entité (mélange domaine et framework). |
| 2.10 | **Hachage BCrypt** via `DelegatingPasswordEncoder` (hash préfixé `{bcrypt}`) | BCrypt est lent exprès (résiste à la force brute) et salé ; le préfixe permet de changer d'algorithme plus tard sans casser les anciens mots de passe. | SHA-256/MD5 (beaucoup trop rapides) ; mot de passe en clair. |
| 2.11 | Mot de passe **8 à 72 caractères** | BCrypt ignore tout ce qui dépasse 72 octets. | Pas de limite haute. |
| 2.12 | **Email normalisé** (minuscules, sans espaces) + **index unique `LOWER(email)`** | `Bob@Lab.fr` et `bob@lab.fr` = même compte. | Comparaison sensible à la casse (doublons). |
| 2.13 | **L'inscription crée toujours un USER** ; le rôle n'est jamais lu depuis la requête | Empêche un utilisateur de s'auto-promouvoir ADMIN en ajoutant `"role":"ADMIN"` au JSON (*mass assignment*). | Accepter le rôle envoyé par le client. |
| 2.14 | **Compte ADMIN initial créé par le seed de dev** (hash généré par `pgcrypto`) | Pas besoin d'écran d'administration pour démarrer ; jamais en prod. | Endpoint public pour créer un admin (faille). |
| 2.15 | **Message de connexion générique** (« Email ou mot de passe incorrect ») | Ne révèle pas si l'email existe. (L'inscription révèle quand même qu'un email est pris : compromis accepté pour un outil interne.) | Messages distincts « email inconnu » / « mauvais mot de passe ». |

### Autorisations
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 2.16 | **Rôles stockés dans le JWT** sous la clé `roles`, convertis en `ROLE_ADMIN` / `ROLE_USER` | Aucune requête en base pour vérifier les droits à chaque appel. Contrepartie : un changement de rôle ne prend effet qu'au prochain login. | Recharger l'utilisateur en base à chaque requête. |
| 2.17 | **Sécurité par méthode** (`@EnableMethodSecurity` + `@PreAuthorize`) pour les règles métier ; le `SecurityFilterChain` gère seulement public/authentifié | La règle est écrite à côté du code protégé ; indispensable pour des règles fines comme « créateur ou ADMIN » (étape 4). | Toutes les règles par URL dans `SecurityFilterChain` (longue liste, éloignée du code). |
| 2.18 | **401** = pas ou mauvais jeton ; **403** = connecté mais pas le droit | Sémantique HTTP correcte : le front sait s'il doit rediriger vers le login (401) ou afficher « accès refusé » (403). | 403 pour tout. |

### Web
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 2.19 | **CSRF désactivé** | CSRF exploite les cookies envoyés automatiquement par le navigateur ; un en-tête `Authorization` ne l'est jamais. | Garder CSRF (inutile, complique le front). |
| 2.20 | **CORS configuré dans Spring** pour `http://localhost:4200` (origine lue en configuration) | Le navigateur bloque les appels d'une autre origine sauf autorisation explicite du serveur ; liste blanche précise, pas de `*`. | `allowedOrigins("*")` (ouvert à tout site) ; proxy Angular (masque le sujet, voir 0.29). |
| 2.21 | **Jeton stocké dans `localStorage`** côté Angular (étape 7) | Simple ; Angular échappe le HTML par défaut, ce qui limite le risque XSS ; durée de vie courte. | Cookie `HttpOnly` (plus sûr contre XSS, mais réintroduit CSRF et complique CORS). |

### Détails d'implémentation (étape 2)
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 2.22 | **`@ConfigurationProperties` en `record`** (`JwtProperties`, `CorsProperties`) + `@Validated` | Configuration typée (`ttl: 1h` → `Duration`), regroupée, et **vérifiée au démarrage** (secret manquant → l'appli ne démarre pas). | Plusieurs `@Value` éparpillés, non validés. |
| 2.23 | **Vérification de la longueur de la clé** (≥ 32 octets) au démarrage | Fail fast : une clé trop courte rendrait les jetons faciles à forger. | Laisser démarrer avec une clé faible. |
| 2.24 | **Vérification de la claim `iss`** en plus de la signature et de `exp` | Rejette un jeton émis par une autre application qui partagerait la même clé par erreur. | Ne vérifier que la signature et l'expiration. |
| 2.25 | **Bean `Clock`** injecté dans `TokenService` | L'heure devient contrôlable dans les tests (`Clock.fixed`) ; réutilisé par le scheduler (étape 5). | `Instant.now()` codé en dur. |
| 2.26 | **Constructeur compact** du record `RegisterRequest` qui retire les espaces de l'email et du nom | S'exécute **avant** `@Valid` : un email copié-collé avec des espaces n'est pas rejeté par `@Email`. Le mot de passe n'est jamais modifié. | Rejeter l'email ; nettoyer seulement côté front. |
| 2.27 | Handlers **`AuthenticationException` → 401** et **`AccessDeniedException` → 403** dans `GlobalExceptionHandler` | Le login échoue **dans le contrôleur** (hors des filtres) : sans handler → 500. Le 403 a ainsi le même format `ProblemDetail` que les autres erreurs. | Laisser Spring répondre (500 au login, corps vide en 403). |
| 2.28 | **`/register` renvoie directement un jeton** (201 + `AuthResponse`) | L'utilisateur est connecté dès son inscription : un appel de moins pour le front. | Renvoyer seulement l'utilisateur et exiger un login. |
| 2.29 | Tests : **vrais JWT de bout en bout** (`AuthControllerTest`) + **`@WithMockUser(roles=…)`** pour les règles de rôle (`EquipmentControllerTest`) | Les premiers prouvent que toute la chaîne fonctionne (BCrypt, signature, vérification, conversion des rôles, CORS) ; les seconds testent vite et lisiblement les autorisations. | Seulement des utilisateurs simulés (ne testerait pas le JWT réel). |

---

## Étape 3 — Historique (audit log)

### Modèle de données
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 3.1 | **Deux tables distinctes** : `audit_log` (qui a fait quoi, pour les humains) et `status_event` (série temporelle des états, pour le calcul d'énergie) | Besoins différents : l'audit couvre toutes les actions et se lit par date ou par acteur ; `status_event` ne contient que les changements d'état et se lit par équipement pour calculer des durées. Les requêtes, index et volumes diffèrent. | Une seule table « événements » : requêtes d'énergie compliquées (filtrer et décoder le JSON) et audit pollué. |
| 3.2 | **`actor` stocké en texte** (email ou `SYSTEM`), sans clé étrangère vers `users` | L'historique reste lisible même si le compte est supprimé ; `SYSTEM` (le scheduler) n'est pas un utilisateur. Un journal d'audit doit survivre aux données qu'il décrit. | Clé étrangère `actor_id` : casse à la suppression d'un compte et ne représente pas `SYSTEM`. |
| 3.3 | **`entity_type` + `entity_id` sans clé étrangère** (référence polymorphe) | Une même table trace des équipements, des utilisateurs et bientôt des plannings ; l'historique d'un équipement supprimé est conservé. | Une clé étrangère par type d'entité : suppression impossible ou historique perdu (`ON DELETE CASCADE`). |
| 3.4 | **`summary` (texte court) + `details` (JSONB)** | `summary` s'affiche directement dans la liste (« Oscilloscope #1 : ON → SLEEP ») ; `details` garde une trace structurée et interrogeable (avant/après, instantané). | Seulement du texte libre (inexploitable) ; seulement du JSON (illisible sans traitement). |
| 3.5 | **Journal en ajout seul** (*append-only*) : pas d'endpoint de modification, **trigger PostgreSQL qui refuse UPDATE et DELETE** sur `audit_log` | Un audit modifiable ne prouve rien. Le trigger protège même contre un bug ou une requête SQL manuelle. | Se fier uniquement à l'absence d'endpoint (aucune garantie côté base). |
| 3.6 | `status_event` **fige les puissances** (`power_watts`, `sleep_watts`) au moment du changement | Si un ADMIN corrige plus tard la puissance d'un appareil, les économies passées ne doivent pas être recalculées avec la nouvelle valeur. | Relire la puissance actuelle de l'équipement (historique faussé). |
| 3.7 | `status_event` **sans clé étrangère** vers `equipment` | Les économies déjà réalisées restent comptées après la suppression d'un équipement. | `ON DELETE CASCADE` (le dashboard « perd » des économies passées). |
| 3.8 | **Reprise de l'état initial** dans la migration (un `status_event` par équipement existant) et à chaque création d'équipement | Le calcul d'énergie a besoin d'un point de départ : sans lui, on ignore l'état d'un appareil avant son premier changement. Fait dans `db/migration` (cohérence des données), pas dans le seed. | Supposer « ON par défaut » au moment du calcul (faux pour les appareils créés éteints ou en veille). |
| 3.9 | **Index** : `audit_log(occurred_at DESC)`, `(actor)`, `(entity_type, entity_id)` ; `status_event(equipment_id, occurred_at)` | Correspondent aux requêtes réelles : derniers événements, filtre par personne, historique d'un objet, calcul par équipement sur une période. | Pas d'index (lent quand l'historique grossit). |

### Écriture de l'audit
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 3.10 | **Appel explicite** à `AuditService.record(...)` depuis les services métier, **dans la même transaction** que l'action | Atomicité : pas d'action sans trace, pas de trace d'une action annulée. Le service connaît l'intention métier (« mise en veille », pas seulement « UPDATE de la colonne status »). | Hibernate Envers (versions de lignes, sans intention métier, lourd) ; aspect AOP `@Audited` (magique, détails difficiles à obtenir) ; trigger SQL (ne connaît pas l'utilisateur de l'application) ; événement après commit (trace perdue si l'appli s'arrête entre les deux). |
| 3.11 | **`CurrentActorProvider`** : lit l'utilisateur dans le `SecurityContextHolder`, renvoie `SYSTEM` s'il n'y en a pas | Un seul endroit sait « qui agit » ; le scheduler (étape 5), qui tourne hors requête HTTP, devient automatiquement `SYSTEM` ; facile à simuler dans les tests. | Passer l'acteur en paramètre de toutes les méthodes de service (verbeux) ; appeler `SecurityContextHolder` partout (dupliqué, dur à tester). |
| 3.12 | **Heure fournie par le bean `Clock`**, pas par `now()` en SQL | Même horloge que le scheduler et les calculs d'énergie ; heure contrôlable dans les tests. | `DEFAULT now()` en base (non contrôlable en test, potentiellement différente de l'heure applicative). |
| 3.13 | **Changement d'état sans effet = aucune trace** (`changeStatus` renvoie `false`) | Le scheduler repassera chaque minute : sans ce garde-fou, l'historique se remplirait de lignes inutiles. | Tracer chaque appel. |
| 3.14 | **Modification : seuls les champs changés** (avant → après) ; **suppression : instantané complet** | L'historique dit exactement ce qui a changé ; après une suppression, on sait encore ce qu'était l'objet. | Copier l'objet entier à chaque modification (bruit) ; ne rien garder à la suppression. |
| 3.15 | **Périmètre MVP** : actions métier (équipements, inscription ; plannings à l'étape 4). Les tentatives de connexion vont dans les **logs applicatifs** | Une connexion échouée lève une exception : la transaction est annulée et une ligne d'audit écrite dedans disparaîtrait aussi. Les logs (SLF4J) sont l'outil adapté à la surveillance de sécurité. | Auditer les connexions en base (demande une transaction séparée `REQUIRES_NEW` : complexité pour le MVP). |

### Lecture
| # | Choix | Justification | Alternative écartée |
|---|---|---|---|
| 3.16 | `GET /api/audit` **réservé aux ADMIN**, paginé (tri par date décroissante), filtres optionnels (acteur, action, type et id d'entité, période) via `Specification` | Même mécanisme que la liste des équipements (étape 1) ; l'historique complet peut contenir des informations sur tous les utilisateurs. | Liste complète sans pagination ; accès à tous. |
| 3.17 | **Journal d'audit ≠ logs applicatifs** | L'audit est une donnée métier durable, interrogeable, montrée dans l'interface. Les logs servent au diagnostic technique et tournent (rotation). | Se contenter des logs (introuvables pour un utilisateur, effacés après quelques jours). |
