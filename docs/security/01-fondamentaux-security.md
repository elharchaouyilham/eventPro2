# 01 — Fondamentaux de la sécurité Web

## 1. Authentification et autorisation

### Définitions
- **Authentification (Authentication)** : processus qui vérifie l'identité d'un acteur (utilisateur, service, agent). Elle répond à la question : *« Qui es-tu ? »*.
- **Autorisation (Authorization)** : processus qui détermine ce qu'un acteur authentifié a le droit de faire. Elle répond à la question : *« Qu'as-tu le droit de faire ? »*.

### Différence
| Critère | Authentification | Autorisation |
|---|---|---|
| Question | Qui êtes-vous ? | Que pouvez-vous faire ? |
| Moment | Avant l'autorisation | Après l'authentification |
| Donnée d'entrée | Identifiants, token, certificat | Identité + rôles/permissions |
| Exemple EventPro | `client` se connecte en Basic Auth | `client` peut créer une réservation, pas publier un événement |
| Erreur typique | Identifiants invalides | Rôle insuffisant |

### Statuts HTTP
- **401 Unauthorized** : l'utilisateur n'est pas authentifié ou ses identifiants sont invalides/absents. Dans EventPro, un appel à `GET /eventPro2/api/v1/auth/me` sans header `Authorization` renvoie 401.
- **403 Forbidden** : l'utilisateur est authentifié, mais n'a pas les droits nécessaires. Dans EventPro, un `CLIENT` authentifié qui appelle `POST /eventPro2/api/events` reçoit 403.

### Rôles, permissions et authorities
- **Rôle** : regroupement métier de permissions (ex. `ADMIN`, `ORGANISATEUR`, `AGENT_CONTROLE`, `CLIENT`).
- **Permission** : action élémentaire autorisée (ex. `event:publish`, `reservation:create`).
- **Authority** : représentation technique d'un droit dans Spring Security (`GrantedAuthority`). Un rôle est souvent exposé comme authority préfixée `ROLE_ADMIN`.

### Principe du moindre privilège
Chaque acteur ne doit disposer que des droits strictement nécessaires à ses missions.
- Un `AGENT_CONTROLE` peut valider un billet (`PATCH /api/tickets/code/{code}/scan`) mais ne doit pas créer d'événement.
- Un `CLIENT` peut créer une réservation/paiement mais ne doit pas accéder au dashboard admin.
- L'`ADMIN` dispose des droits d'administration, mais les actions sensibles restent journalisables et contrôlées.

## 2. Principales attaques Web

### 2.1 Brute Force
- **Définition** : tentative automatisée de deviner un identifiant/mot de passe par essais massifs.
- **Fonctionnement** : un attaquant envoie des milliers de combinaisons vers un endpoint protégé.
- **Exemple EventPro** : scripts cURL/Postman tentant des mots de passe sur `/api/v1/auth/me` en Basic Auth.
- **Risques** : compromission de comptes, fuite de données, actions frauduleuses.
- **Protections** : mots de passe forts, BCrypt, limitation de débit/rate limiting, verrouillage temporaire, MFA (phase ultérieure), surveillance des logs, HTTPS.

### 2.2 Cross-Site Scripting (XSS)
- **Définition** : injection de script malveillant exécuté dans le navigateur d'une victime.
- **Fonctionnement** : une entrée non échappée (formulaire, paramètre, champ stocké) est rendue dans une page et exécute du JavaScript.
- **Exemple EventPro** : un organisateur saisit `<script>...</script>` dans la description d'un événement ; si un front l'affiche sans échappement, le script s'exécute.
- **Risques** : vol de session/cookies, détournement d'actions, phishing, exfiltration de données.
- **Protections** : échappement/encodage en sortie, validation des entrées, Content Security Policy, HttpOnly, éviter `innerHTML` non sûr.

### 2.3 Cross-Site Request Forgery (CSRF)
- **Définition** : attaque qui force le navigateur d'une victime authentifiée à envoyer une requête non voulue vers une application de confiance.
- **Fonctionnement** : la victime est connectée (cookie de session). Un site malveillant déclenche une requête vers l'API cible ; le navigateur joint automatiquement les cookies.
- **Exemple EventPro** : si l'admin utilisait une session cookie, un site tiers pourrait déclencher un POST de publication/modification d'événement à son insu.
- **Risques** : actions non désirées (création, modification, suppression), fraude.
- **Protections** : token CSRF (Synchronizer Token Pattern), vérification Origin/Referer, SameSite, double submit cookie. Pour une API REST stateless sans cookie, CSRF est généralement désactivé.

### 2.4 Session Fixation
- **Définition** : attaque où l'attaquant impose un identifiant de session connu à la victime avant authentification.
- **Fonctionnement** : la victime se connecte avec un ID de session fixé ; l'attaquant réutilise ce même ID.
- **Exemple EventPro** : si un futur mode Form Login conservait le même `JSESSIONID` après login, un attaquant ayant fixé cet ID pourrait usurper la session.
- **Risques** : usurpation de session, accès non autorisé.
- **Protections** : régénérer l'ID de session après login (`changeSessionId`/`newSession`), invalider l'ancienne session, cookies sécurisés.

