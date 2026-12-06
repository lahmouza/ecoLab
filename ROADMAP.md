# EcoLab — Feuille de route (apprendre + implémenter)

> Planificateur d'alimentation d'équipements de labo. Spring Boot + Angular + PostgreSQL.
> Objectif : MVP terminé en ~2 semaines à temps partiel (≈ 2–3 h/jour), présentable en entretien.

---

## 0. Vue d'ensemble

### Stack
| Couche | Choix | Pourquoi |
|---|---|---|
| Backend | Java 21, Spring Boot 3.x (Web, Data JPA, Security, Validation, Scheduling) | Standard ESN / industriel |
| Auth | JWT (lib `jjwt` ou `spring-boot-starter-oauth2-resource-server`) + BCrypt | Stateless, simple à expliquer |
| BDD | PostgreSQL (Docker) + Flyway | Migrations versionnées = pro |
| Frontend | Angular 18+ (standalone components, signals), Angular Material | Demandé par l'offre |
| Tests | JUnit 5, Mockito, Spring Boot Test, Testcontainers (bonus) | |
| Outillage | Docker Compose, Git, Swagger (springdoc-openapi) | |

### Architecture
```
Angular (localhost:4200)
   │  HTTP + header "Authorization: Bearer <jwt>"
   ▼
Spring Boot (localhost:8080)
   ├── controller/   → REST, DTO in/out
   ├── service/      → logique métier, audit
   ├── repository/   → Spring Data JPA
   ├── domain/       → entités JPA
   ├── security/     → filtre JWT, config
   └── scheduler/    → @Scheduled qui applique les fenêtres
   ▼
PostgreSQL (localhost:5432)
```

### Structure du dépôt
```
ecoLab/
├── backend/          (Spring Boot, Maven)
├── frontend/         (Angular)
├── docker-compose.yml
├── ROADMAP.md
└── README.md
```

---

## 1. Modèle de données

```
users
  id, email (unique), password_hash, full_name, role (ADMIN|USER), created_at

equipment
  id, name, type (OSCILLOSCOPE|PC|PSU|3D_PRINTER|SERVER|...), room, bench,
  power_watts (puissance en marche), sleep_watts (puissance en veille),
  status (ON|SLEEP|OFF), updated_at

schedule
  id, name, action (SLEEP|OFF), start_time (TIME), end_time (TIME),
  days_of_week (ex: "MON,TUE,WED,THU,FRI"), enabled, created_by (FK users), created_at

schedule_equipment            (table de jointure N–N)
  schedule_id, equipment_id

audit_log
  id, timestamp, actor (email ou "SYSTEM"), action (STATUS_CHANGE|SCHEDULE_CREATE|...),
  entity_type, entity_id, details (texte/JSON : "ON → SLEEP")

status_event                  (pour calculer l'énergie économisée)
  id, equipment_id, from_status, to_status, timestamp
```

> 💡 `status_event` sert au dashboard : on reconstitue combien de temps chaque équipement
> a passé en SLEEP/OFF. `audit_log` sert à l'humain (« qui a fait quoi »).

---

## 2. API REST (contrat)

| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Inscription (rôle USER par défaut) |
| POST | `/api/auth/login` | public | Retourne `{ token, user }` |
| GET | `/api/auth/me` | auth | Utilisateur courant |
| GET | `/api/equipment?search=&type=&room=&status=` | auth | Liste filtrée |
| GET | `/api/equipment/{id}` | auth | Détail |
| POST | `/api/equipment` | ADMIN | Créer |
| PUT | `/api/equipment/{id}` | ADMIN | Modifier |
| DELETE | `/api/equipment/{id}` | ADMIN | Supprimer |
| PATCH | `/api/equipment/{id}/status` | auth | Changer l'état manuellement |
| GET | `/api/rooms` | auth | Salles + équipements (vue labo) |
| GET | `/api/schedules` | auth | Liste |
| POST | `/api/schedules` | auth | Créer (avec `equipmentIds[]`) |
| PUT / DELETE | `/api/schedules/{id}` | créateur ou ADMIN | |
| PATCH | `/api/schedules/{id}/enabled` | créateur ou ADMIN | Activer / désactiver |
| GET | `/api/dashboard/savings?from=&to=` | auth | kWh et € économisés |
| GET | `/api/audit?page=&size=&actor=` | ADMIN | Historique paginé |

---

## 3. Étapes d'implémentation

Chaque étape : 🎯 objectif · 📚 à apprendre · ✅ tâches · 🧪 critère « c'est fini ».

