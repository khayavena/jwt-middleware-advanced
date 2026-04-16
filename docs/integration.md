# Integration Guide

This guide shows how to integrate `jwt-middleware-advanced` into a Spring Boot service.

---

## 1) Publish the library to Maven Local

From this project root:

```bash
# Publish current version
./gradlew publishToMavenLocal

# Publish and auto-increment the patch version for the next release
./gradlew publishAndBumpPatchVersion
```

Coordinates come from `gradle.properties`:

| Property    | Value                      |
|-------------|----------------------------|
| Group       | `com.middleware`           |
| Artifact    | `jwt-middleware-advanced`  |
| Version     | `1.0.1`                    |

---

## 2) Add the dependency to a client app

> **Requirements:** Java 17+, Spring Boot 3.2.x

---

### Gradle (`build.gradle`)

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '3.2.5'
    id 'io.spring.dependency-management' version '1.1.5'
}

repositories {
    mavenLocal()   // required — library is published locally
    mavenCentral()
}

dependencies {
    // JWT middleware library (pulls in Spring Security, Web, Autoconfigure transitively)
    implementation 'com.middleware:jwt-middleware-advanced:1.0.1'

    // jjwt runtime — must be declared explicitly in the client app
    runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.11.5'
    runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.11.5'
}
```

> `spring-boot-starter-security`, `spring-boot-starter-web`, and `jjwt-api` are **transitive** — they are pulled in automatically.  
> Only `jjwt-impl` and `jjwt-jackson` are `runtimeOnly` in the library and must be redeclared in the client app.

---

### Kotlin DSL (`build.gradle.kts`)

```kotlin
plugins {
    java
    id("org.springframework.boot") version "3.2.5"
    id("io.spring.dependency-management") version "1.1.5"
}

repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation("com.middleware:jwt-middleware-advanced:1.0.1")

    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.11.5")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.11.5")
}
```

---

### Maven (`pom.xml`)

```xml
<properties>
    <java.version>17</java.version>
    <spring-boot.version>3.2.5</spring-boot.version>
</properties>

<!-- 1. Use Spring Boot as parent (handles transitive dependency versions) -->
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.2.5</version>
</parent>

<!-- 2. Add mavenLocal so Maven can resolve the locally published library -->
<repositories>
    <repository>
        <id>local-maven</id>
        <url>file://${user.home}/.m2/repository</url>
    </repository>
</repositories>

<dependencies>

    <!-- JWT middleware library -->
    <!-- Transitively includes: spring-boot-starter-security, spring-boot-starter-web, jjwt-api -->
    <dependency>
        <groupId>com.middleware</groupId>
        <artifactId>jwt-middleware-advanced</artifactId>
        <version>1.0.1</version>
    </dependency>

    <!-- jjwt runtime providers — must be declared explicitly in the client app -->
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>0.11.5</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>0.11.5</version>
        <scope>runtime</scope>
    </dependency>

