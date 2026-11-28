# SPEC-01 detailed design — identity and gateway

Design for [SPEC-01](../../specs/01-identity-and-gateway.md). The work is broken into [features and user stories](README.md). It applies [ADR 0002](../../adr/0002-identity-service.md), [ADR 0003](../../adr/0003-path-versioning.md), [ADR 0005](../../adr/0005-common-modules.md), and the identity and gateway sections of the [architecture](../../architecture/overview.md). The envelope, the correlation header, and the local Compose stack are the ones [SPEC-00](../00-platform-skeleton/design.md) already built.

Versions below are the ones current on 2026-11-28. The parent POM owns them. A patch bump later is a parent-POM change.

| Piece | Version |
|-------|---------|
| Java | 25 |
| Spring Boot | 4.2.0, already the parent |
| Spring Cloud | 2026.0.0 (Paddington). Gateway module 5.1.0. This is the train for Boot 4.2. Oakwood (2025.1) stops at Boot 4.1 |
| Authorization server starter | `spring-boot-starter-security-oauth2-authorization-server`, version omitted |
| Resource server starter | `spring-boot-starter-security-oauth2-resource-server`, version omitted |
| Flyway | 12.11.0, managed by the Boot BOM. Community artifacts only |
| Testcontainers | 2.0.5, managed by the Boot BOM |
| Redis Testcontainers module | `com.redis:testcontainers-redis` 2.2.4, managed by the Boot BOM |
| ArchUnit | 1.5.1, not in the Boot BOM. Pinned with `archunit.version` on the parent |

## 1. What this slice produces

Three new modules, and a database on the PostgreSQL instance that is already in Compose:

- `identity-service`, a servlet application. It is the authorization server, the user store, and the resource server for `GET /api/v1/users/me`.
- `api-gateway`, a reactive Spring Cloud Gateway application. It checks the bearer token, the route scope, and the rate limit, then forwards.
- `common-security`, a servlet auto-configuration. A later service depends on it and does not copy a `SecurityFilterChain`.

No Keycloak container. Compose does not gain an application container. Both applications run on the host and talk to `localhost`. Kafka stays unauthenticated. Lockout, key rotation, admin CRUD, logout, and an access-token denylist stay in SPEC-10.

`payment-service` and `account-service` are not created. The gateway still has routes for their path prefixes so a token with the wrong scope is rejected before a proxy call. Nothing is listening on those ports in this slice.

## 2. Modules

Root `pom.xml` gains two things.

`spring-cloud-dependencies` 2026.0.0 is imported in `dependencyManagement`. A property `archunit.version` is `1.5.1`. `java.version` stays 25.

```xml
<modules>
  <module>common</module>
  <module>services</module>
</modules>
```

`common/pom.xml` adds `common-security` after `common-web`.

`services/pom.xml` is an aggregator. Parent `dev.paymentflow:payment-flow:0.1.0-SNAPSHOT`. Packaging `pom`. Artifact id `services`. Modules `identity-service`, then `api-gateway`.

`identity-service` and `api-gateway` are bootable. Each binds `spring-boot-maven-plugin` with the version omitted. `common-security` does not. No module redeclares a version the Boot BOM or the Cloud BOM manages.

Group id `dev.paymentflow`. Version `0.1.0-SNAPSHOT`.

```
services/
├── pom.xml
├── identity-service/
│   └── src/main/java/dev/paymentflow/identity/
│       ├── IdentityApplication.java
│       ├── domain/
│       ├── application/
│       ├── adapter/in/web/
│       ├── adapter/out/persistence/
│       └── config/
└── api-gateway/
    └── src/main/java/dev/paymentflow/gateway/
        ├── GatewayApplication.java
        ├── error/
        └── config/
common/common-security/
└── src/main/java/dev/paymentflow/common/security/
```

`IdentityApplication` and `GatewayApplication` are `@SpringBootApplication` on their own packages. They do not scan `dev.paymentflow`. Auto-configuration arrives through `AutoConfiguration.imports`.

### 2.1 identity-service dependencies

Versions omitted except `common-*`, which use `${project.version}`.

