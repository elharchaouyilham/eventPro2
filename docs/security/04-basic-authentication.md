# 04 — HTTP Basic Authentication

## 1. Définition
HTTP Basic Authentication est un mécanisme simple défini par la **RFC 7617**. Le client envoie ses identifiants à chaque requête via l'en-tête HTTP `Authorization`.

## 2. Format du header
1. Construire la chaîne : `username:password`
2. Encoder en Base64
3. Envoyer : `Authorization: Basic <valeur_base64>`

Exemple EventPro :
- identifiants : `client:Client@123`
- header : `Authorization: Basic Y2xpZW50OkNsaWVudEAxMjM=`

## 3. Base64 : encodage, pas chiffrement
- **Encodage** : transformation réversible de représentation (Base64). N'importe qui peut décoder.
- **Chiffrement** : transformation cryptographique nécessitant une clé pour retrouver le contenu.

Conséquence : Basic Auth sans HTTPS expose les identifiants en clair sur le réseau.

## 4. Rôle de `BasicAuthenticationFilter`
- Intercepte la requête.
- Lit et parse le header `Authorization`.
- Décode Base64 et extrait username/password.
- Délègue l'authentification à `AuthenticationManager`.
- En succès, place l'`Authentication` dans le `SecurityContextHolder`.

## 5. Challenge `WWW-Authenticate`
Quand l'accès nécessite une authentification et qu'elle échoue/manque, le serveur peut répondre :
- `401 Unauthorized`
- `WWW-Authenticate: Basic realm="EventPro"`

Dans EventPro, le realm est configuré avec `httpBasic(basic -> basic.realmName("EventPro"))`.

## 6. Avantages et limites

| Avantages | Limites |
|---|---|
| Simple à mettre en place | Identifiants envoyés à chaque requête |
| Standard HTTP supporté par Postman/cURL/navigateurs | Base64 réversible (pas de confidentialité) |
| Adapté aux API internes, POC, scripts | Pas de logout natif côté serveur (stateless) |
| Facile à tester | Vulnérable au brute force sans protections |
| | Peu adapté aux applications grand public sans couche supplémentaire |

## 7. Importance de HTTPS
HTTPS/TLS est obligatoire pour protéger :
- la confidentialité des identifiants ;
- l'intégrité des requêtes ;
- l'authenticité du serveur.

Sans HTTPS, un attaquant peut intercepter `Authorization: Basic ...` et rejouer les identifiants.

## 8. Implémentation EventPro
- Dépendance : `spring-boot-starter-security`.
- Configuration : `SecurityConfig`.
- Mode : `STATELESS`.
- Realm : `EventPro`.
- Utilisateurs en mémoire : `admin`, `organisateur`, `agent`, `client` (mots de passe BCrypt).
- Erreurs JSON personnalisées : 401 / 403.

## 9. Schéma — Fonctionnement HTTP Basic

```mermaid
sequenceDiagram
    participant C as Client (Postman/cURL)
    participant F as BasicAuthenticationFilter
    participant M as AuthenticationManager
    participant P as DaoAuthenticationProvider
    participant U as UserDetailsService
    participant E as PasswordEncoder
    participant S as SecurityContextHolder
    participant A as AuthorizationFilter
    participant API as Controller EventPro

    C->>F: GET /api/v1/auth/me\nAuthorization: Basic base64(user:pass)
    F->>F: Decode Base64 -> username/password
    F->>M: UsernamePasswordAuthenticationToken
    M->>P: authenticate()
    P->>U: loadUserByUsername(username)
    U-->>P: UserDetails (hash BCrypt + roles)
    P->>E: matches(rawPassword, hash)
    E-->>P: true/false
    alt Identifiants valides
        P-->>F: Authentication (ROLE_*)
        F->>S: setAuthentication(...)
        F->>A: suite de la chaine
        A-->>API: acces autorise
        API-->>C: 200 JSON
    else Identifiants invalides / absents
        P-->>F: AuthenticationException
        F-->>C: 401 + WWW-Authenticate: Basic realm="EventPro"
    end
```

## 10. Schéma — Vérification des identifiants

```mermaid
flowchart LR
    A[Identifiants recus\nusername + password] --> B[UserDetailsService]
    B --> C{Utilisateur trouve ?}
    C -- Non --> D[Echec authentification\n401]
    C -- Oui --> E[UserDetails + hash BCrypt]
    E --> F[PasswordEncoder.matches]
    F --> G{Mot de passe valide ?}
    G -- Non --> D
    G -- Oui --> H[Authorities / roles charges]
    H --> I[Authentication valide]
```

## Sources
- RFC 7617 : https://www.rfc-editor.org/rfc/rfc7617
- Spring Security HTTP Basic : https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/basic.html
- MDN Authorization header : https://developer.mozilla.org/en-US/docs/Web/HTTP/Headers/Authorization