</dependencies>
```

> If you are **not** using `spring-boot-starter-parent`, import the Spring Boot BOM instead:
>
> ```xml
> <dependencyManagement>
>     <dependencies>
>         <dependency>
>             <groupId>org.springframework.boot</groupId>
>             <artifactId>spring-boot-dependencies</artifactId>
>             <version>3.2.5</version>
>             <type>pom</type>
>             <scope>import</scope>
>         </dependency>
>     </dependencies>
> </dependencyManagement>
> ```

---

## 3) Configure the client app

Add this to the consuming app's `application.yml`:

```yaml
jwt:
  secret: ${AUTH_PULSE_JWT_SECRET}
  issuer: ${AUTH_PULSE_JWT_ISSUER}

  api-versions:
    - v1
    - v2

  unsecured-urls:
    - /auth/**
    - /swagger-ui/**
    - /v3/api-docs/**

  secured-urls:
    - /api/{version}/**
    - /admin/**
```

### Property reference

| Property            | Required | Description                                                      |
|---------------------|----------|------------------------------------------------------------------|
| `jwt.secret`        | ✅        | Signing secret **shared with auth-pulse-service**               |
| `jwt.issuer`        | ✅        | Issuer claim expected in the token (`auth-pulse-service`)       |
| `jwt.api-versions`  | optional | Expands `{version}` placeholders in URL patterns                |
| `jwt.unsecured-urls`| optional | Public paths — no token required                                 |
| `jwt.secured-urls`  | optional | Protected paths — valid JWT required                             |

> **Legacy aliases** also supported for backward compatibility:
> - `jwt.permit-all` → same as `jwt.unsecured-urls`
> - `jwt.authenticated` → same as `jwt.secured-urls`

---

## 4) Aligning secrets with auth-pulse-service

`auth-pulse-service` stores its secret **Base64-encoded** in `application.properties`:

```properties
jwt.secret=mks8K4ZfO3cKXZgV1P9h8RQd...   # Base64-encoded
jwt.issuer=auth-pulse-service
```

When passing the secret to client apps, supply the same Base64 value via the environment variable:

```bash
export AUTH_PULSE_JWT_SECRET=mks8K4ZfO3cKXZgV1P9h8RQd...
export AUTH_PULSE_JWT_ISSUER=auth-pulse-service
```

Both services must use **the same raw bytes** for HMAC verification to succeed.

---

## 5) Issuer validation

Every token issued by `auth-pulse-service` carries:

```json
{ "iss": "auth-pulse-service" }
```

The middleware validates both:

1. **Signature** — using `jwt.secret` (rejects tampered tokens)
2. **Issuer claim** — using `jwt.issuer` (rejects tokens from unknown issuers)

You need **both** because:

- The secret alone cannot tell you *which* system issued the token — if another service happens to share the secret, a token from that service would still pass.
- The issuer alone is trivially forgeable — anyone can put any string in `"iss"`.
- Together they give cryptographic proof that the token came specifically from `auth-pulse-service`.

Set `jwt.issuer=auth-pulse-service` in every client app.

---

## 6) URL matching behaviour

Rules are evaluated in declaration order:

- `unsecured-urls` → `permitAll()`
- `secured-urls` → `authenticated()`
- `{version}` tokens are expanded from `jwt.api-versions`

### Version expansion example

```yaml
jwt:
  api-versions:
    - v1
    - v2
  secured-urls:
    - /api/{version}/orders/**
```

Expands to:

- `/api/v1/orders/**`
- `/api/v2/orders/**`

### Secure everything except public paths

```yaml
jwt:
  unsecured-urls:
    - /auth/**
    - /swagger-ui/**
    - /v3/api-docs/**
  secured-urls:
    - /**
```

> By default, any URL not matched by a rule is **open** (`permitAll`).

---

## 7) Token contract

Clients must send:

```http
Authorization: Bearer <token>
```

The filter validates:

| Check         | Failure response    |
|---------------|---------------------|
| Valid signature  | `401 Unauthorized` |
| Issuer matches   | `401 Unauthorized` |
| Token not expired| `401 Unauthorized` |

---

## 8) Reading username and user id in client code

### Username — via Spring Security principal

```java
@GetMapping("/api/v1/me")
public Map<String, Object> me(Authentication authentication) {
    return Map.of("username", authentication.getName());
}
```

The `sub` claim is set as the principal name automatically by the filter.

### User id — via `JwtUtil`

`auth-pulse-service` writes the user id under the claim key **`userId`**.  
The library reads `userId` first, then falls back to `id` for compatibility with other issuers.

```java
@RestController
@RequiredArgsConstructor
class ProfileController {
    private final JwtUtil jwtUtil;

    @GetMapping("/api/v1/profile")
    public Map<String, Object> profile(@RequestHeader("Authorization") String authorization) {
        String token = authorization.substring(7); // strip "Bearer "
        return Map.of(
                "username", jwtUtil.getUsername(token),
                "userId",   jwtUtil.getUserId(token)
        );
    }
}
```

### Claims available in auth-pulse tokens

| Claim     | Description                   | Accessed via                  |
|-----------|-------------------------------|-------------------------------|
| `sub`     | Username (login name)         | `authentication.getName()` or `jwtUtil.getUsername(token)` |
| `userId`  | MongoDB user document id      | `jwtUtil.getUserId(token)`    |
| `iss`     | Issuer (`auth-pulse-service`) | validated automatically       |
| `exp`     | Expiration timestamp          | validated automatically       |

---

## 9) Auto-configuration and overriding defaults

The library auto-registers the following beans **only when not already present** in the application context:

| Bean                      | Purpose                                           |
|---------------------------|---------------------------------------------------|
| `JwtUtil`                 | Token parsing and claim extraction                |
| `SecurityRuleService`     | Builds permit/authenticated rules from config     |
| `JwtAuthenticationFilter` | Extracts JWT from `Authorization` header          |
| `SecurityFilterChain`     | Wires filter and rules into Spring Security       |

To customise security behaviour, define your own `SecurityFilterChain` bean — the library's default will be skipped.

---

## 10) Troubleshooting

### Token rejected with `401 Unauthorized`

- Verify `jwt.secret` matches the value used by `auth-pulse-service` (same Base64 string)
- Verify `jwt.issuer=auth-pulse-service` in the client app config
- Verify header is exactly `Authorization: Bearer <token>` (note the space)
- Verify the token has not expired

### Secured URL not protected

- Verify the path matches a pattern in `jwt.secured-urls`
- Verify `jwt.api-versions` is set when using `{version}` placeholders
- Verify the path is **not** also listed in `jwt.unsecured-urls` (unsecured rules take precedence)

### IDE shows JUnit unresolved while Gradle passes

```bash
./gradlew cleanIdea idea
```

### `getUserId` returns `null`

- Confirm the token was issued by `auth-pulse-service` — it uses the `userId` claim
- Tokens from other issuers may use `id` — the library checks both automatically
