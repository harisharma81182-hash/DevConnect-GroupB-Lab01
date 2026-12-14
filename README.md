# DevConnect API — Lab 01 (Group B)

Spring Boot REST API with **Developer** and **Project** modules. DTOs are used at the API boundary,
services contain the logic and mapping, and Spring Data JPA (PostgreSQL) handles persistence.

- **Group:** B (starter: `ayushsharmasst/DevConnectGroupB`)
- **Stack:** Java 17+, Spring Boot 4, Spring Data JPA / Hibernate, PostgreSQL

## Setup

1. Create the database. Either use the default `postgres` user:
   ```bash
   createdb -U postgres -h localhost devconnectB
   ```
   (then set `DB_USERNAME=postgres`), or create the user the properties file expects by default:
   ```sql
   CREATE USER devconnect_b WITH PASSWORD 'your_password';
   CREATE DATABASE "devconnectB" OWNER devconnect_b;
   ```
2. The password is **not** stored in the repo. It is read from environment variables:

   | Variable      | Default                                       |
   |---------------|-----------------------------------------------|
   | `DB_URL`      | `jdbc:postgresql://localhost:5432/devconnectB` |
   | `DB_USERNAME` | `devconnect_b`                                |
   | `DB_PASSWORD` | *(empty — must be set)*                       |

3. Run:
   ```bash
   # macOS / Linux
   DB_PASSWORD=your_password ./mvnw spring-boot:run
   # Windows PowerShell (prompts for the password so it isn't saved in history)
   $env:DB_USERNAME="postgres"; $env:DB_PASSWORD = Read-Host "Postgres password"
   .\mvnw.cmd spring-boot:run
   ```
   In IntelliJ: Run configuration → Environment variables → `DB_PASSWORD=your_password`.

Tables are created by Hibernate (`ddl-auto=update`). The app runs on `http://localhost:8080`.

## Endpoints

### Developers — `/api/v1/developers`

| Method | Path                     | Body                        | Success | Errors |
|--------|--------------------------|-----------------------------|---------|--------|
| POST   | `/`                      | `CreateDeveloperRequestDTO` | 201 `DeveloperResponseDTO` | 400 missing field, 409 duplicate |
| GET    | `/`                      | –                           | 200 `List<DeveloperSummaryDTO>` | – |
| GET    | `/{id}`                  | –                           | 200 `DeveloperResponseDTO` | 404 |
| GET    | `/search?skill=java`     | –                           | 200 `List<DeveloperSummaryDTO>` (`[]` if none) | 400 blank skill |
| PUT    | `/{id}`                  | `UpdateDeveloperRequestDTO` | 200 `DeveloperResponseDTO` | 400, 404, 409 |
| PATCH  | `/{id}`                  | `PatchDeveloperRequestDTO`  | 200 `DeveloperResponseDTO` | 400, 404, 409 |

### Projects — `/api/v1/projects`

| Method | Path                         | Body                      | Success | Errors |
|--------|------------------------------|---------------------------|---------|--------|
| POST   | `/`                          | `CreateProjectRequestDTO` | 201 `ProjectResponseDTO` | 400, 404 unknown owner/member, 409 duplicate title |
| GET    | `/`                          | –                         | 200 `List<ProjectSummaryDTO>` | – |
| GET    | `/{id}`                      | –                         | 200 `ProjectResponseDTO` | 404 |
| GET    | `/search?skill=java`         | –                         | 200 `List<ProjectSummaryDTO>` | 400 blank skill |
| GET    | `/developer/{developerId}`   | –                         | 200 `List<ProjectSummaryDTO>` | 404 unknown developer |
| PUT    | `/{id}`                      | `UpdateProjectRequestDTO` | 200 `ProjectResponseDTO` | 400, 404, 409 |
| PATCH  | `/{id}`                      | `PatchProjectRequestDTO`  | 200 `ProjectResponseDTO` | 400, 404, 409 |

Empty results always return `200` with `[]`. Error responses use Spring Boot's default error JSON;
the `message` field explains the reason.

## DTO contracts

`id`, `createdAt`, `updatedAt` and `joinedAt` are always set by the server. Sending them has no effect.

### Developer

**Request fields** (create / PUT / PATCH):

