# 05 — CSRF, CORS et Sessions

## 1. CSRF

### Principe
Le Cross-Site Request Forgery exploite la confiance qu'un site accorde au navigateur de l'utilisateur. Si l'utilisateur est authentifié par cookie, le navigateur peut envoyer automatiquement ce cookie vers le site cible lors d'une requête déclenchée depuis un site malveillant.

### Fonctionnement
1. La victime se connecte à EventPro (session cookie).
2. La victime visite un site malveillant.
3. Ce site déclenche une requête (POST/PUT/DELETE) vers EventPro.
4. Le navigateur joint le cookie de session.
5. Sans protection CSRF, le serveur peut traiter l'action comme légitime.

### Rôle de `CsrfFilter`
`CsrfFilter` vérifie la présence et la validité d'un token CSRF pour les requêtes modifiantes (POST, PUT, PATCH, DELETE selon configuration). Si le token est absent/invalide, la requête est rejetée.

### Tokens CSRF et Synchronizer Token Pattern
- Le serveur génère un token imprévisible lié à la session.
- Le client doit le renvoyer (header ou champ de formulaire).
- Le serveur compare le token reçu au token attendu.
- Un site tiers ne peut pas lire le token à cause de la Same-Origin Policy.

### Quand désactiver CSRF
Désactivation acceptable pour une **API REST stateless** :
- pas de session serveur ;
- pas d'authentification par cookie ;
- identifiants/token envoyés explicitement par le client (ex. Basic Auth header).

C'est le cas du POC EventPro : `SessionCreationPolicy.STATELESS` + HTTP Basic.

### Quand garder CSRF activé
- Applications avec session/cookies (`JSESSIONID`).
- Form Login.
- Applications navigateur où les cookies sont envoyés automatiquement.

## 2. CORS

### Same-Origin Policy
La Same-Origin Policy est une règle navigateur qui limite les lectures cross-origin. Deux origines diffèrent si protocole, domaine ou port diffère.
Exemple : `http://localhost:4200` (Angular) != `http://localhost:9090` (Spring Boot).

### Fonctionnement de CORS
CORS est un mécanisme HTTP qui permet au serveur d'indiquer au navigateur quelles origines sont autorisées à lire ses réponses.

### Requêtes preflight `OPTIONS`
Avant certaines requêtes (méthodes non simples, headers personnalisés comme `Authorization`, `Content-Type: application/json`), le navigateur envoie une requête `OPTIONS` pour demander l'autorisation.

### Headers CORS importants
- `Origin` (requête)
- `Access-Control-Allow-Origin`
- `Access-Control-Allow-Methods`
- `Access-Control-Allow-Headers`
- `Access-Control-Allow-Credentials`
- `Access-Control-Max-Age`

### `CorsConfigurationSource` (EventPro)
```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(List.of("http://localhost:4200"));
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
    configuration.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
}
```

### Exemple Angular / Spring Boot
- Front Angular : `http://localhost:4200`
- API Spring Boot : `http://localhost:9090/eventPro2`
- Angular appelle l'API avec `Authorization: Basic ...`.
- Le navigateur envoie `OPTIONS` (preflight), puis la requête réelle si CORS autorise l'origine.

## 3. Sessions

### `HttpSession` et `JSESSIONID`
En mode stateful, le serveur crée une `HttpSession` et envoie un cookie `JSESSIONID` au navigateur. Le navigateur renvoie ce cookie à chaque requête, permettant au serveur de retrouver le contexte.

### Attributs de cookie
- **`HttpOnly`** : cookie inaccessible au JavaScript (réduit impact XSS).
- **`Secure`** : cookie envoyé uniquement en HTTPS.
- **`SameSite`** : limite l'envoi cross-site (`Lax`, `Strict`, `None`) et réduit le risque CSRF.

### Session Fixation
Protection : changer l'identifiant de session après authentification (`sessionFixation().changeSessionId()` / `newSession()` selon besoin).

### Remember-Me
Mécanisme qui permet de réauthentifier un utilisateur après expiration de session via un cookie/token dédié. À utiliser avec prudence (expiration, révocation, empreinte).

### Logout et invalidation
En mode session :
- invalider la session serveur ;
- supprimer le cookie `JSESSIONID` ;
- nettoyer le `SecurityContext`.

### `STATEFUL` vs `STATELESS`
| Critère | STATEFUL | STATELESS |
|---|---|---|
| Session serveur | Oui | Non |
| Cookie `JSESSIONID` | Oui (souvent) | Non nécessaire |
| Contexte sécurité | Stocké en session | Reconstruit à chaque requête |
| CSRF | Important (si cookie) | Généralement non pertinent |
| Exemple | Form Login | HTTP Basic / JWT API |
| EventPro (ce POC) | Non | Oui |

## Sources
- OWASP CSRF Cheat Sheet : https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html
- Spring Security CSRF : https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
- Spring Security CORS : https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html
- MDN CORS : https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS
- MDN Set-Cookie : https://developer.mozilla.org/en-US/docs/Web/HTTP/Headers/Set-Cookie