- `common-web`
- `common-security`
- `spring-boot-starter-security-oauth2-authorization-server`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-flyway`
- `org.flywaydb:flyway-database-postgresql`
- `org.postgresql:postgresql`, runtime
- Test: `spring-boot-starter-data-jpa-test`, `spring-boot-starter-security-test`, `spring-boot-starter-webmvc-test`, `spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter`, `org.testcontainers:testcontainers-postgresql`, `com.tngtech.archunit:archunit-junit5`

`common-web` already brings the servlet stack and the envelope. The authorization-server starter brings Spring Security. There is no Thymeleaf and no Bouncy Castle.

### 2.2 common-security dependencies

- `common-core`, `${project.version}`
- `spring-boot-starter-security-oauth2-resource-server`

That starter does not bring a web stack. The servlet auto-configuration is conditional on a servlet application. The test jar adds `spring-boot-starter-webmvc-test` and `spring-boot-starter-security-test`, test scope only, so the gateway does not inherit servlet MVC.

### 2.3 api-gateway dependencies

- `common-core`
- `common-security`, for `ScopeRoleJwtConverter` and `SecurityProperties` only. The servlet auto-configuration does not start, because the application is reactive
- `spring-cloud-starter-gateway-server-webflux`
- `spring-boot-starter-data-redis-reactive`
- `spring-boot-starter-security-oauth2-resource-server`
- Test: `spring-boot-starter-webflux-test`, `spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter`, `com.redis:testcontainers-redis`

The gateway does not depend on `common-web`. ADR 0005.

## 3. Processes, URLs, and secrets

| Process | Where it listens | Issuer and keys |
|---------|------------------|-----------------|
| `api-gateway` | `localhost:8080` | The token `iss` is `http://localhost:8080` |
| `identity-service` | `localhost:8081` | Signs tokens. Publishes keys at `http://localhost:8081/oauth2/jwks` |
| `payment-service` | not in this slice. The route target is `localhost:8082` | |
| `account-service` | not in this slice. The route target is `localhost:8083` | |

Clients and resource servers see the public issuer `http://localhost:8080`. Services fetch keys from the internal URL, not from the issuer host. On the laptop the internal URL is `http://localhost:8081/oauth2/jwks`. A later container uses `http://identity-service:8081/oauth2/jwks` and the same issuer. The two settings are separate properties. Setting only the issuer would make the resource server discover keys from `http://localhost:8080`, which is the gateway. This slice does not do that.

Datasource URL `jdbc:postgresql://localhost:5432/identity`, user `payment_flow`, password `${POSTGRES_PASSWORD:postgres}`. That default matches the Compose file from SPEC-00. Redis is `localhost:6379` with no password.

Secrets come from the environment. None of these values are committed, including a sample value in a yaml comment or a test literal:

| Variable | Who reads it |
|----------|----------------|
| `IDENTITY_SEED_PASSWORD` | Password for the seeded `customer` and `admin` users |
| `IDENTITY_BACKOFFICE_SECRET` | Secret of `backoffice-web` |
| `IDENTITY_PAYMENT_SERVICE_SECRET` | Secret of `payment-service` |
| `IDENTITY_SIGNING_KEY_PATH` | Filesystem path of a PKCS#8 PEM (`BEGIN PRIVATE KEY`) RSA key, 2048 bits or larger |
| `POSTGRES_PASSWORD` | Already used by Compose. Default `postgres` when unset |

Startup throws `IllegalStateException` naming any missing variable, before the application serves traffic. The exception text does not include the value. `.gitignore` gains one line, `infra/identity/`. A developer generates the key with:

```
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out infra/identity/signing-key.pem
```

and exports `IDENTITY_SIGNING_KEY_PATH` to that file. Tests write a generated PKCS#8 PEM to a temp file. `KeyPair.getPrivate().getEncoded()` is PKCS#8. The PEM armor is `BEGIN PRIVATE KEY` / `END PRIVATE KEY`. The parser strips the armor, base64-decodes, and uses `KeyFactory.getInstance("RSA")`. A key that is not RSA, or is shorter than 2048 bits, fails startup.

The signing JWK uses `kid` `identity-1` and algorithm RS256. The private exponent is not written to `/oauth2/jwks`. Rotation is SPEC-10, so this slice has one key and one `kid`.

## 4. Database

One new database, `identity`, on the existing `postgres` service. ADR 0014. No second PostgreSQL container.

`infra/postgres/init/10-identity-database.sql`:

```sql
CREATE DATABASE identity OWNER payment_flow;
```

`infra/docker-compose.yml` mounts that file at `/docker-entrypoint-initdb.d/10-identity-database.sql`. The official image runs scripts in that directory only when the data directory is empty. A volume created by SPEC-00 needs the statement once:

```
docker compose exec postgres psql -U payment_flow -d payment_flow -c 'CREATE DATABASE identity OWNER payment_flow'
```

Flyway owns the tables inside `identity`. `spring.jpa.hibernate.ddl-auto` is `none`. `spring.jpa.open-in-view` is `false`. Three migrations, in order.

