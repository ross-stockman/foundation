# Foundation

Shared Java libraries for my development projects, organized as a Maven multi-module repository.

Most features are split in two: a core or API module that defines the interfaces, and a separate module that implements them with a specific framework. Code that depends only on the interfaces does not need to change when the framework does.

## Modules

### `foundation/`

Current libraries, built for Spring Boot 4, Spring Framework 7 and Jackson 3.

| Module | Description |
|---|---|
| `arbiter` | Runs a task exactly once by coordinating with an external state |
| `config-core` | Interfaces for resolving client-specific configuration properties |
| `config-spring` | Spring Boot implementation of `config-core` |
| `json-core` | Interfaces for JSON serialization and deserialization |
| `json-jackson` | Jackson 3 implementation of `json-core` |
| `jwt-utils` | Decodes JWTs and reads their claims. Does not verify signatures |
| `retry-api` | Interfaces for retrying operations |
| [`retry-spring`](foundation/retry-spring/README.md) | Spring Framework 7 implementation of `retry-api` |
| [`test-utils`](foundation/test-utils/README.md) | Utilities for unit and integration tests |
| `validation-core` | Interfaces for validating objects |
| `validation-spring` | Spring implementation of `validation-core` |

### `legacy/`

Implementations of the same interfaces for older framework versions.

| Module | Description |
|---|---|
| `json-jackson2` | Jackson 2 implementation of `json-core` |
| `retry-spring6` | Spring Framework 6 implementation of `retry-api` |

### `samples/`

A place for code samples and experiments. It has no samples yet and is not part of the build.

## Building

Requires JDK 26 or later and Maven.

```bash
mvn clean test
```

To test one module along with the modules it depends on:

```bash
mvn test -pl foundation/retry-spring -am
```

## Conventions

- The Java and Spring Boot versions are set in the root `pom.xml`. The Spring Boot 3 version used by the legacy modules is set in `legacy/pom.xml`.
- New libraries go in `foundation/` and are registered in `foundation/pom.xml`.
- Implementations for older framework versions go in `legacy/` and are registered in `legacy/pom.xml`.

## Adding a sample

1. Create a directory under `samples/` with a `pom.xml` that uses `samples/pom.xml` as its parent.
2. Register the new module in `samples/pom.xml`.
3. For the first sample, also add `samples` to the modules in the root `pom.xml`.

## License

Licensed under the [Apache License 2.0](LICENSE).
