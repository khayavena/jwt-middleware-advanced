# jwt-middleware-advanced

Reusable Spring Boot JWT security library for services that validate tokens from a central auth service.

## What it provides

- JWT signature and issuer validation
- Auto-configured Spring Security filter chain
- Client-defined secured and unsecured URL patterns
- API version placeholder expansion for route patterns (`{version}`)
- Maven Local publishing with patch version bump support

## Quick start

1. Publish this library:

```bash
./gradlew publishToMavenLocal
```

2. Add it to your client service:

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation 'com.middleware:jwt-middleware-advanced:1.0.1'
}
```

3. Configure JWT + routes in the client `application.yml`:

```yaml
jwt:
  secret: ${AUTH_PULSE_JWT_SECRET}
  issuer: ${AUTH_PULSE_JWT_ISSUER}
  api-versions:
    - v1
  unsecured-urls:
    - /auth/**
    - /swagger-ui/**
    - /v3/api-docs/**
  secured-urls:
    - /api/{version}/**
```

## Full integration documentation

See `docs/integration.md` for complete setup, token contract, claims usage, override points, troubleshooting, and release workflow.

## Versioning and release

Publish current version and bump patch:

```bash
./gradlew publishAndBumpPatchVersion
```

Coordinates are maintained in `gradle.properties`.
