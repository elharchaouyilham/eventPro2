# 03 — Configuration moderne de Spring Security

## 1. `SecurityFilterChain`, `HttpSecurity` et DSL Lambda

### Rôle
- **`SecurityFilterChain`** : bean qui déclare la chaîne de sécurité appliquée aux requêtes HTTP.
- **`HttpSecurity`** : objet de construction (builder) permettant de configurer CSRF, CORS, sessions, autorisations, authentification, gestion d'erreurs.
- **DSL Lambda** : style moderne Spring Security 6 (`http.csrf(csrf -> ...)`) qui remplace le chaînage avec `and()`.

### Exemple EventPro (extrait réel)
```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        // CSRF desactive car API REST stateless sans cookie
        .csrf(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/api/events/**").permitAll()
            .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated()
        )
        .httpBasic(basic -> basic.realmName("EventPro"));
    return http.build();
}
```

## 2. Méthodes clés

### `authorizeHttpRequests()`
Déclare les règles d'autorisation basées sur les requêtes HTTP. C'est le point central du contrôle d'accès.

### `requestMatchers()`
Cible des requêtes par chemin, méthode HTTP, ou pattern.
- Exemple : `.requestMatchers(HttpMethod.POST, "/api/events").hasAnyRole("ORGANISATEUR", "ADMIN")`
- Les règles sont évaluées dans l'ordre : **du plus spécifique au plus général**.

### `csrf()`
Configure la protection CSRF. Pour EventPro (API REST stateless, Basic Auth, pas de cookie de session), la désactivation est justifiée.
- À activer si l'application utilise des cookies/sessions (Form Login, navigateur).

### `cors()`
Active le support CORS côté Spring Security. Il faut fournir une `CorsConfigurationSource`.

### `sessionManagement()`
Contrôle la création/utilisation des sessions.
- `STATELESS` : aucune session HTTP créée/utilisée pour la sécurité (adapté Basic API).
- `STATEFUL`/`IF_REQUIRED` : utile pour Form Login.

### `httpBasic()`
Active HTTP Basic Authentication. On peut définir le realm : `basic.realmName("EventPro")`.

### `exceptionHandling()`
Permet de personnaliser les réponses de sécurité :
- `authenticationEntryPoint` -> 401
- `accessDeniedHandler` -> 403

## 3. Configuration EventPro retenue
- API REST : `STATELESS`.
- Authentification : HTTP Basic, realm `EventPro`.
- Erreurs : JSON 401/403 (`RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`).
- CORS : autorise `http://localhost:4200`.
- Utilisateurs de test : `InMemoryUserDetailsManager` + BCrypt.
- Routes publiques : consultation du catalogue événements (`GET /api/events...`).
- Routes protégées : règles par rôle (organisateur, client, agent, admin).

## 4. Bonnes pratiques
- Toujours définir `anyRequest().authenticated()` en dernier.
- Ne pas exposer de détails sensibles dans les messages 401/403.
- Externaliser les secrets (comptes test uniquement en dev).
- Utiliser HTTPS en environnement réel.
- Préférer des tests d'autorisation automatisés (MockMvc).

## Sources
- Spring Security Java Configuration : https://docs.spring.io/spring-security/reference/servlet/configuration/java.html
- Authorize Http Requests : https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html
- CORS : https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html
- Session Management : https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html
