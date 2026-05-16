# Foundation

A consolidated repository for sample code and shared development libraries.

## Project Structure

This project is organized as a Maven multi-module repository:

- `libraries/`: Shared utility modules and libraries that can be reused across different samples.
- `samples/`: Individual code samples, experiments, and proof-of-concepts.
- `archive/`: Legacy code and previous projects kept for reference (ignored by Maven).

## Best Practices

- **Java Version**: This project uses Java 26.
- **Dependency Management**: Common dependency versions (like Spring Boot) are managed in the root `pom.xml`.
- **Organization**: New utilities should be added under `libraries/`, and new demonstrations should be added under `samples/`.
- **Modularization**: Each sample should be its own Maven module.

## How to add a new sample

1. Create a new directory under `samples/`.
2. Add a `pom.xml` in that directory that inherits from `samples/pom.xml`.
3. Register the new module in `samples/pom.xml`.