| Field | Type | Create | PUT | PATCH |
|-------|------|--------|-----|-------|
| `name`, `email`, `phoneNumber`, `bio` | string | required | required | optional, cannot be blank |
| `city`, `gitHubUrl`, `linkedInUrl` | string | optional | optional (omitted = cleared) | optional (`""` = clear) |
| `yearsOfExperience` | number ≥ 0 | **required** (starter's `@NotNull`) | optional (omitted = cleared) | optional |
| `skills` | string[] of skill names | optional | optional (omitted = no skills) | optional, replaces the whole list |

- `gitHubUrl` holds a GitHub **username** (e.g. `asha`), as the starter's `@Pattern` defines it.
- POST uses the starter's `@Valid` annotations on `CreateDeveloperRequestDTO`. A failed rule returns `400`.
  The phone rule is 10–15 digits, optionally starting with `+`.
- Skills are matched by name, ignoring case. An existing `Skill` row is reused, and an unknown name
  creates a new skill with category `General`.
- Duplicate rule: `email`, `phoneNumber`, `linkedInUrl` and `gitHubUrl` must be unique → `409`.

**`DeveloperResponseDTO`** (the starter's class, built with `DeveloperResponseDTO.from(developer)`):
`id, name, email, phoneNumber, city, bio, yearsOfExperience, githubUrl, linkedinUrl, skills (names, sorted), createdAt, updatedAt`

**`DeveloperSummaryDTO`** (lists): `developerId, name, email, city, yearsOfExperience, skills`

### Project

**Request fields:**

| Field | Type | Create | PUT | PATCH |
|-------|------|--------|-----|-------|
| `title`, `description` | string | required | required | optional, cannot be blank |
| `status` | `OPEN` / `IN_PROGRESS` / `COMPLETED` / `CANCELLED` | optional (default `OPEN`) | required | optional |
| `ownerId` | developer id | required | required | optional |
| `members` | `[{developerId, role}]` | optional | optional (omitted = no members) | optional, replaces the whole list |

- `role` is `ADMIN`, `MENTOR` or `CONTRIBUTOR` (default `CONTRIBUTOR`). The owner comes from
  `ownerId`, so the owner cannot be listed in `members` and `OWNER` cannot be used as a member role.
  A developer listed twice gives `400`.
- Owner and member ids are looked up through `DeveloperRepository` before they are linked. An
  unknown id gives `404`.
- Duplicate rule: one owner cannot have two projects with the same title (ignoring case) → `409`.
- Members that stay in the list keep their row and `joinedAt`. Only removed ones are deleted.

**`ProjectResponseDTO`:** `projectId, title, description, status, owner {developerId, name},
members [{developerId, name, role, joinedAt}], createdAt, updatedAt`

**`ProjectSummaryDTO`** (lists): `projectId, title, status, owner {developerId, name}, memberCount`

Related records are always IDs or small summary objects, never nested entities, so there is no recursion.

### PATCH and explicit `null`

PATCH bodies are plain DTOs, so an omitted field and a field sent as `null` look the same.
**Both mean "leave unchanged".** To clear an optional developer text field (`city`, `gitHubUrl`,
`linkedInUrl`), send an empty string `""`. Required fields cannot be cleared.

## Queries (repository layer)

- Standard CRUD and id lookups: `JpaRepository` (`findAll`, `findById`, `existsById`, `saveAndFlush`).
- Derived queries: `findByEmail`, `findByPhoneNumber`, `findByLinkedInURL`, `findByGithubInURL`,
  `findByNameIgnoreCase` (skills), `existsByOwnerDeveloperIdAndTitleIgnoreCase[AndProjectIdNot]`.
- JPQL with bound parameters:
  - **Developer skill search:** join `Developer.skills` and match `Skill.name` (case-insensitive), with `DISTINCT`.
  - **Project skill search:** `Project` has no skills of its own, so a project matches when its
    **owner or any member** has the skill (joins `owner.skills` and `members.developer.skills`), with `DISTINCT`.
  - **Projects by developer:** projects where the developer is the **owner or a member**, with `DISTINCT`.

## Changes to the starter

Built on the latest starter commit (`3039df8`, "DeveloperResponseDTO and CreateDeveloperRequestDTO created…").

- `DeveloperResponseDTO` had private fields with **no getters**, so Jackson returned `{}`. Added getters, plus
  `phoneNumber` and `city`.
- `CreateDeveloperRequestDTO` phone `@Pattern(regexp = "")` rejected every phone number once `@Valid` was on.
  It now accepts 10–15 digits. Added the optional `city` and `skills` fields.
- `Developer.setSkills` used to *append*, so PUT/PATCH could never remove a skill. It now replaces the list.
- `Project`: added the missing getters/setters and `orphanRemoval = true` on `members`, so
  removed members are deleted.
- Removed the broken native query `existsByEmailOrPhoneNumber` (`SELECT COUNT FROM ...`) and fixed the
  skill JPQL (`LOWER(s)` → `LOWER(s.name)`, since `skills` is a collection of `Skill` entities).
- Removed the committed DB password; it now comes from `DB_PASSWORD`.

## Checks performed

Tested locally on Windows (Java 21, PostgreSQL 16) on 14 Dec 2026, using Postman and a browser.

- [x] App starts and connects to PostgreSQL (`Started DevConnectApplication`); `GET /health` responds.
- [x] Postman collection run (`DevConnect-Lab01.postman_collection.json`): **35 of 36 checks passed, 0 errors**.
  The one failure was in the test itself: it expected skills as `["Java","Docker"]`, but the starter's
  `DeveloperResponseDTO` returns them sorted (`["Docker","Java"]`). The test expectation was corrected; no API change.
- [x] Create developer → 201; get by id; list all.
- [x] Duplicate email → 409; missing required field → 400; unknown id → 404.
- [x] Skill search: matching (`java` returns both developers once each, no duplicates) and non-matching (`cobol` → `[]`).
- [x] PUT developer → all fields replaced, omitted optional field cleared.
- [x] PATCH developer with only `city` → other fields unchanged.
- [x] Create project with a member; duplicate title for same owner → 409; unknown owner → 404.
- [x] Project skill search through a member's skill; non-matching → `[]`.
- [x] Projects of a developer who is only a member → found; unknown developer → 404.
- [x] PUT and PATCH project; PATCH with only `status` keeps title and members.
- [x] App restarted twice → `GET /api/v1/developers` still returned the same developers (data is stored in PostgreSQL).
- [x] Response JSON contains only DTO fields, with no recursive `owner → ownedProjects → …` nesting.

To repeat the checks: empty the database, start the app, import the collection in Postman and use **Run collection**.
The collection creates its own data, so it expects an empty database.

## Incomplete / out of scope

- Global exception handling, authentication and pagination are out of scope for this lab. Bean Validation is
  only used where the starter already had it (POST developer); other required-field checks are in the services.
- There are no DELETE endpoints, because the lab doesn't ask for them.
