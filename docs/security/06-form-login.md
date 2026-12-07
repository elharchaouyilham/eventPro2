# 06 — Form Login (documentation uniquement)

> Cette section est documentaire. Form Login n'est pas implémenté dans le POC EventPro (le projet utilise HTTP Basic en mode stateless).

## 1. Principe
Form Login est un mécanisme d'authentification basé sur une page de connexion HTML. L'utilisateur saisit son nom d'utilisateur et son mot de passe dans un formulaire, puis le navigateur envoie une requête `POST`.

## 2. Page de connexion générée automatiquement
Spring Security peut générer une page de login par défaut lorsque `formLogin()` est activé.
- Filtre impliqué : `DefaultLoginPageGeneratingFilter`.
- Utile pour un POC rapide, mais en production on fournit généralement une page personnalisée.

## 3. `UsernamePasswordAuthenticationFilter`
- Filtre dédié au traitement des identifiants soumis par formulaire.
- Par défaut, il intercepte `POST /login`.
- Il extrait les paramètres `username` et `password`.
- Il crée un token d'authentification non authentifié et le transmet à `AuthenticationManager`.

## 4. Traitement de `POST /login`
1. Le client soumet le formulaire.
2. `UsernamePasswordAuthenticationFilter` intercepte la requête.
3. Le filtre délègue à `AuthenticationManager` (`ProviderManager`).
4. `DaoAuthenticationProvider` charge l'utilisateur (`UserDetailsService`) et vérifie le mot de passe (`PasswordEncoder`).
5. En cas de succès, un `SecurityContext` authentifié est créé.

## 5. Création et stockage du `SecurityContext`
- `SecurityContextHolder` porte le contexte pour le thread courant.
- Avec Form Login (mode session), `HttpSessionSecurityContextRepository` persiste le `SecurityContext` dans la session HTTP.
- Les requêtes suivantes retrouvent l'authentification via le cookie de session.

## 6. Cookie `JSESSIONID` et erreurs
- Après authentification, le serveur crée/réutilise une session et le navigateur reçoit un cookie `JSESSIONID`.
- En cas d'échec : redirection vers la page de login avec erreur (ou handler personnalisé).
- En cas de succès : redirection vers la page demandée initialement ou URL par défaut.

## 7. Redirections et handlers
- `defaultSuccessUrl("/home", true/false)` : URL après succès.
- `failureUrl("/login?error")` : URL après échec.
- `successHandler(...)` : logique personnalisée de succès (JSON, redirection conditionnelle).
- `failureHandler(...)` : logique personnalisée d'échec.

## 8. Personnalisation avec `loginPage()` et lien avec CSRF
```java
http
    .formLogin(form -> form
        .loginPage("/login")
        .defaultSuccessUrl("/dashboard")
        .permitAll()
    );
```
- `loginPage("/login")` désactive la page par défaut et impose votre vue.
- Le formulaire doit inclure le token CSRF (Spring l'ajoute automatiquement avec Thymeleaf). Sans token CSRF valide, le `POST /login` est rejeté quand CSRF est activé.

## 9. `LogoutFilter`
- Intercepte la requête de logout (par défaut `POST /logout`).
- Invalide la session, nettoie le `SecurityContext`, supprime le cookie et redirige.

## 10. Schéma — Cycle Form Login

```mermaid
sequenceDiagram
    participant U as Utilisateur (Navigateur)
    participant F as UsernamePasswordAuthenticationFilter
    participant AM as AuthenticationManager / ProviderManager
    participant DAP as DaoAuthenticationProvider
    participant UDS as UserDetailsService
    participant PE as PasswordEncoder
    participant SCH as SecurityContextHolder
    participant SSR as HttpSessionSecurityContextRepository
    participant S as HttpSession

    U->>F: POST /login (username, password, csrf)
    F->>AM: Authentication non authentifiee
    AM->>DAP: authenticate()
    DAP->>UDS: loadUserByUsername()
    UDS-->>DAP: UserDetails
    DAP->>PE: matches(password, hash)
    alt Succes
        DAP-->>F: Authentication authentifiee
        F->>SCH: setAuthentication()
        F->>SSR: saveContext()
        SSR->>S: stocke SecurityContext
        S-->>U: Set-Cookie: JSESSIONID
        F-->>U: Redirection success (defaultSuccessUrl/successHandler)
    else Echec
        DAP-->>F: AuthenticationException
        F-->>U: Redirection failure (failureUrl/failureHandler)
    end
```

## 11. Comparaison HTTP Basic / Form Login

| Critère | HTTP Basic | Form Login |
|---|---|---|
| Transmission des identifiants | Header `Authorization: Basic base64(user:pass)` à chaque requête | Formulaire `POST /login` une fois, puis cookie de session |
| Authentification | `BasicAuthenticationFilter` | `UsernamePasswordAuthenticationFilter` |
| Sessions | Généralement `STATELESS` | Généralement `STATEFUL` |
| Stockage du `SecurityContext` | Reconstruit à chaque requête (ou non persisté) | `HttpSessionSecurityContextRepository` (session) |
| Cookies | Non requis pour l'auth | `JSESSIONID` requis |
| CSRF | Souvent désactivé en API stateless sans cookie | Doit être activé/protégé |
| Cas d'utilisation | API REST, scripts, POC, intégrations techniques | Applications web navigateur avec pages HTML |
| Avantages | Simple, standard, facile à tester | Expérience utilisateur web, session, logout naturel |
| Limites | Identifiants à chaque requête, pas de logout serveur natif | Gestion session/CSRF, plus de surface d'attaque |

## Sources
- Spring Security Form Login : https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/form.html
- Spring Security Logout : https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html
- Spring Security Session Management : https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html
