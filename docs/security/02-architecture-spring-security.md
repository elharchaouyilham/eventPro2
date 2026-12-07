# 02 — Architecture interne de Spring Security

## 1. Architecture des filtres

Spring Security s'intègre dans la chaîne de filtres Servlet via un pont.

### Composants
- **`DelegatingFilterProxy`** : filtre Servlet standard enregistré par le conteneur. Il délègue le travail à un bean Spring nommé `springSecurityFilterChain`.
- **`FilterChainProxy`** : bean Spring qui contient une ou plusieurs `SecurityFilterChain` et choisit la chaîne applicable à la requête.
- **`SecurityFilterChain`** : liste ordonnée de filtres de sécurité associés à un matcher de requêtes. Dans EventPro, elle est construite par le bean `SecurityFilterChain` dans `SecurityConfig`.
- **`BasicAuthenticationFilter`** : lit le header `Authorization: Basic ...`, décode Base64, construit un token d'authentification et délègue au `AuthenticationManager`.
- **`UsernamePasswordAuthenticationFilter`** : utilisé pour le login par formulaire (`POST /login`). Il extrait `username`/`password` du formulaire et déclenche l'authentification.
- **`ExceptionTranslationFilter`** : intercepte les `AuthenticationException` et `AccessDeniedException` levées en aval. Il déclenche l'entry point (401) ou l'access denied handler (403).
- **`AuthorizationFilter`** : vérifie si l'utilisateur authentifié (ou anonyme) est autorisé à accéder à la ressource demandée selon les règles `authorizeHttpRequests`.

### Interaction (vue simplifiée)
`Client -> Conteneur Servlet -> DelegatingFilterProxy -> FilterChainProxy -> SecurityFilterChain (filtres) -> DispatcherServlet -> Controller`

## 2. Architecture de l'authentification

