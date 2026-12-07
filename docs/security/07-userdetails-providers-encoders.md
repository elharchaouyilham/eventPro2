# 07 — UserDetails, Providers et PasswordEncoders

## 1. `UserDetails`

`UserDetails` est l'interface Spring Security qui représente un utilisateur côté sécurité.

Méthodes clés :
- `getUsername()`
- `getPassword()` (hash)
- `getAuthorities()`
- `isAccountNonExpired()`, `isAccountNonLocked()`, `isCredentialsNonExpired()`, `isEnabled()`

Dans EventPro (POC), les utilisateurs sont construits avec `User.builder()`.

## 2. `UserDetailsService`

Contrat :
```java
UserDetails loadUserByUsername(String username) throws UsernameNotFoundException;
```

Rôle : charger l'utilisateur depuis une source (mémoire, base de données, LDAP).

EventPro (J4) utilise `InMemoryUserDetailsManager` :
- simple pour un POC ;
- comptes de test en mémoire ;
- à remplacer ensuite par un service basé sur JPA.

## 3. `AuthenticationProvider` / `DaoAuthenticationProvider`

- `AuthenticationProvider` : stratégie d'authentification.
- `DaoAuthenticationProvider` : implémentation standard username/password.
  - récupère `UserDetails` via `UserDetailsService` ;
  - vérifie le mot de passe via `PasswordEncoder` ;
  - retourne une `Authentication` authentifiée.

## 4. `PasswordEncoder`

Interface :
- `String encode(CharSequence rawPassword)`
- `boolean matches(CharSequence rawPassword, String encodedPassword)`

Important : ne jamais stocker de mot de passe en clair.

## 5. `BCryptPasswordEncoder`

- Basé sur bcrypt (algorithme de hachage adaptatif avec sel).
- Le sel est généré automatiquement.
- Le facteur de coût (work factor) rend le calcul volontairement plus lent pour freiner le brute force.

Exemple EventPro :
```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

## 6. Comparaison BCrypt / MD5 / SHA-256 / Argon2

| Algorithme | Type | Sel | Adaptatif (coût) | Recommandé pour mots de passe |
|---|---|---:|---:|---|
| MD5 | Hash rapide | Non (par défaut) | Non | Non |
| SHA-256 | Hash rapide | Non (par défaut) | Non | Non (seul) |
| BCrypt | Hash de mot de passe | Oui | Oui | Oui |
| Argon2 | KDF de mot de passe (memory-hard) | Oui | Oui | Oui (très recommandé) |

Notes :
- MD5/SHA-256 sont trop rapides pour résister efficacement au brute force GPU/ASIC.
- BCrypt est un bon choix par défaut.
- Argon2 est moderne et robuste (mémoire coûteuse), souvent recommandé quand disponible.

## 7. `DelegatingPasswordEncoder`

Permet de supporter plusieurs formats d'encodage et de migrer progressivement.

Exemple de hash préfixé :
- `{bcrypt}$2a$10$...`
- `{noop}password` (tests uniquement, à éviter)

Avantage : compatibilité/migration sans casser les anciens mots de passe.

## 8. Bonnes pratiques
- Utiliser BCrypt ou Argon2.
- Ne jamais journaliser les mots de passe.
- Ne pas renvoyer les mots de passe dans les API.
- Externaliser les secrets (variables d'environnement / vault).
- En prod, stocker les utilisateurs en base (pas InMemory).
- Appliquer politique de mot de passe + rate limiting + MFA si possible.

## 9. Lien avec EventPro
- Comptes de test définis en mémoire (dev uniquement).
- Mots de passe encodés BCrypt.
- Les comptes de test sont externalisés dans `application-dev.properties` (profil dev) avec valeurs par défaut de développement.

## Sources
- Spring Security Password Storage : https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
- Spring Security UserDetailsService : https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/user-details-service.html
- OWASP Password Storage Cheat Sheet : https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
