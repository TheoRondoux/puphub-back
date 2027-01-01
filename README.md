# puphub-back

[![Version](https://img.shields.io/github/v/release/TheoRondoux/puphub-back?label=version)](https://github.com/TheoRondoux/puphub-back/releases)
![Java 25](https://img.shields.io/badge/Java-25-orange)
![Spring Boot 4.2.1](https://img.shields.io/badge/Spring_Boot-4.2.1-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
[![Licence AGPL v3](https://img.shields.io/badge/licence-AGPL_v3-blue)](LICENSE)

L'API de PupHub, le carnet de ton chiot, de son arrivée à ses premiers exploits.

PupHub est une application auto-hébergée qui suit l'apprentissage d'un chiot : la propreté, les balades, l'obéissance et la solitude, seul ou à plusieurs. **Ce dépôt ne contient que le back.** L'interface est dans [puphub](https://github.com/TheoRondoux/puphub) : c'est là qu'il faut aller pour découvrir l'application et l'installer en entier.

| Dépôt | Contenu | Image |
| --- | --- | --- |
| [puphub](https://github.com/TheoRondoux/puphub) | Front React, sert l'application et relaie `/api` vers le back | `ghcr.io/theorondoux/puphub` |
| [puphub-back](https://github.com/TheoRondoux/puphub-back) | API Java et base PostgreSQL (ce dépôt) | `ghcr.io/theorondoux/puphub-back` |

```
navigateur → reverse proxy + Authelia → puphub (front) → puphub-back → PostgreSQL
```

Java 25, Spring Boot 4, Lombok, MapStruct, Flyway, PostgreSQL 16.

## Sommaire

- [Démarrer en local](#démarrer-en-local)
- [Configuration](#configuration)
- [Déployer](#déployer)
- [Comptes et partage](#comptes-et-partage)
- [API](#api)
- [Règles métier](#règles-métier)
- [Développer](#développer)
- [Publier une version](#publier-une-version)
- [Licence](#licence)

## Démarrer en local

Tout dans Docker, base et API sur `http://localhost:8080` :

```bash
docker compose up -d --build
```

Pour développer, avec JDK 25 et seulement la base dans Docker :

```bash
docker compose up -d db
```

```bash
DB_USER=puphub DB_PASSWORD=puphub SERVER_ADDRESS=127.0.0.1 APP_AUTH_USER_HEADER=Remote-User ./mvnw spring-boot:run
```

Sans Authelia, on indique soi-même le compte dans l'en-tête :

```bash
curl -H 'Remote-User: dev' -H 'Content-Type: application/json' -d '{"name":"Milo","birthDate":"2026-08-14"}' http://localhost:8080/api/v1/puppies
```

```bash
curl -H 'Remote-User: dev' http://localhost:8080/api/v1/puppies
```

Pour l'interface, lancer ensuite [puphub](https://github.com/TheoRondoux/puphub) avec `npm run dev`.

## Configuration

| Variable | Rôle | Défaut |
| --- | --- | --- |
| `DB_URL` | URL JDBC de la base | `jdbc:postgresql://localhost:5432/puphub` |
| `DB_USER` | Utilisateur de la base | obligatoire |
| `DB_PASSWORD` | Mot de passe de la base | obligatoire |
| `APP_AUTH_USER_HEADER` | En-tête qui porte le compte, `Remote-User` avec Authelia | obligatoire |
| `SERVER_ADDRESS` | Interface d'écoute | obligatoire (`0.0.0.0` dans l'image Docker) |
| `APP_TIME_ZONE` | Fuseau qui définit « aujourd'hui » et les nuits | `Europe/Paris` |
| `APP_CORS_ORIGINS` | Origines autorisées, séparées par des virgules | `http://localhost:3000,http://localhost:5173` |
| `VAPID_PUBLIC_KEY` | Clé publique des notifications | vide : notifications désactivées |
| `VAPID_PRIVATE_KEY` | Clé privée des notifications, à garder secrète | vide |
| `VAPID_SUBJECT` | Contact transmis aux services de push, `mailto:…` ou `https://…` | vide |

### Notifications

Les rappels sont envoyés en notifications Web Push. Pour les activer, générer une paire de clés VAPID, une seule fois par installation :

```bash
npx web-push generate-vapid-keys
```

Renseigner ensuite les trois variables, par exemple dans un fichier `.env` à côté de `docker-compose.yml` (ignoré par git) :

```
VAPID_PUBLIC_KEY=<Public Key>
VAPID_PRIVATE_KEY=<Private Key>
VAPID_SUBJECT=mailto:moi@exemple.fr
```

- Sans aucune des trois, l'application démarre normalement et les routes `/push` répondent 503.
- Avec une partie seulement, ou des clés invalides, le démarrage échoue.
- Changer de clés invalide les abonnements existants : chaque appareil doit se réabonner.
- Le back doit pouvoir joindre en HTTPS les services de push des navigateurs (Google, Mozilla, Apple).

## Déployer

Un exemple complet (base, back et front) se trouve dans le README de [puphub](https://github.com/TheoRondoux/puphub).

- **L'API fait confiance à l'en-tête du compte.** Elle ne doit être joignable que par le front ou le reverse proxy, et le reverse proxy qui authentifie doit écraser tout `Remote-User` envoyé par le client.
- Définir `DB_PASSWORD` avant la première création de la base.
- Définir `APP_CORS_ORIGINS` avec l'adresse publique de l'application.
- Les migrations de base (Flyway, `src/main/resources/db/migration`) s'appliquent au démarrage. **Sauvegarder la base avant chaque montée de version.**

## Comptes et partage

PupHub ne gère pas les comptes : Authelia (ou un équivalent) authentifie et transmet l'identifiant. Sans lui, l'API répond 401.

Un compte suit au plus un chiot. Celui qui le crée est `OWNER`, les personnes invitées sont `MEMBER`.

| | `OWNER` | `MEMBER` |
| --- | --- | --- |
| Consulter et saisir | oui | oui |
| Inviter, retirer des membres | oui | non |
| Supprimer le chiot | oui | non |
| Quitter le partage | non | oui |

1. Le propriétaire génère un code `XXX-XXX` (chiffres et majuscules). Un nouveau code remplace le précédent.
2. L'autre personne, qui a déjà un compte Authelia, le saisit. Tiret et majuscules sont facultatifs.
3. Le code est supprimé dès qu'il a servi. Sans usage, il expire au bout de 7 jours.

Après 5 essais ratés en 15 minutes, un compte reçoit 429 (compteur en mémoire, remis à zéro au redémarrage).

## API

Préfixe : `/api/v1`. JSON en camelCase, dates `2026-12-27`, heures `16:20`, date et heure `2026-12-27T16:20:00`, erreurs au format Problem Details.

### Profil et partage

| Méthode et chemin | Rôle | Corps |
| --- | --- | --- |
| `GET /puppies` | Le chiot du compte, ou 404 | |
| `POST /puppies` | Créer un chiot | `name`, puis `birthDate` ou `ageAtArrivalMonths` et `arrivalDate` |
| `GET`, `PUT`, `DELETE /puppies/{id}` | Lire, modifier, supprimer | comme à la création |
| `GET`, `PUT /puppies/{id}/photo` | Photo JPEG, PNG ou WebP, 5 Mo au plus | multipart, champ `file` |
| `POST /puppies/{id}/invitations` | Générer un code (propriétaire) | |
| `POST /invitations/accept` | Rejoindre un chiot | `code` |
| `GET /puppies/{id}/members` | Lister les membres | |
| `DELETE /puppies/{id}/members/{username}` | Retirer un membre, ou partir | |

### Suivi

Tous les chemins qui suivent commencent par `/puppies/{id}`.

| Méthode et chemin | Rôle | Corps |
| --- | --- | --- |
| `GET /dashboard` | Résumé du jour | |
| `GET`, `POST /needs` ; `PUT`, `DELETE /needs/{needId}` | Besoins | `type` (`PEE`, `POO`), `occurredAt`, `outdoor`, `location`, `note` |
| `GET`, `POST /walks` ; `PUT`, `DELETE /walks/{walkId}` | Balades | `startedAt`, `durationMinutes`, `location`, `note` |
| `GET`, `POST /exercises` ; `PUT`, `DELETE /exercises/{exerciseId}` | Obéissance et solitude | `commandId` ou `aloneMinutes`, `success`, `occurredAt`, `note` |
| `GET`, `POST /commands` ; `DELETE /commands/{commandId}` | Commandes suivies | `name` |
| `GET`, `POST /solitude-steps` ; `DELETE /solitude-steps/{stepId}` | Paliers de solitude | `minutes` |
| `GET /days/{date}` ; `POST /days/{date}/steps` | Étapes d'une journée | `title` ou `titleCode`, `category`, `status`, `plannedTime`, `actualTime`, `location`, `note` |
| `PUT`, `DELETE /days/steps/{stepId}` | Modifier une étape | comme ci-dessus |
| `GET`, `PUT /reminder-settings` | Horaires et rappels | `walkTimes`, `mealTimes`, `walkReminderMinutesBefore`, `solitudeTime`, silence la nuit (communs au carnet) |
| `GET /achievements` | Tampons | |
| `POST /achievements/{code}/acknowledge` | Marquer un tampon comme vu (`?targetMinutes=` pour `ALONE`, `?commandId=` pour `COMMAND`) | |
| `GET`, `PUT /goals` | Objectifs de propreté | `nightStreakGoal`, `dayStreakGoal` |
| `GET`, `POST /checklist` ; `PUT`, `DELETE /checklist/{itemId}` | Avant l'arrivée | `label`, `checked`, `category` (`EQUIPMENT`, `PREPARATION`) |

Valeurs d'une étape : `category` vaut `MEAL`, `WALK`, `EXERCISE`, `SOLITUDE` ou `OTHER` ; `status` vaut `TODO`, `DONE`, `PARTIAL` ou `MISSED`.

Les listes `needs`, `walks` et `exercises` acceptent `?from=&to=` (30 derniers jours par défaut). Leurs éléments portent `createdBy`, le compte qui les a saisis. Le profil du chiot porte `role`.

### Notifications

Ces routes portent sur le compte, pas sur un chiot désigné : un compte sans chiot reçoit 404.

| Méthode et chemin | Rôle | Corps | Réponse |
| --- | --- | --- | --- |
| `GET /push/public-key` | Clé publique VAPID | | 200 `{"publicKey":"…"}` |
| `POST /push/subscriptions` | Abonner un appareil, ou mettre à jour le même `endpoint` | `PushSubscription.toJSON()` : `endpoint`, `keys.p256dh`, `keys.auth` | 204 |
| `DELETE /push/subscriptions` | Désabonner un de ses appareils | `endpoint` | 204 |

| `GET /push/preferences` | Les rappels que le compte veut recevoir | | 200, comme ci-dessous |
| `PUT /push/preferences` | Les choisir, pour tous ses appareils | `walkReminderEnabled`, `mealReminderEnabled`, `solitudeReminderEnabled` | 200 |

L'`endpoint` doit être une URL `https` vers une adresse publique.

Chaque message porte des données, que le service worker du front met en mots :

```json
{"type":"WALK","titleCode":"MORNING_WALK","title":null,"date":"2027-03-10","plannedTime":"08:00:00","puppyName":"Milo"}
```

`type` vaut `WALK`, `MEAL` ou `SOLITUDE` ; `date` et `plannedTime` sont ceux de l'étape (et non l'heure d'envoi). Un `title` non nul est prioritaire sur `titleCode` ; `titleCode` peut être nul.

### Erreurs

| Code | Cause |
| --- | --- |
| 400 | Corps ou paramètre invalide |
| 401 | En-tête du compte absent |
| 403 | Chiot d'un autre compte, ou action réservée au propriétaire |
| 404 | Élément inexistant, code d'invitation inconnu ou expiré, compte sans chiot |
| 409 | Compte qui a déjà un chiot, doublon, départ du propriétaire |
| 415 | Photo dans un format refusé |
| 429 | Trop d'essais de code |
| 503 | Notifications non configurées sur le serveur |

## Règles métier

**Nouveau chiot.** Il reçoit des horaires (5 sorties, 3 repas, silence de 22 h à 7 h), 6 commandes, des paliers de solitude de 30, 60, 120 et 240 minutes, et une checklist par défaut. Tout est modifiable.

**Propreté.**
- `outdoor: false` signifie un accident.
- La nuit correspond à la plage « silence la nuit » des rappels.
- Un jour compte dans la série s'il a au moins un besoin saisi et aucun accident.
- Une nuit est propre si aucun accident n'y est saisi, à partir du premier besoin enregistré.

**Tampons.**
- Ils récompensent la propreté de jour et de nuit, chaque palier de solitude et chaque commande. « Chiot parfait » demande tous les autres.
- Une commande est acquise quand ses 5 derniers essais sont réussis.
- Un tampon obtenu le reste. Tant qu'il n'est pas marqué comme vu, il apparaît dans `newAchievements` du tableau de bord, pour tous les membres.
- Supprimer une commande ou un palier retire son tampon de la liste.

**Journée.** Les étapes sont générées depuis les horaires, jamais pour un jour passé. Enregistrer une balade coche la sortie prévue la plus proche, à 90 minutes près.

**Libellés.** L'API n'en rédige pas pour ce qu'elle génère : le front traduit les codes (tampons et `titleCode` des étapes : `BREAKFAST`, `LUNCH`, `DINNER`, `MORNING_WALK`, `WALK`, `LAST_WALK`, `SOLITUDE_SESSION`). Un `title` saisi est prioritaire.

**Rappels.** Envoyés chaque minute, dans le fuseau `APP_TIME_ZONE`, à tous les appareils abonnés des membres du chiot.
- Ils partent des étapes du jour encore `TODO`, générées au besoin même si personne n'a ouvert l'application. Une heure modifiée ou une étape ajoutée à la main est suivie.
- Sorties : `walkReminderMinutesBefore` minutes avant. Repas et solitude : à l'heure de l'étape. Les étapes `EXERCISE` et `OTHER` n'ont pas de rappel. Sans palier de solitude, il n'y a pas d'étape, donc pas de rappel de solitude.
- Chaque compte active ou coupe chaque type (`/push/preferences`), activé par défaut. Ce choix vaut pour tous ses appareils et survit à un réabonnement ; il est oublié si le compte quitte le carnet. Les horaires, le délai avant sortie et le silence la nuit restent communs (`/reminder-settings`).
- Silence la nuit : rien de `quietStart` (compris) à `quietEnd` (exclu), et ce qui tombait pendant la nuit n'est pas rattrapé.
- Un rappel ne part qu'une fois. Après une coupure, ceux qui ont plus de 5 minutes de retard sont abandonnés. Un envoi qui échoue n'est pas retenté.
- Les services de push gardent un message au plus 15 minutes pour un appareil injoignable (urgence `high`). Un abonnement qu'ils ne connaissent plus (404 ou 410) est supprimé.

**Date d'arrivée.** Aucun rappel tant que `arrivalDate` est dans le futur ; ils commencent le jour même, heures de silence comprises. Sans date d'arrivée, ils sont envoyés normalement. Un changement de date s'applique dès la minute suivante.

## Développer

MVC en couches, sous `src/main/java/fr/thrx/puphub` :

| Package | Rôle |
| --- | --- |
| `controller` | Routes HTTP et validation ; délègue aux services |
| `service` | Logique métier et transactions |
| `repository` | Accès aux données (Spring Data JPA) |
| `model` | Entités et énumérations |
| `dto` | Corps des requêtes et des réponses (la vue, en JSON) |
| `mapper` | Conversions entre entités et DTO (MapStruct) |
| `config`, `exception` | Configuration, authentification et gestion des erreurs |

L'accès à un chiot est vérifié en un seul endroit, `AuthenticationInterceptor`, pour toute route qui contient `{puppyId}`.

Le chiffrement et la signature Web Push viennent de [`com.interaso:webpush`](https://github.com/interaso/webpush) (MIT), qui s'appuie sur la cryptographie du JDK, sans autre dépendance que la bibliothèque standard Kotlin. L'envoi HTTP est fait par `WebPushSender`.

Tests d'intégration (Docker requis, via Testcontainers), avec les variables obligatoires :

```bash
DB_USER=puphub DB_PASSWORD=puphub SERVER_ADDRESS=127.0.0.1 APP_AUTH_USER_HEADER=Remote-User ./mvnw verify
```

Le contrat de l'API est repris par les types du front, dans `src/api/` de [puphub](https://github.com/TheoRondoux/puphub) : un changement de DTO se répercute des deux côtés.

## Publier une version

Publier une release GitHub avec un tag `1.2.3` (ou `v1.2.3`) lance les tests, construit l'image et la pousse sur `ghcr.io/theorondoux/puphub-back` (tags `1.2.3`, `1.2` et `latest`, sauf `latest` pour une pré-version). La version du pom est celle du tag ; une fois l'image publiée, le workflow la commite sur `main` (`chore: version 1.2.3`). `main` doit accepter les push de GitHub Actions.

## Licence

Copyright (C) 2026 Théo Rondoux

PupHub est distribué sous licence [GNU AGPL v3](LICENSE). Tu peux l'utiliser, le modifier et le redistribuer ; une version modifiée, même seulement proposée en ligne, doit publier son code source sous la même licence.