`V1__authorization_server.sql` is the framework schema with every `blob` column written as `text`, which is what PostgreSQL requires. `client_secret` is `varchar(500)` so a `{bcrypt}` hash fits. `client_settings` and `token_settings` are `varchar(4000)`. The other column names and types stay the ones `JdbcRegisteredClientRepository` and `JdbcOAuth2AuthorizationService` expect. Tables: `oauth2_registered_client` (unique `client_id`), `oauth2_authorization`, `oauth2_authorization_consent`.

`V2__users.sql`:

```sql
CREATE TABLE app_user (
    id uuid PRIMARY KEY,
    username varchar(100) NOT NULL UNIQUE,
    password_hash varchar(500) NOT NULL,
    customer_id uuid,
    enabled boolean NOT NULL
);

CREATE TABLE role (
    id smallint PRIMARY KEY,
    name varchar(50) NOT NULL UNIQUE
);

CREATE TABLE permission (
    id smallint PRIMARY KEY,
    name varchar(100) NOT NULL UNIQUE
);

CREATE TABLE user_role (
    user_id uuid NOT NULL REFERENCES app_user (id),
    role_id smallint NOT NULL REFERENCES role (id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permission (
    role_id smallint NOT NULL REFERENCES role (id),
    permission_id smallint NOT NULL REFERENCES permission (id),
    PRIMARY KEY (role_id, permission_id)
);
```

There is no `login_audit` table. That arrives with SPEC-10.

`V3__roles.sql` inserts the reference rows only. No user, no password, no client secret.

| Role id | Name | Permissions |
|---------|------|-------------|
| 1 | `CUSTOMER` | `payments:write`, `payments:read`, `accounts:read` |
| 2 | `OPERATOR` | `payments:read`, `accounts:read`, `payments:review` |
| 3 | `ADMIN` | those five user scopes, including `identity:admin` |

Permission ids are 1 `payments:write`, 2 `payments:read`, 3 `accounts:read`, 4 `payments:review`, 5 `identity:admin`. `integration:inquiry` is not a permission row. It is only a client scope, so a user grant cannot include it.

## 5. Seed, passwords, and clients

`IdentitySeed` is an `ApplicationRunner`. It encodes secrets with `PasswordEncoderFactories.createDelegatingPasswordEncoder()`. The encoding id is `bcrypt`, so a new hash starts with `{bcrypt}`. The Boot BOM does not manage Bouncy Castle, which Argon2 needs, so this slice does not encode with Argon2. The factory still registers the `argon2` id. A stored `{bcrypt}` hash is what `DelegatingPasswordEncoder` matches at login. The plaintext is not written to the database, the logs, or the repository.

The runner upserts by username and by client id, so a second start updates a changed scope instead of failing on the unique key. It re-encodes a password when `matches` is false, which is how a changed environment variable replaces the hash.

| Username | User id, the `sub` claim | `customer_id` | Role |
|----------|--------------------------|---------------|------|
| `customer` | `6f1c3a10-7b14-4e2a-9c11-0a1b2c3d4e01` | `6f1c3a10-7b14-4e2a-9c11-0a1b2c3d4e02` | `CUSTOMER` |
| `admin` | `6f1c3a10-7b14-4e2a-9c11-0a1b2c3d4e03` | `6f1c3a10-7b14-4e2a-9c11-0a1b2c3d4e04` | `ADMIN` |

Both use `IDENTITY_SEED_PASSWORD`. `enabled` is true. The ids are fixed so SPEC-02 can seed an account for the same `customer_id`. No operator user is seeded. The role row is enough for a later assignment.

Clients are saved through `JdbcRegisteredClientRepository`, not through an insert in Flyway. Every user client has `requireProofKey(true)` and `requireAuthorizationConsent(false)`. Access tokens are self-contained JWTs, live 10 minutes, and are signed RS256. Refresh tokens, where the grant exists, live 24 hours and `reuseRefreshTokens` is false.

| client id | Registered id | Authentication | Grants | Scopes | Redirect URI |
|-----------|---------------|----------------|--------|--------|--------------|
| `mobile-app` | `c10a0001-0000-4000-8000-000000000001` | `none` | authorization code | `payments:write`, `payments:read`, `accounts:read` | `http://127.0.0.1:8080/callback/mobile` |
| `backoffice-web` | `c10a0001-0000-4000-8000-000000000002` | `client_secret_basic` | authorization code, refresh token | `payments:read`, `payments:review`, `accounts:read`, `identity:admin` | `http://127.0.0.1:8080/callback/backoffice` |
| `postman` | `c10a0001-0000-4000-8000-000000000003` | `none` | authorization code | `payments:write`, `payments:read`, `accounts:read` | `https://oauth.pstmn.io/v1/callback` |
| `payment-service` | `c10a0001-0000-4000-8000-000000000004` | `client_secret_basic` | client credentials | `integration:inquiry` | none |