### Composants
- **`Authentication`** : représente l'identité en cours. Contient le principal, les credentials (souvent nettoyés après auth) et les authorities. Implémentations courantes : `UsernamePasswordAuthenticationToken`.
- **`AuthenticationManager`** : API qui authentifie une requête `Authentication`.
- **`ProviderManager`** : implémentation principale d'`AuthenticationManager`. Il délègue à une liste d'`AuthenticationProvider`.
- **`AuthenticationProvider`** : stratégie d'authentification (mot de passe, LDAP, etc.).
- **`DaoAuthenticationProvider`** : provider standard qui charge un utilisateur via `UserDetailsService` puis vérifie le mot de passe via `PasswordEncoder`.
- **`UserDetailsService`** : charge les données utilisateur par username (`loadUserByUsername`).
- **`UserDetails`** : contrat Spring Security représentant l'utilisateur (username, password hash, authorities, statut).
- **`PasswordEncoder`** : encode et vérifie les mots de passe (`encode`, `matches`). Dans EventPro : `BCryptPasswordEncoder`.
- **`SecurityContextHolder`** : stocke le `SecurityContext` (qui contient l'`Authentication`) pour le thread courant. En mode stateless, le contexte est reconstruit à chaque requête.

### Flux d'authentification (Basic Auth)
1. `BasicAuthenticationFilter` extrait les identifiants.
2. Il crée un `UsernamePasswordAuthenticationToken` non authentifié.
3. `ProviderManager` appelle `DaoAuthenticationProvider`.
4. `DaoAuthenticationProvider` charge l'utilisateur via `UserDetailsService`.
5. Il vérifie le mot de passe avec `PasswordEncoder`.
6. En succès, il retourne un `Authentication` authentifié avec authorities.
7. Le filtre place l'`Authentication` dans le `SecurityContextHolder`.
8. `AuthorizationFilter` vérifie les règles d'accès.

## 3. Rôles et authorities

### Définitions
- **Role** : nom métier du profil (`ADMIN`, `ORGANISATEUR`, `AGENT_CONTROLE`, `CLIENT`).
- **GrantedAuthority** : permission atomique vue par Spring Security.

### Préfixe `ROLE_`
Spring Security utilise par convention le préfixe `ROLE_` pour les rôles.
- `User.withUsername(...).roles("ADMIN")` crée l'authority `ROLE_ADMIN`.
- `hasRole("ADMIN")` cherche `ROLE_ADMIN`.
- `hasAuthority("ROLE_ADMIN")` cherche exactement la chaîne `ROLE_ADMIN`.

### `hasRole()` vs `hasAuthority()`
| Méthode | Attend le préfixe | Usage recommandé |
|---|---|---|
| `hasRole("ADMIN")` | Ajoute `ROLE_` automatiquement | Vérifier un rôle métier |
| `hasAuthority("ROLE_ADMIN")` | Non (comparaison exacte) | Vérifier une authority/permission exacte |

### Rôles EventPro
| Rôle | Authority Spring | Responsabilités |
|---|---|---|
| ADMIN | `ROLE_ADMIN` | Administration, dashboard, supervision |
| ORGANISATEUR | `ROLE_ORGANISATEUR` | Gestion des événements |
| AGENT_CONTROLE | `ROLE_AGENT_CONTROLE` | Validation/scan des billets |
| CLIENT | `ROLE_CLIENT` | Réservations, paiements, consultation de son identité |

## 4. Évolution de la configuration

### Ancienne approche (héritée)
Avant Spring Security 5.7, on étendait souvent `WebSecurityConfigurerAdapter` :

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig extends WebSecurityConfigurerAdapter {
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.csrf().disable()
            .authorizeRequests()
            .antMatchers("/api/events/**").permitAll()
            .anyRequest().authenticated()
            .and().httpBasic();
    }
}
```

### Pourquoi dépréciée/supprimée
- Conception par héritage rigide.
- Configuration difficile à composer.
- API remplacée par une configuration par beans plus explicite et modulaire.

### Approche moderne (Spring Security 6)
```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/api/events/**").permitAll()
            .anyRequest().authenticated()
        )
        .httpBasic(Customizer.withDefaults());
    return http.build();
}
```

### Comparaison
| Aspect | `WebSecurityConfigurerAdapter` | `SecurityFilterChain` |
|---|---|---|
| Style | Héritage (`extends`) | Composition (bean) |
| DSL | `and()` chaîné | Lambda DSL |
| Matchers | `antMatchers` | `requestMatchers` |
| État | Déprécié puis supprimé | Approche recommandée |
| Testabilité/composition | Moins flexible | Plus modulaire |

## 5. Schéma du flux d'une requête sécurisée

```mermaid
flowchart TD
    A[Client HTTP\nPostman / cURL / Angular] --> B[Serveur Servlet / Tomcat]
    B --> C[DelegatingFilterProxy]
    C --> D[FilterChainProxy]
    D --> E[SecurityFilterChain]

    E --> F[BasicAuthenticationFilter]
    F --> G{Header Authorization Basic ?}
    G -- Non --> H[Authentication non fournie]
    G -- Oui --> I[Decode Base64 username:password]
    I --> J[UsernamePasswordAuthenticationToken]
    J --> K[AuthenticationManager\nProviderManager]
    K --> L[DaoAuthenticationProvider]
    L --> M[UserDetailsService]
    M --> N[UserDetails]
    L --> O[PasswordEncoder.matches]
    O -- OK --> P[Authentication authentifiee + authorities]
    O -- KO --> Q[AuthenticationException]
    P --> R[SecurityContextHolder]
    H --> R
    R --> S[AuthorizationFilter]
    Q --> T[ExceptionTranslationFilter]
    S -- Autorise --> U[DispatcherServlet / Controller EventPro]
    S -- Non authentifie --> T
    S -- Acces refuse --> T
    T --> V[RestAuthenticationEntryPoint 401]
    T --> W[RestAccessDeniedHandler 403]
    U --> X[Reponse 200/201/...]
```

## Sources
- Spring Security Architecture : https://docs.spring.io/spring-security/reference/servlet/architecture.html
- Spring Security Authorization : https://docs.spring.io/spring-security/reference/servlet/authorization/index.html
- Spring Security Authentication : https://docs.spring.io/spring-security/reference/servlet/authentication/index.html
- Migration WebSecurityConfigurerAdapter : https://spring.io/blog/2022/02/21/spring-security-without-the-websecurityconfigureradapter
