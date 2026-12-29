# puphub-back

API de PupHub, l'application de suivi de l'apprentissage du chiot.

Java 25, Spring Boot 4, Lombok, Flyway, PostgreSQL.

## Architecture

MVC en couches, sous `src/main/java/fr/thrx/puphub` :

| Package | Rôle |
| --- | --- |
| `controller` | Routes HTTP et validation ; délègue aux services |
| `service` | Logique métier et transactions |
| `repository` | Accès aux données (Spring Data JPA) |
| `model` | Entités et énumérations |
| `dto` | Corps des requêtes et des réponses (la vue, en JSON) |
| `mapper` | Conversions entre entités et DTO (MapStruct) |
| `config`, `exception` | Configuration et gestion des erreurs |

## Lancer

Tout dans Docker (base et API sur `http://localhost:8080`) :

```bash
docker compose up -d --build
```

Pour développer, seulement la base dans Docker :

```bash
docker compose up -d db
```

```bash
./mvnw spring-boot:run
```

En production, définir `DB_PASSWORD` (avant la première création de la base) et `APP_CORS_ORIGINS`, par exemple dans un fichier `.env` à côté de `docker-compose.yml`.

Tests (Docker requis, via Testcontainers) :

```bash
./mvnw verify
```

Variables : `DB_URL`, `DB_USER`, `DB_PASSWORD`, `APP_TIME_ZONE` (défaut `Europe/Paris`), `APP_CORS_ORIGINS`.

Les migrations sont dans `src/main/resources/db/migration`.

## Publier une version

Publier une release GitHub avec un tag `v1.2.3` construit l'image et la pousse sur `ghcr.io/<propriétaire>/puphub-back` (tags `1.2.3`, `1.2` et `latest`, sauf `latest` pour une pré-version). La version du pom est celle du tag ; une fois l'image publiée, le workflow la commite sur `main` (`chore: version 1.2.3`). Rien n'est à modifier à la main, mais `main` doit accepter les push de GitHub Actions.

## Comptes

L'authentification est faite par Authelia, devant l'API : le reverse proxy transmet l'identifiant du compte dans l'en-tête `Remote-User` (`APP_AUTH_USER_HEADER` pour le changer). Sans lui, l'API répond 401.

- Un compte a au plus un chiot (un second `POST /api/v1/puppies` répond 409).
- `GET /api/v1/puppies` renvoie le chiot du compte, ou 404 s'il n'en a pas.
- Le chiot d'un autre compte répond 403, un chiot inexistant 404.

## Partage

Un chiot peut être partagé entre plusieurs comptes. Celui qui l'a créé est `OWNER`, les autres sont `MEMBER` (champ `role` du profil). Un membre consulte et saisit tout ; seul le propriétaire invite, retire des membres et supprime le chiot.

- Le propriétaire génère un code `XXX-XXX` (chiffres et majuscules), à usage unique et valable 7 jours. Un nouveau code remplace le précédent.
- L'invité, qui doit déjà avoir un compte Authelia, saisit le code (tiret et majuscules facultatifs). S'il a déjà un chiot, la réponse est 409.
- Après 5 essais ratés en 15 minutes, un compte reçoit 429 (compteur en mémoire, remis à zéro au redémarrage).
- Un membre peut partir ; le propriétaire ne le peut pas.
- Les besoins, balades et exercices portent leur auteur (`createdBy`). Les rappels et l'acquittement des succès sont communs.

L'API fait confiance à cet en-tête. Elle ne doit être joignable **que** par le proxy, qui doit écraser tout `Remote-User` envoyé par le client. Elle écoute sur `127.0.0.1` par défaut (`SERVER_ADDRESS` pour le changer).

En local, sans Authelia :

```bash
curl -H 'Remote-User: dev' http://localhost:8080/api/v1/puppies
```

## Endpoints

Préfixe : `/api/v1/puppies`. JSON en camelCase, dates `2026-12-27`, heures `16:20`, erreurs au format Problem Details.

| Méthode et chemin | Écran |
| --- | --- |
| `GET`, `POST /` ; `GET`, `PUT`, `DELETE /{id}` | Profil du chiot |
| `GET`, `PUT /{id}/photo` (multipart, champ `file`) | Profil du chiot |
| `POST /{id}/invitations` ; `GET /{id}/members` ; `DELETE /{id}/members/{username}` | Partage |
| `POST /api/v1/invitations/accept` (`{"code":"XXX-XXX"}`, sans le préfixe) | Rejoindre un chiot |
| `GET /{id}/dashboard` | Tableau de bord, accueil mobile |
| `GET`, `POST /{id}/needs` ; `PUT`, `DELETE /{id}/needs/{needId}` | Besoins |
| `GET`, `POST /{id}/walks` ; `PUT`, `DELETE /{id}/walks/{walkId}` | Balades |
| `GET`, `POST /{id}/exercises` ; `PUT`, `DELETE /{id}/exercises/{exerciseId}` | Obéissance, solitude |
| `GET`, `POST /{id}/commands` ; `DELETE /{id}/commands/{commandId}` | Commandes suivies |
| `GET`, `POST /{id}/solitude-steps` ; `DELETE /{id}/solitude-steps/{stepId}` | Paliers de solitude |
| `GET /{id}/days/{date}` ; `POST /{id}/days/{date}/steps` | Ma journée |
| `PUT`, `DELETE /{id}/days/steps/{stepId}` | Modifier une étape |
| `GET`, `PUT /{id}/reminder-settings` | Rappels |
| `GET /{id}/achievements` ; `POST /{id}/achievements/{code}/acknowledge` (`?targetMinutes=` pour `ALONE`, `?commandId=` pour `COMMAND`) | Succès, « Succès débloqué ! » |
| `GET`, `PUT /{id}/goals` | Objectifs de propreté |
| `GET`, `POST /{id}/checklist` ; `PUT`, `DELETE /{id}/checklist/{itemId}` | Avant l'arrivée |

Les listes `needs`, `walks` et `exercises` acceptent `?from=&to=` (30 derniers jours par défaut).

## Règles métier

- Un besoin a un champ `outdoor` ; `false` signifie un accident.
- Une nuit correspond à la plage « silence la nuit » des rappels. Un jour compte dans la série de jour s'il a au moins un besoin saisi. Une nuit est propre si aucun accident n'y est saisi, à partir du premier besoin enregistré.
- Un nouveau chiot reçoit une checklist par défaut (`EQUIPMENT` et `PREPARATION`), modifiable comme le reste ; un élément ajouté sans catégorie va dans `PREPARATION`.
- Une commande est acquise quand ses 5 derniers essais sont réussis.
- Un succès débloqué le reste. Tant qu'il n'est pas acquitté, il apparaît dans `newAchievements` du tableau de bord.
- L'API ne rédige pas de libellés : le front traduit les codes (succès, `titleCode` des étapes : `BREAKFAST`, `LUNCH`, `DINNER`, `MORNING_WALK`, `WALK`, `LAST_WALK`, `SOLITUDE_SESSION`). Un `title` saisi par l'utilisateur est prioritaire.
- Les étapes d'une journée sont générées depuis les rappels. Enregistrer une balade coche l'étape « sortie » la plus proche (à 90 min près).

## Limites actuelles

- Les rappels sont enregistrés mais aucune notification n'est envoyée.