### Étape 0 — Mise en place (½ jour)
📚 Spring Initializr, Angular CLI, Docker Compose.
- [ ] Installer : JDK 21, Maven (ou wrapper), Node LTS, Angular CLI (`npm i -g @angular/cli`), Docker Desktop
- [ ] `git init`, `.gitignore` (Java + Node)
- [ ] `docker-compose.yml` avec PostgreSQL 16 (+ pgAdmin optionnel)
- [ ] Générer le backend sur start.spring.io : Web, Data JPA, PostgreSQL Driver, Security, Validation, Flyway, Lombok, DevTools
- [ ] `ng new frontend --routing --style=scss` puis `ng add @angular/material`
- [ ] `application.yml` : datasource, `spring.jpa.hibernate.ddl-auto=validate`, profil `dev`

🧪 `docker compose up -d` + `./mvnw spring-boot:run` démarre sans erreur ; `ng serve` affiche la page Angular.

---

### Étape 1 — Entités, migrations, CRUD équipements (1 jour)
📚 JPA (`@Entity`, `@Enumerated(STRING)`, `@ManyToMany`), Flyway, DTO vs entité, `@Valid`, `@RestControllerAdvice`.
- [x] `db/migration/V1__create_equipment.sql` (la table `users` arrive avec l'étape 2)
- [x] `db/seed/V1_1__seed_equipment.sql` : 20 équipements dans 3 salles (profil `dev` uniquement)
- [x] Entité `Equipment` + enums `EquipmentType`, `PowerStatus`
- [x] `EquipmentRepository` + filtres (`EquipmentSpecifications`)
- [x] `EquipmentService` + `EquipmentController` (CRUD + filtres + pagination + `PATCH /status`)
- [x] DTO en `record` : `EquipmentRequest`, `EquipmentResponse`, `StatusChangeRequest`, `PageResponse`
- [x] Gestion d'erreurs globale (`ProblemDetail`) : 400, 404, 409
- [x] Swagger (springdoc 3.x) → `/swagger-ui.html`
- [x] Tests d'intégration `EquipmentControllerTest` (10 tests)

🧪 Tester tous les endpoints dans Swagger/Postman ; `?search=osc&room=Lab A` filtre correctement.

---

### Étape 2 — Sécurité : inscription, login JWT, rôles (1,5 jour)
📚 Spring Security 7 (`SecurityFilterChain`, resource server JWT), BCrypt, structure d'un JWT, `@PreAuthorize`, CORS.
- [x] Entité `User` + enum `Role`, `UserRepository.findByEmail`
- [x] `PasswordEncoder` BCrypt
- [x] Dépendance `spring-boot-starter-security-oauth2-resource-server` ; `JwtEncoder` / `JwtDecoder` HS256 ; clé dans `JWT_SECRET`
- [x] `TokenService` : émet le JWT (sub = email, claim `roles`, expiration 1 h)
- [x] Validation du JWT par le resource server (pas de filtre maison) + conversion `roles` → `ROLE_*`
- [x] `SecurityConfig` : stateless, CSRF désactivé, `/api/auth/**` public, le reste authentifié, CORS pour `http://localhost:4200`
- [x] `AuthController` : register, login, me
- [x] `@EnableMethodSecurity` + `@PreAuthorize("hasRole('ADMIN')")` sur create/update/delete équipement
- [x] Migration `V2__create_users.sql` + seed `V2_1__seed_users.sql` (`admin@ecolab.dev` / `Admin123!`, `user@ecolab.dev` / `User1234!`)
- [x] Tests : `AuthControllerTest` (13, vrais JWT) + cas USER/ADMIN dans `EquipmentControllerTest` → 29 tests verts

🧪 Sans token → 401 ; USER qui supprime un équipement → 403 ; ADMIN → 204.

> ⚠️ Pièges : préfixe `ROLE_` (hasRole ajoute `ROLE_` automatiquement) ; ne jamais renvoyer `password_hash` dans un DTO.

---

### Étape 3 — Audit log (½ jour)
📚 `SecurityContextHolder` pour récupérer l'utilisateur courant, transactions (`@Transactional`), JSONB, triggers PostgreSQL.
- [ ] Migration `V3__create_audit.sql` : `audit_log` (append-only, trigger anti-UPDATE/DELETE), `status_event` (avec puissances figées), index, reprise de l'état initial des équipements existants
- [ ] Entités `AuditEntry`, `StatusEvent` + enums `AuditAction`, `EntityType`
- [ ] `CurrentActorProvider` : email de l'utilisateur connecté, ou `"SYSTEM"` hors requête HTTP (scheduler)
- [ ] `AuditService.record(action, entityType, entityId, summary, details)` dans la **même transaction** que l'action
- [ ] Méthode centrale `EquipmentService.changeStatus(...)` qui :
  1. ne fait rien si le statut est identique,
  2. met à jour l'équipement,
  3. écrit un `status_event`,
  4. écrit un `audit_log`.
  → **Tout** changement d'état passe par là (manuel ou scheduler).
- [ ] Audit de la création / modification (champs modifiés avant → après) / suppression (instantané) d'équipements, et de l'inscription
- [ ] Endpoint `GET /api/audit` paginé et filtrable (acteur, action, entité, période), ADMIN uniquement
- [ ] Tests : ligne d'audit + status_event créés, rien si statut inchangé, USER → 403 sur `/api/audit`, trigger d'immuabilité

🧪 Changer un statut via l'API → une ligne d'audit avec ton email apparaît.

---

### Étape 4 — Plannings (schedules) (1 jour)
📚 `LocalTime`, `DayOfWeek`, relation N–N, validation métier.
- [ ] Migration `V4__schedule.sql` : `schedule`, `schedule_equipment`
- [ ] Entité `Schedule` (`@ManyToMany Set<Equipment>`, `Set<DayOfWeek>` via `@ElementCollection` ou chaîne CSV + converter)
- [ ] `CreateScheduleRequest(name, action, startTime, endTime, days, equipmentIds)`
- [ ] Validation : au moins 1 équipement, au moins 1 jour, `start != end`
- [ ] CRUD + activer/désactiver ; seul le créateur ou un ADMIN peut modifier/supprimer
- [ ] Méthode clé **`boolean isActiveAt(LocalDateTime now)`** sur `Schedule` :

```java
// Fenêtre qui traverse minuit : ex. 20:00 → 07:00
public boolean isActiveAt(LocalDateTime now) {
    LocalTime t = now.toLocalTime();
    DayOfWeek today = now.getDayOfWeek();
    if (start.isBefore(end)) {                 // fenêtre dans la journée (12:00–14:00)
        return days.contains(today) && !t.isBefore(start) && t.isBefore(end);
    }
    // fenêtre de nuit : la partie après start appartient au jour J,
    // la partie avant end appartient au lendemain du jour J
    boolean eveningPart = days.contains(today) && !t.isBefore(start);
    boolean morningPart = days.contains(today.minus(1)) && t.isBefore(end);
    return eveningPart || morningPart;
}
```
- [ ] **Tests unitaires** de `isActiveAt` : lundi 21:00 ✓, mardi 06:59 ✓, mardi 07:00 ✗, samedi 03:00 pour un planning « lun–ven » (vendredi soir → samedi matin ✓), etc.

> 💡 « Week-ends » = un deuxième planning SAT,SUN 00:00 → 23:59, ou un planning 20:00→07:00 avec les 7 jours. Garde le modèle simple.

🧪 Les tests de `isActiveAt` passent tous (c'est le cœur métier : à montrer en entretien).

---

### Étape 5 — Le scheduler (1 jour)
📚 `@EnableScheduling`, `@Scheduled(cron = ...)`, `Clock` injectable (testabilité), idempotence.
- [ ] `@EnableScheduling` sur l'application
- [ ] `PowerScheduler` avec `@Scheduled(cron = "0 * * * * *")` (chaque minute)
- [ ] Algorithme (approche **état désiré**, robuste aux redémarrages) :
  1. charger les plannings `enabled`
  2. pour chaque équipement, calculer l'état désiré :
     - un planning `OFF` actif → `OFF` (OFF prioritaire sur SLEEP)
     - sinon un planning `SLEEP` actif → `SLEEP`
     - sinon → `ON` **seulement si** l'équipement était géré par un planning (ne pas rallumer un appareil éteint à la main)
  3. si état désiré ≠ état actuel → `changeStatus(..., "SYSTEM")`
- [ ] Pour le point 2-sinon : ajouter une colonne `equipment.controlled_by_schedule` (boolean) mise à `true` quand le scheduler éteint, `false` quand il rallume ou qu'un humain change l'état
- [ ] Injecter un `java.time.Clock` (bean) au lieu de `LocalDateTime.now()` → testable
- [ ] Test : avec un `Clock.fixed(...)`, vérifier qu'un équipement passe en SLEEP puis revient ON
- [ ] Bonus démo : propriété `ecolab.scheduler.cron` pour accélérer (toutes les 10 s)

🧪 Créer un planning qui commence dans 2 minutes → l'équipement passe en SLEEP, l'audit indique `SYSTEM`.

---

### Étape 6 — Dashboard énergie (½–1 jour)
📚 Agrégation, calcul sur intervalles, `BigDecimal` / arrondis.
- [ ] Formule : `économie (Wh) = Σ (power_watts − puissance_dans_état) × durée_dans_état (h)`
  - OFF → puissance 0 ; SLEEP → `sleep_watts`
- [ ] Algorithme : pour chaque équipement, parcourir ses `status_event` triés sur la période `[from, to]`, découper en intervalles, sommer
- [ ] Réponse : `{ totalKwh, estimatedEuros (0,25 €/kWh configurable), co2Kg (≈0,05 kg/kWh FR), byDay[], byRoom[], topEquipment[] }`
- [ ] Bonus : « prévision hebdo » = calcul théorique à partir des plannings actifs (puissance × heures de fenêtre par semaine) — utile quand il n'y a pas encore d'historique
- [ ] Script de seed d'historique (`status_event` sur les 14 derniers jours) pour que la démo soit parlante

🧪 Le endpoint renvoie des chiffres cohérents (vérifier un cas à la main).

---

### Étape 7 — Frontend : base + auth (1 jour)
📚 Standalone components, routing, `HttpClient`, **interceptor** fonctionnel, **guards**, signals, reactive forms.
- [ ] `environment.ts` : `apiUrl = 'http://localhost:8080/api'`
- [ ] Modèles TypeScript (`Equipment`, `Schedule`, `User`, `AuditEntry`...) alignés sur les DTO
- [ ] `AuthService` : login/register/logout, token dans `localStorage`, `currentUser` en signal
- [ ] `authInterceptor` : ajoute le header Bearer ; sur 401 → logout + redirection `/login`
- [ ] `authGuard` et `adminGuard`
- [ ] Pages `login` et `register` (reactive forms + validation)
- [ ] Layout : toolbar + sidenav Material (Labo, Équipements, Plannings, Dashboard, Historique [admin])

🧪 Se connecter, rafraîchir la page (toujours connecté), se déconnecter ; `/audit` interdit pour un USER.

---

### Étape 8 — Frontend : liste des équipements (½–1 jour)
📚 `mat-table`, `mat-paginator`, `mat-sort`, debounce de recherche (RxJS `debounceTime`).
- [ ] Tableau : nom, type, salle/paillasse, puissance, statut (chip coloré : vert ON, orange SLEEP, gris OFF)
- [ ] Barre de filtres : recherche texte, type, salle, statut
- [ ] Sélection multiple (checkbox) → bouton « Planifier la sélection »
- [ ] Actions ADMIN : créer / éditer (dialog) / supprimer (confirmation)
- [ ] Bouton de changement d'état manuel

🧪 Filtrer, sélectionner 3 équipements, ouvrir le formulaire de planning pré-rempli.

---

### Étape 9 — Frontend : vue labo visuelle (1 jour)
📚 CSS Grid, composant réutilisable, état de sélection partagé (service + signal).
- [ ] `GET /api/rooms` → une carte par salle, équipements disposés en grille (par paillasse)
- [ ] Tuile équipement : icône selon le type, nom, puissance, couleur selon statut
- [ ] Clic = sélectionner/désélectionner (bordure surlignée) ; « Tout sélectionner dans la salle »
- [ ] `SelectionService` partagé entre la liste et la vue labo
- [ ] Panneau latéral : « 5 sélectionnés · 1 240 W » + bouton « Planifier »
- [ ] Bonus : rafraîchissement auto toutes les 30 s (ou SSE / WebSocket) pour voir le scheduler agir en direct

🧪 Sélectionner des équipements dans 2 salles différentes et créer un planning.

---

### Étape 10 — Frontend : plannings (1 jour)
- [ ] Liste des plannings : nom, action, horaires, jours, nb d'équipements, toggle actif
- [ ] Formulaire : nom, action (SLEEP/OFF), heure début/fin, jours (chips L M M J V S D), raccourcis « Jours ouvrés », « Week-end », « Tous les jours », équipements sélectionnés
- [ ] Affichage « Fenêtre de nuit : se termine le lendemain à 07:00 » si `end < start`
- [ ] Estimation affichée avant validation : « ≈ X kWh économisés / semaine »
- [ ] Bonus : petite vue calendrier hebdo (grille 7 × 24) qui colore les plages

🧪 Créer « Nuits semaine 20:00–07:00 » + « Week-end » sur une salle entière.

---

### Étape 11 — Frontend : dashboard & historique (1 jour)
📚 Une lib de graphes : `ng2-charts` (Chart.js) ou `ngx-echarts`.
- [ ] Cartes KPI : kWh économisés cette semaine, €, CO₂, nb d'équipements actuellement en veille/éteints
- [ ] Graphe barres : économie par jour (7 derniers jours)
- [ ] Graphe : répartition par salle ; top 5 équipements
- [ ] Page historique (ADMIN) : tableau paginé, filtre par utilisateur / action / date ; `SYSTEM` mis en évidence

🧪 Le dashboard affiche des données issues du seed ; l'historique montre actions humaines + système.

---

### Étape 12 — Qualité, Docker, README (1 jour)
- [ ] Tests : service (Mockito), controller (`@WebMvcTest` + sécurité), intégration (`@SpringBootTest` + Testcontainers)
- [ ] Tests Angular : au moins `AuthService` et un composant
- [ ] `Dockerfile` backend (multi-stage) + frontend (build + nginx) ; `docker compose up` lance tout
- [ ] CI GitHub Actions : build + tests back et front
- [ ] README : capture d'écran / GIF, architecture, comptes de démo, comment lancer, choix techniques
- [ ] Nettoyage : pas de secret commité, logs propres, gestion d'erreurs côté UI (snackbar)

🧪 Un recruteur clone le repo, lance `docker compose up`, se connecte avec `admin@ecolab.dev` et voit tout fonctionner.

---

## 4. Planning indicatif (2 semaines)

| Jour | Contenu |
|---|---|
| J1 | Étape 0 + début étape 1 |
| J2 | Fin étape 1 |
| J3–J4 | Étape 2 (sécurité) |
| J5 | Étape 3 (audit) + début étape 4 |
| J6 | Fin étape 4 (+ tests `isActiveAt`) |
| J7 | Étape 5 (scheduler) |
| J8 | Étape 6 (dashboard back) |
| J9 | Étape 7 (front auth) |
| J10 | Étape 8 (liste) |
| J11 | Étape 9 (vue labo) |
| J12 | Étape 10 (plannings) |
| J13 | Étape 11 (dashboard + historique) |
| J14 | Étape 12 (tests, Docker, README) |

> Conseil : commits petits et fréquents, un par tâche cochée. Le backend doit être testable seul (Swagger) avant de toucher au front.

---

## 5. Bonus (si le temps le permet)
- [ ] WebSocket/SSE : statut en temps réel dans la vue labo
- [ ] Exceptions : « ne pas éteindre » (équipement en manip critique) / dérogation ponctuelle
- [ ] Fuseau horaire configurable (`ZoneId` du labo)
- [ ] Refresh token
- [ ] Export CSV de l'historique
- [ ] i18n FR/EN
- [ ] Simulation d'un protocole réel (Modbus/MQTT mock) derrière une interface `EquipmentDriver` → montre que le simulateur est remplaçable par du vrai matériel

---

## 6. Pitch entretien (Schneider Electric & ESN)
- **Le problème** : les équipements de labo restent allumés la nuit et le week-end → gaspillage.
- **La solution** : sélection visuelle, plannings de veille/arrêt récurrents, scheduler automatique, mesure des économies.
- **Points techniques à mettre en avant** :
  1. Sécurité JWT stateless + rôles + contrôle d'accès par méthode
  2. Logique métier testée : fenêtres qui traversent minuit, priorité OFF > SLEEP
  3. Scheduler idempotent basé sur l'« état désiré » (robuste aux redémarrages), `Clock` injectable
  4. Traçabilité complète (audit) — exigence fréquente en industrie
  5. Architecture prête pour du vrai matériel (`EquipmentDriver`)
- **Chiffre démo** : « Sur le labo simulé (20 équipements), ≈ X kWh / semaine économisés, soit Y € / an. »

---

## 7. Ressources
- Spring Boot reference : https://docs.spring.io/spring-boot/
- Spring Security (architecture des filtres) : https://docs.spring.io/spring-security/reference/servlet/architecture.html
- Scheduling : https://docs.spring.io/spring-framework/reference/integration/scheduling.html
- Angular (tutoriel officiel, standalone + signals) : https://angular.dev/tutorials
- Angular Material : https://material.angular.io
- Flyway : https://documentation.red-gate.com/flyway
- Testcontainers : https://java.testcontainers.org