`postman` is a public client, which is the client Postman's authorization-code helper uses. `backoffice-web` is the confidential client that receives a refresh token. `mobile-app` and `postman` do not have the refresh grant, and their allowed scopes do not include `identity:admin` or `integration:inquiry`.

The manual Postman check, which is the first required acceptance item, uses authorization code with PKCE against `http://localhost:8080`. Authorization URL `/oauth2/authorize`, token URL `/oauth2/token`, client id `postman`, no secret, PKCE on, callback `https://oauth.pstmn.io/v1/callback`, scopes `payments:read payments:write accounts:read`. The login form is the framework's default form. The username is `customer`. The password is the value of `IDENTITY_SEED_PASSWORD` in the developer's environment.

## 6. identity-service

Package root `dev.paymentflow.identity`. Hexagonal, with one ArchUnit test: a class in `domain` does not depend on `org.springframework` or `jakarta.persistence`.

```
domain/ScopeGrant.java
domain/RoleName.java
application/UserDirectory.java
adapter/in/web/UserController.java
adapter/out/persistence/   JPA entities and UserDetailsService
config/AuthorizationServerConfig.java
config/AccessTokenClaimsCustomizer.java
config/SigningKeyConfig.java
config/IdentitySeed.java
config/IdentityErrorCode.java
```

`RoleName` is the enum `CUSTOMER`, `OPERATOR`, `ADMIN`. `IdentityErrorCode` implements `ErrorCode`. `code()` returns `name()`.

| Constant | HTTP | Default message |
|----------|------|-----------------|
| `USER_TOKEN_REQUIRED` | 403 | A user token is required |

### 6.1 Scope intersection

`ScopeGrant` is plain Java. No Spring. Given the scopes the authorization server already authorized for the client, and the permission names of the user's roles:

```java
public static Set<String> forUser(Set<String> authorized, Set<String> rolePermissions) {
    Set<String> granted = new LinkedHashSet<>();
    for (String scope : authorized) {
        if (rolePermissions.contains(scope) && !scope.startsWith("integration:")) {
            granted.add(scope);
        }
    }
    return Set.copyOf(granted);
}
```

The client allow-list is already applied by the framework before `authorized` is built. A public client that requests `identity:admin` fails in the framework with `invalid_scope`, because that scope is not on the client. The method is the second line: an admin who signs in through `mobile-app` or `postman` keeps only the intersection, and a service scope is dropped even if a client was registered with it by mistake. An empty result is a failure, not a token with an empty scope.

`AccessTokenClaimsCustomizer` implements `OAuth2TokenCustomizer<JwtEncodingContext>` and runs only for an access token.

| Grant | `sub` | `customer_id` | `roles` | `scope` |
|-------|-------|---------------|---------|---------|
| authorization code, refresh token | the user id, not the username | the user's `customer_id` | JSON array of role names | JSON array from `ScopeGrant.forUser` |
| client credentials | the client id, which is the framework principal | claim absent | claim absent | the client's scopes |

The authorization row stores the username as `principal_name`, because that is what form login authenticates. The customizer loads the user by that name on the authorization-code grant and again on the refresh grant. An empty `ScopeGrant` result throws `OAuth2AuthenticationException` with error `invalid_scope`. Client credentials does not call `ScopeGrant` and does not copy user claims onto the token.

Access-token lifetime is 600 seconds. A test asserts `exp - iat` is 600. The header `kid` is `identity-1` and `alg` is `RS256`.

### 6.2 Authorization server

`AuthorizationServerConfig` defines three filter chains. The configurer is `OAuth2AuthorizationServerConfigurer.authorizationServer()`, applied with `http.with`. Protocol endpoints stay on their standard paths. They are not under `/api/v1`. ADR 0003.

Beans that replace the in-memory defaults:

- `JdbcRegisteredClientRepository`
- `JdbcOAuth2AuthorizationService`
- `JdbcOAuth2AuthorizationConsentService`
- `JWKSource<SecurityContext>` from the PEM, `kid` `identity-1`
- `JwtDecoder` from `OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource)`, which is the local key, not a remote fetch
- `UserDetailsService` reading `app_user`

Issuer property:

```yaml
server:
  port: 8081
spring:
  security:
    oauth2:
      authorizationserver:
        issuer: http://localhost:8080
```

| Order | Matcher | What it does |
|-------|---------|--------------|
| 1 | the configurer's endpoints matcher | Authorization server. `.oidc(Customizer.withDefaults())` turns on discovery at `/.well-known/openid-configuration`, logout, and userinfo. Dynamic client registration stays off, which is the framework default |
| 2 | `/api/**` | Resource server, stateless, CSRF off. JWT decoder is the local one. Authorities come from the `ScopeRoleJwtConverter` bean in `common-security`. Any authenticated JWT may enter. The controller decides whether it is a user token |
| 3 | the rest | Form login, session, CSRF on. `/login` and `/error` are anonymous. Anything else in this chain requires authentication |

