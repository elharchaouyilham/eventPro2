# Tests cURL — EventPro2 Basic Auth

Base URL (avec context-path) :

```bash
BASE_URL=http://localhost:9090/eventPro2
```

> Remarque : les endpoints réels du projet utilisent `/api/...` (ex. `/api/events`). Le brief mentionne aussi `/api/v1/...` pour certains endpoints ; dans ce projet, les endpoints ajoutés sont `/api/v1/auth/me` et `/api/v1/admin/dashboard`. Le « check-in » réel correspond à `PATCH /api/tickets/code/{code}/scan`.

## 1. Sans authentification (public)

```bash
curl -i "$BASE_URL/api/events"
```

Attendu : `200 OK`.

## 2. Sans authentification (endpoint protégé)

```bash
curl -i "$BASE_URL/api/v1/auth/me"
```

Attendu : `401 Unauthorized` + header `WWW-Authenticate: Basic realm="EventPro"`.

## 3. Identifiants valides (CLIENT)

```bash
curl -i -u client:Client@123 "$BASE_URL/api/v1/auth/me"
```

Attendu : `200 OK` avec username et authorities.

## 4. Mot de passe incorrect

```bash
curl -i -u client:badpass "$BASE_URL/api/v1/auth/me"
```

Attendu : `401 Unauthorized`.

## 5. Utilisateur inconnu

```bash
curl -i -u intrus:password "$BASE_URL/api/v1/auth/me"
```

Attendu : `401 Unauthorized`.

## 6. Rôle insuffisant (CLIENT tente de créer un événement)

```bash
curl -i -u client:Client@123 \
  -H "Content-Type: application/json" \
  -d '{"title":"Concert","description":"Live","location":"Rabat","startDate":"2026-12-10T18:00:00Z","endDate":"2026-12-10T20:00:00Z","salesOpeningDate":"2026-11-01T08:00:00Z","salesClosingDate":"2026-12-09T23:59:00Z","capacity":100,"organizerId":1,"categories":[{"categoryId":1,"unitPrice":150.00,"totalQuantity":50,"maxQuotaPerClient":4}]}' \
  "$BASE_URL/api/events"
```

Attendu : `403 Forbidden`.

## 7. Création d'événement (ORGANISATEUR)

```bash
curl -i -u organisateur:Orga@123 \
  -H "Content-Type: application/json" \
  -d '{"title":"Concert","description":"Live","location":"Rabat","startDate":"2026-12-10T18:00:00Z","endDate":"2026-12-10T20:00:00Z","salesOpeningDate":"2026-11-01T08:00:00Z","salesClosingDate":"2026-12-09T23:59:00Z","capacity":100,"organizerId":1,"categories":[{"categoryId":1,"unitPrice":150.00,"totalQuantity":50,"maxQuotaPerClient":4}]}' \
  "$BASE_URL/api/events"
```

Attendu : `201 Created` (si les données métier référencées existent).

## 8. Création de réservation (CLIENT)

```bash
curl -i -u client:Client@123 \
  -H "Content-Type: application/json" \
  -d '{"eventId":1,"clientId":1,"lines":[{"categoryId":1,"quantity":2}]}' \
  "$BASE_URL/api/reservations"
```

Attendu : `201 Created` (si l'événement/client/catégorie existent).

## 9. Réservation avec rôle insuffisant (ORGANISATEUR)

```bash
curl -i -u organisateur:Orga@123 \
  -H "Content-Type: application/json" \
  -d '{"eventId":1,"clientId":1,"lines":[{"categoryId":1,"quantity":2}]}' \
  "$BASE_URL/api/reservations"
```

Attendu : `403 Forbidden`.

## 10. Check-in / scan ticket (AGENT_CONTROLE)

```bash
curl -i -u agent:Agent@123 -X PATCH "$BASE_URL/api/tickets/code/ABC/scan"
```

Attendu : `200 OK` si le ticket existe, sinon erreur métier (mais pas 401/403).

## 11. Check-in avec rôle insuffisant (CLIENT)

```bash
curl -i -u client:Client@123 -X PATCH "$BASE_URL/api/tickets/code/ABC/scan"
```

Attendu : `403 Forbidden`.

## 12. Dashboard admin (ADMIN)

```bash
curl -i -u admin:Admin@123 "$BASE_URL/api/v1/admin/dashboard"
```

Attendu : `200 OK`.

## 13. Dashboard admin avec rôle insuffisant (ORGANISATEUR)

```bash
curl -i -u organisateur:Orga@123 "$BASE_URL/api/v1/admin/dashboard"
```

Attendu : `403 Forbidden`.

## 14. Vérifier le header `WWW-Authenticate` (401)

```bash
curl -i "$BASE_URL/api/v1/admin/dashboard"
```

Attendu : header `WWW-Authenticate: Basic realm="EventPro"`.
