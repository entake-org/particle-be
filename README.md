# Particle for Spring by Entake

Particle is a set of reusable Java and Spring components maintained by Entake. It is intended to be added to an existing Spring application; this repository is a collection of libraries and Maven parent POMs, not a runnable application.

## Release and requirements

- Current release: `4.2.0`
- Java: `25`
- Spring Boot dependency management: `4.2.0`
- License: Apache License 2.0 (see [LICENSE](LICENSE))

## Modules

Add only the modules your application needs. The library artifacts use the Maven group ID `io.entake.particle`.

| Module | Artifact ID | Purpose |
| --- | --- | --- |
| Core | `core` | Shared Spring MVC configuration, JSON/Jackson support, mapping, filters, and common DTOs and services. |
| Security | `security` | Spring Security configuration, OAuth/JWT authentication, URL authorization, and CORS support. |
| Exceptions | `exceptions` | Common REST exceptions, exception handling, and error response models. |
| Audit | `audit` | Auditing annotations, aspects, models, and audit writer abstractions. |
| AWS | `aws` | AWS service integrations, including S3 and DynamoDB helpers. |
| Database | `database` | JDBC, HikariCP, and jOOQ configuration and utilities. |
| SmartyStreets | `smartystreets` | SmartyStreets US street-address lookup integration. |
| Dependency management | `dependencies` | Spring Boot parent and managed third-party dependency versions; not an application runtime library. |
| Parent | `parent` | Shared parent POM with Particle component version management. |

## Add a module to an application

For example, to use the core module, add this dependency to your Maven project. Replace `core` with another module artifact ID as needed.

```xml
<dependency>
    <groupId>io.entake.particle</groupId>
    <artifactId>core</artifactId>
    <version>4.2.0</version>
</dependency>
```

Particle modules are versioned together in this release. The `parent` POM can be used by applications that want Particle's managed component versions; the individual module dependency above is sufficient when you manage dependency versions yourself.

## Spring integration notes

- `MasterApplicationConfig` provides shared MVC beans, including a configured `RestClient`, `JsonMapper`, and `ModelMapper`. Extend or register the configuration according to your application's Spring configuration conventions, then customize the provided extension points where needed.
- The JSON hijacking interceptor wraps handler responses declared as arrays or collections (including supported `HttpEntity`/`ResponseEntity` bodies) in a JSON object with a `data` property. Consumers of those endpoints should expect `{"data": [...]}` rather than a top-level array. A handler declared as `Object` cannot be classified from its signature, so verify such endpoints separately.
- Security configuration is stateless and disables CSRF protection. Use it for APIs authenticated with explicitly supplied bearer tokens; applications that authenticate with cookies or sessions need an appropriate CSRF strategy.
- SmartyStreets integration is conditional: set `smartystreets.enabled=true` and provide `smartystreets.auth.id` and `smartystreets.auth.token` to enable its client and address service.

### Security configuration properties

The OAuth configuration requires these application properties:

```yaml
security:
  oauth2:
    identity_pool_url: ${OAUTH_ISSUER_URL}
    jwks_suffix: /.well-known/jwks.json
    timeout:
      connection: 2000
      read: 2000
    client_id: ${OAUTH_CLIENT_ID}
```

For Cognito, `identity_pool_url` should be the user-pool issuer URL. The verifier requires `exp` and `sub`; it validates Cognito access tokens using `token_use=access` and `client_id`, and ID tokens using `aud`. Keep the expected client ID aligned with the token type your application sends.

Other supported security settings include:

| Property | Purpose |
| --- | --- |
| `security.urls.public` | Comma-separated public URL patterns. |
| `security.urls.authenticated` | Comma-separated URL patterns requiring authentication. |
| `security.oauth2.groupsclaim` | Optional claim name used to obtain group authorities. |
| `access.control.origin` | Allowed CORS origins. Related settings include `access.control.methods`, `access.control.maxage`, `access.control.allowheaders`, and `access.control.exposeheaders`. |

The core cache filter also accepts `cacheable.uris` and `cacheable.max.age`; the latter is measured in minutes and defaults to `1440` (one day). Review the cache policy for your endpoints before enabling it.

## Build and test

Build and run tests for all modules from the repository root:

```bash
mvn test
```

Run a single module's tests, for example:

```bash
mvn -f core/pom.xml test
```

## Repository layout

Each library module has its own `pom.xml` and source tree under `src/main/java`; tests are under `src/test/java`. The root `pom.xml` aggregates the modules for reactor builds. `dependencies/pom.xml` centralizes Spring Boot and third-party dependency versions, while `parent/pom.xml` manages the versions of the Particle library artifacts.