The login page is the generated Spring Security form. Field names are `username` and `password`.

`GET /api/v1/users/me` returns `ApiResponse.ok` of `UserProfile(userId, customerId, roles)`, read through `CurrentUser`. When `customerId` is null the controller throws `BusinessException(IdentityErrorCode.USER_TOKEN_REQUIRED)`. `common-web` renders that as the envelope. A successful body uses the envelope. A failure at `/oauth2/token` is written by the framework as an OAuth2 error body, `{"error":"..."}`, and `ApiExceptionHandler` does not see it because the framework writes the response inside the authorization-server chain.

`POST /connect/register` is not mapped. A test expects 404.

### 6.3 Signing key

`SigningKeyConfig` reads `IDENTITY_SIGNING_KEY_PATH`, builds an `RSAKey` with the private key, the derived public key, `KeyUse.SIGNATURE`, algorithm `RS256`, and key id `identity-1`, and returns `ImmutableJWKSet`. The JWKS endpoint serializes the public part. A response key has `kty` `RSA`, `kid` `identity-1`, `alg` `RS256`, and has no `d`, `p`, or `q` member.

## 7. common-security

Artifact `common-security`. A service adds the dependency and does not `@Import` it.

```
dev.paymentflow.common.security.CommonSecurityAutoConfiguration
dev.paymentflow.common.security.SecurityProperties
dev.paymentflow.common.security.ScopeRoleJwtConverter
dev.paymentflow.common.security.CurrentUser
```

`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` contains one line, the auto-configuration class.

```java
@ConfigurationProperties(prefix = "paymentflow.security")
public class SecurityProperties {
    private boolean enabled = true;
    private String issuerUri;
    private String jwkSetUri;
}
```

`enabled=false` skips the auto-configuration. `issuerUri` and `jwkSetUri` are required when the auto-configuration runs. A blank value fails startup. The class is a JavaBean. No `@ConstructorBinding`.

```java
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "paymentflow.security", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(SecurityProperties.class)
@EnableMethodSecurity
public class CommonSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ScopeRoleJwtConverter scopeRoleJwtConverter() {
        return new ScopeRoleJwtConverter();
    }

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder jwtDecoder(SecurityProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.getJwkSetUri()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.getIssuerUri()));
        return decoder;
    }

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain resourceServerChain(HttpSecurity http, ScopeRoleJwtConverter converter) throws Exception {
        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(converter);
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(authenticationConverter)));
        return http.build();
    }
}
```

`@ConditionalOnMissingBean(SecurityFilterChain.class)` means identity-service, which declares its own chains, does not get this chain. It still gets `ScopeRoleJwtConverter`, because that type is absent. Identity declares its own `JwtDecoder`, so the remote decoder bean is skipped there too. A normal resource server declares neither bean. The test application in this module is that normal server: no `SecurityFilterChain`, no copied converter, no `@EnableMethodSecurity` of its own. The imports file is what loads them.

`ScopeRoleJwtConverter` implements `Converter<Jwt, Collection<GrantedAuthority>>`. It reads `scope` as a string or as a collection, and grants `SCOPE_` plus each value. It reads `roles` the same way, and grants `ROLE_` plus each value. Spring's default prefix for a scope stays, so a later `@PreAuthorize("hasAuthority('SCOPE_payments:read')")` matches. A missing claim grants nothing for that claim. The converter has no servlet type in its signature. The gateway constructs it with `new ScopeRoleJwtConverter()`.

`CurrentUser` is a final utility with a private constructor. It reads `SecurityContextHolder`. The principal must be a `Jwt`. Otherwise it throws `IllegalStateException`.

| Method | Source |
|--------|--------|
| `userId()` | `sub` |
| `customerId()` | claim `customer_id`, or null when the claim is absent |
| `roles()` | claim `roles` as a list of strings, or an empty list |

There is no client-credentials `RestClient` interceptor in this slice. Nothing in SPEC-01 calls another service's API. The interceptor arrives with the first service that does.

Audience is not checked. The architecture names it as a later part of the same module. This slice validates issuer, expiry, and signature.

## 8. Gateway

Package root `dev.paymentflow.gateway`. Routes are yaml. URIs are properties so a test can point identity at a stub.

```yaml
server:
  port: 8080
paymentflow:
  security:
    issuer-uri: http://localhost:8080
    jwk-set-uri: http://localhost:8081/oauth2/jwks
  gateway:
    identity-uri: http://localhost:8081
    payment-uri: http://localhost:8082
    account-uri: http://localhost:8083
spring:
  data:
    redis:
      host: localhost
      port: 6379
```