### 2.5 Session Hijacking
- **Définition** : vol d'un identifiant de session valide.
- **Fonctionnement** : interception réseau, XSS, malware ou fuite de logs permet de récupérer le cookie de session.
- **Exemple EventPro** : interception du cookie `JSESSIONID` sur un réseau non chiffré lors d'une session admin.
- **Risques** : prise de contrôle de compte, opérations sensibles frauduleuses.
- **Protections** : HTTPS obligatoire, `HttpOnly`, `Secure`, `SameSite`, expiration/invalidation, rotation de session, détection d'anomalies.

### 2.6 Broken Object Level Authorization (BOLA)
- **Définition** : vulnérabilité OWASP API où l'API ne vérifie pas correctement qu'un utilisateur a le droit d'accéder à un objet donné.
- **Fonctionnement** : l'attaquant change un identifiant dans l'URL (`/api/reservations/42` -> `/api/reservations/43`).
- **Exemple EventPro** : un client authentifié consulte la réservation d'un autre client en modifiant l'ID.
- **Risques** : fuite de données personnelles, fraude, violation RGPD.
- **Protections** : contrôles d'autorisation côté serveur par objet, filtrage par propriétaire, tests d'accès négatifs, IDs non prévisibles (complément, pas une sécurité).

## 3. Sécurité des communications

### HTTPS et TLS
- **HTTPS** : HTTP sur TLS. Le canal entre client et serveur est chiffré et authentifié.
- **TLS** : protocole cryptographique négociant les algorithmes, authentifiant le serveur (certificat) et établissant des clés de session.

### Confidentialité, intégrité, authenticité
- **Confidentialité** : les données échangées ne sont pas lisibles par un tiers (chiffrement).
- **Intégrité** : les données ne sont pas modifiées sans détection (MAC/AEAD).
- **Authenticité** : le client vérifie l'identité du serveur via certificat.

### HSTS
HTTP Strict Transport Security indique au navigateur de n'accéder au site qu'en HTTPS pendant une durée définie. Cela réduit les risques de downgrade et de première requête en clair (avec préchargement).

### Pourquoi HTTPS est indispensable pour HTTP Basic
Avec HTTP Basic, les identifiants sont envoyés dans `Authorization: Basic <base64(username:password)>`. Base64 est réversible : sans HTTPS, tout intermédiaire réseau peut lire ou rejouer les identifiants. HTTPS protège la confidentialité et l'intégrité de l'échange.

## 4. Sécurité des API REST

### Pourquoi le frontend ne suffit pas
Le frontend (Angular, mobile) est exécuté dans un environnement contrôlé par l'utilisateur. Il peut être contourné, modifié ou ignoré. Les règles de sécurité doivent être appliquées côté backend (Spring Security, contrôles métier).

### Risques des appels directs (Postman/cURL)
Un attaquant peut appeler directement l'API, modifier les paramètres, supprimer des headers, rejouer des requêtes, tester des IDs (BOLA) ou brute-forcer des comptes. Exemple EventPro : `curl -X POST /eventPro2/api/events` sans contrôle serveur permettrait de créer un événement.

### OWASP API Security Top 10 (2023) — points clés
| Risque | Description | Exemple EventPro |
|---|---|---|
| API1 BOLA | Accès à des objets d'autrui | Lire une réservation d'un autre client |
| API2 Broken Authentication | Authentification faible/cassée | Basic sans HTTPS, brute force |
| API3 Broken Object Property Level Authorization | Exposition/modification de propriétés sensibles | Modifier le statut d'un paiement |
| API4 Unrestricted Resource Consumption | Absence de quotas | Flood de création de réservations |
| API5 Broken Function Level Authorization | Accès à une fonction admin | Client appelant `/api/v1/admin/dashboard` |
| API6 Unrestricted Access to Sensitive Business Flows | Abus de flux métier | Réservation massive automatisée |
| API7 SSRF | Requêtes serveur vers cibles internes | URL malveillante traitée côté serveur |
| API8 Security Misconfiguration | CORS permissif, erreurs verbeuses | CORS `*` avec credentials |
| API9 Improper Inventory Management | Endpoints oubliés/non documentés | Ancien endpoint non sécurisé |
| API10 Unsafe Consumption of APIs | Confiance aveugle en API tierce | Paiement tiers non validé |

### Defense in Depth
La défense en profondeur combine plusieurs couches : HTTPS/TLS, authentification, autorisation par rôle et par objet, validation des entrées, gestion d'erreurs sûre, logs/audit, rate limiting, CORS strict, secrets externalisés, tests de sécurité. Une seule couche défaillante ne doit pas compromettre tout le système.

## Sources
- OWASP API Security Top 10 (2023) : https://owasp.org/API-Security/editions/2023/en/0x11-t10/
- OWASP Cheat Sheet Series (Authentication, CSRF, Session Management) : https://cheatsheetseries.owasp.org/
- MDN HTTP Authentication : https://developer.mozilla.org/en-US/docs/Web/HTTP/Authentication
- MDN CORS / Same-Origin Policy : https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS
- RFC 7617 (Basic Authentication) : https://www.rfc-editor.org/rfc/rfc7617
- RFC 8446 (TLS 1.3) : https://www.rfc-editor.org/rfc/rfc8446
- Spring Security Reference : https://docs.spring.io/spring-security/reference/