`GatewayJwtConfig` is `@EnableConfigurationProperties(SecurityProperties.class)`. The servlet auto-configuration does not run in this reactive application, so this is what binds `paymentflow.security`. The class builds `NimbusReactiveJwtDecoder.withJwkSetUri` and sets `JwtValidators.createDefaultWithIssuer`. It adapts `ScopeRoleJwtConverter` with `ReactiveJwtAuthenticationConverterAdapter`. It does not call the issuer host for keys.

`SecurityWebFilterChain`, CSRF off:

| Path | Rule |
|------|------|
| `/oauth2/**`, `/.well-known/**`, `/login`, `/login/**`, `/error` | anonymous |
| `GET /api/v1/users/**` | any of `SCOPE_payments:read`, `SCOPE_payments:write`, `SCOPE_accounts:read`, `SCOPE_payments:review`, `SCOPE_identity:admin` |
| `POST /api/v1/payments/**` | `SCOPE_payments:write` |
| `GET /api/v1/payments/**` | `SCOPE_payments:read` |
| `GET /api/v1/accounts/**` | `SCOPE_accounts:read` |
| anything else | authenticated |

`/userinfo` is not in the anonymous list. A call without a token is 401. Userinfo is a protocol endpoint that requires a bearer token. The gateway forwards it only as part of the identity URI when a route matches. This slice does not add a dedicated userinfo test beyond the anonymous-list check: `GET /userinfo` without a token is 401.

The authentication entry point writes 401. The access-denied handler writes 403. Both use the envelope.

| Code | HTTP | Message |
|------|------|---------|
| `UNAUTHORIZED` | 401 | Authentication is required |
| `FORBIDDEN` | 403 | Access is denied |
| `RATE_LIMITED` | 429 | Too many requests |

`GatewayErrorCode` in `dev.paymentflow.gateway.error` implements `ErrorCode`. `errors` is an empty list. The body is `ApiResponse.fail`, built inside `ScopedValue.where(Correlation.ID, id)` so `correlationId` is set. The id is the exchange attribute the correlation filter stored. The handler sets `X-Correlation-Id` on the response.

A response proxied from identity is not rewritten. An OAuth2 body stays an OAuth2 body. The gateway's handlers run only for errors the gateway itself produces.

Routes, first match wins. Prefix `spring.cloud.gateway.server.webflux.routes`.

| Id | Predicate | URI | Rate limit |
|----|-----------|-----|------------|
| `identity-auth` | Path=`/oauth2/authorize`, `/oauth2/token`, `/login`, `/login/**` | identity | replenish 5, burst 10, key = client IP |
| `identity-protocol` | Path=`/oauth2/**`, `/.well-known/**` | identity | replenish 50, burst 100, key = client IP |
| `identity-api` | Path=`/api/v1/users/**`, `/userinfo` | identity | replenish 50, burst 100, key = JWT `sub` |
| `payments` | Path=`/api/v1/payments/**` | payment | replenish 50, burst 100, key = JWT `sub` |
| `accounts` | Path=`/api/v1/accounts/**` | account | replenish 50, burst 100, key = JWT `sub` |

The limiter is `RequestRateLimiter` with the Redis implementation. `requestedTokens` stays 1. `throwOnLimit` is true, so a rejected call becomes `HttpClientErrorException.TooManyRequests` and the error handler writes `RATE_LIMITED` instead of an empty 429. The key resolver for auth routes is the remote address, `getRemoteAddress().getAddress().getHostAddress()`. This slice does not read `X-Forwarded-For`. The key resolver for API routes is the JWT `sub`. `deny-empty-key` stays at the framework default, true.

5 is less than 50. That is the stricter limit on login and token. A test profile may set the auth route to replenish 1 and burst 1. The production numbers live in the main yaml, and a test reads those route definitions and asserts 5 is less than 50.

### 8.1 Correlation

`GatewayCorrelationFilter` implements `WebFilter` and is `@Order(Ordered.HIGHEST_PRECEDENCE)`. It is not a servlet filter. `common-web` is not on this classpath, so the rules are implemented again here and use `Correlation.HEADER`. Moving the rules into `common-core` is outside the modules SPEC-01 lists.

Resolution matches the SPEC-00 filter:

| Incoming header | Resolved id |
|-----------------|-------------|
| Absent | `UUID.randomUUID().toString()` |
| `String.trim()` is empty | a new UUID |
| trimmed length greater than 128 | a new UUID |
| any `Character.isISOControl` in the trimmed value | a new UUID |
| otherwise | the trimmed value |

The filter stores the resolved id on the exchange attribute `dev.paymentflow.correlation-id`, replaces the request header with that value before the proxy, and sets the response header. A rejected inbound value is not forwarded. The reactive chain does not keep a `ScopedValue` across threads. The error handler binds one only around `ApiResponse.fail`. The gateway does not copy the id into the MDC in this slice.

## 9. Tests

Identity tests use `@SpringBootTest` and `@AutoConfigureMockMvc`. PostgreSQL comes from Testcontainers. `@DynamicPropertySource` points the datasource at the container. The password, the two client secrets, and the signing-key path are set there from values created in a static initializer: three `UUID.randomUUID()` strings and a temp PEM. Those strings are not literals in the source.

The authorization-code test uses MockMvc and the session. `GET /oauth2/authorize` with `response_type=code`, client `postman`, the Postman redirect URI, S256 `code_challenge`, and the three customer scopes. It follows the login redirect, posts `customer` and the generated password with the CSRF token from the form, then reads `code` from the redirect to the callback. `POST /oauth2/token` with `grant_type=authorization_code`, the verifier, and no client secret returns 200. The access token is a JWT. `sub` is the customer user id, `customer_id` is the customer id, `roles` contains `CUSTOMER`, `scope` contains the three customer scopes and does not contain `identity:admin` or `integration:inquiry`, `iss` is `http://localhost:8080`, and `exp - iat` is 600. The response has no refresh token.

A second authorize as `admin` through `postman`, requesting `payments:read` and `identity:admin`, is `invalid_scope`. The same user through `postman` requesting only `payments:read` receives `payments:read` and does not receive `identity:admin`.

Client credentials: `POST /oauth2/token` with `grant_type=client_credentials` and basic auth for `payment-service`. `sub` is `payment-service`. The payload has no `customer_id` and no `roles`. `scope` is `integration:inquiry`. A wrong secret is 401 and the body has `error` `invalid_client`. The body has no `code` and no `correlationId`.

Refresh: the same login flow with `backoffice-web`, including the client secret on the token call. The first response contains a refresh token. A second call with `grant_type=refresh_token` returns a new refresh token. A third call that sends the first refresh token is 400 and `error` is `invalid_grant`.

JWKS: `GET /oauth2/jwks` is 200. `keys[0].kid` is `identity-1`, `kty` is `RSA`, `alg` is `RS256`, and the body contains neither `"d"` nor the PEM.

`GET /api/v1/users/me` with the customer access token is 200, `application/json`, envelope `code` `SUCCESS`, `data.userId` and `data.customerId` the seeded values, `data.roles` containing `CUSTOMER`. The same path with the `payment-service` token is 403, `code` `USER_TOKEN_REQUIRED`, and `errors` is an empty array. `POST /connect/register` is 404.

A JDBC read of `app_user.password_hash` for `customer` starts with `{bcrypt}` and is not equal to the generated password. The same assertion covers `oauth2_registered_client.client_secret` for `backoffice-web`.

`ScopeGrantTest` is a unit test with no Spring and no database. Intersection, the dropped `integration:` scope, and the empty result are covered there. `ArchitectureTest` is the ArchUnit rule from section 6.

`common-security` test application package is `dev.paymentflow.common.security.it`, which is not a parent of the auto-configuration package. No `SecurityFilterChain` and no `scanBasePackages`. One controller:

| Mapping | Behavior |
|---------|----------|
| `GET /it/me` | returns `CurrentUser.customerId()` and the authority list |
| `GET /it/payments` | `@PreAuthorize("hasAuthority('SCOPE_payments:read')")`, returns `ok` |

An in-process HTTP server serves a JWKS built from a generated RSA key. `paymentflow.security.issuer-uri` is `http://gateway.test`, a host the test never opens. `jwk-set-uri` is the local server. A token signed by that key, with `iss` `http://gateway.test`, `scope` `payments:read`, and `roles` `CUSTOMER`, makes `GET /it/payments` return 200. The authority list on `GET /it/me` contains `SCOPE_payments:read` and `ROLE_CUSTOMER`. A second accepted call does not cause a second request to the JWKS server. A token signed by a different RSA key, with the same claims, is 401. A token signed by the published key with scope `integration:inquiry` only is 403 on `GET /it/payments`. `customer_id` is present on the user token and `CurrentUser.customerId()` returns it. A token without that claim makes `CurrentUser.customerId()` return null.

Gateway tests use `@SpringBootTest(webEnvironment = RANDOM_PORT)`, WebTestClient, a Redis container with the image `redis:8`, and a stub HTTP server as `paymentflow.gateway.identity-uri`. The stub records the request and can return 200 `{"ok":true}` or 401 `{"error":"invalid_client"}`.

| Case | Result |
|------|--------|
| `GET /api/v1/users/me` with no token | 401, envelope `code` `UNAUTHORIZED`, body `correlationId` equals the response header |
| no `X-Correlation-Id` | the header matches the UUID pattern from SPEC-00 |
| a 129-character `X-Correlation-Id` | the response header is a new UUID, and the body does not contain the submitted text |
| user token with `payments:read` | 200 and the stub body, stub saw the bearer token and the resolved correlation header |
| token whose only scope is `integration:inquiry` | 403, envelope `code` `FORBIDDEN`, stub saw no request |
| `GET /api/v1/accounts` with only `payments:read` | 403, stub saw no request |
| two immediate `POST /oauth2/token` calls under the test limit of replenish 1 and burst 1 | the second is 429, envelope `code` `RATE_LIMITED`, stub saw one request |
| stub returns an OAuth2 401 body | the client receives `error` `invalid_client` and no envelope `code` |
| route definitions in the main profile | the auth route's replenish rate is 5 and the users route's replenish rate is 50 |

Tokens in the gateway test are signed by the stub's key pair. The gateway's `jwk-set-uri` points at the stub's JWKS. `issuer-uri` stays `http://localhost:8080`, and the minted token uses that issuer.

## 10. CI

`.github/workflows/verify.yml` changes so Testcontainers can see Docker. The job stops using `container: eclipse-temurin:25-jdk`, which hides the runner's socket. It runs on `ubuntu-latest` and installs the JDK with `actions/setup-java@v6`, distribution `temurin`, Java 25. The cache path, `MAVEN_OPTS`, and `./mvnw -B verify` stay as they are. `services/**` is added to both path lists. `common/common-security` is already covered by `common/**`.

```yaml
name: verify

on:
  pull_request:
    paths:
      - "common/**"
      - "services/**"
      - "pom.xml"
      - "mvnw"
      - "mvnw.cmd"
      - ".mvn/**"
      - ".github/workflows/verify.yml"
  push:
    branches:
      - develop
    paths:
      - "common/**"
      - "services/**"
      - "pom.xml"
      - "mvnw"
      - "mvnw.cmd"
      - ".mvn/**"
      - ".github/workflows/verify.yml"

jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: "25"
      - uses: actions/cache@v6
        with:
          path: .m2/repository
          key: maven-repository-${{ hashFiles('**/pom.xml') }}
          restore-keys: maven-repository-
      - name: verify
        run: ./mvnw -B verify
        env:
          MAVEN_OPTS: -Dmaven.repo.local=${{ github.workspace }}/.m2/repository
```

Compose is still not started in CI. PostgreSQL and Redis in the tests come from Testcontainers. Path filters that skip an untouched service stay deferred, as SPEC-00 left them. A change under `services/` runs the whole reactor.

The SPEC-00 design describes the workflow as it is today. This file replaces that shape when the slice is built.

## 11. Acceptance, traced

| Required check | Where it becomes true |
|----------------|----------------------|
| Authorization code with PKCE in Postman, seeded user, `postman` client | Section 5 manual steps. The same grant is the MockMvc test in section 9 |
| Client credentials returns a service token without user claims | Section 6.1 and the client-credentials test |
| A resource server accepts the published key and rejects another key | Section 7 and the `common-security` test. The JWKS document is the identity test |
| Refresh tokens rotate, and the previous value fails | `reuseRefreshTokens(false)` and the refresh test |
| Gateway 401, 403, and a rate limit on the token endpoint | Section 8 and the gateway test |
| `common-security` supplies the chain, the scope mapping, and `CurrentUser` | Section 7. The test application declares none of those types |
| OAuth2 errors stay OAuth2. `GET /api/v1/users/me` uses the envelope | Section 6.2 and the identity tests |
| Seed data: a user, a `customer_id`, and `mobile-app`, `backoffice-web`, `postman` | Section 5. `payment-service` is seeded as well, because the service-authentication scenario requires it |

## 12. Left for later

| Item | Where it goes |
|------|----------------|
| Lockout, `login_audit`, key rotation, admin CRUD, logout, access-token denylist | SPEC-10 |
| `common-test` | The second service that needs a shared Testcontainers setup |
| Client-credentials `RestClient` interceptor | The first service that calls another service over HTTP |
| Payment and account behavior | SPEC-02 onward. Their gateway routes exist here and have no process behind them |
| Audience check | A later hardening of `common-security` |
| Extracting correlation parsing into `common-core` | When a change is allowed to touch that module |
| Per-service CI path filters | Still the deferred SPEC-00 item |
| Kafka authentication, Keycloak, an identity container | Out of scope |
