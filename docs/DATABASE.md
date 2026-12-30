# Database schema

The schema is managed by [Flyway](https://documentation.red-gate.com/flyway). Migrations run when the application starts, then Hibernate checks that the schema matches the entities (`ddl-auto=validate`). If either step fails, the application does not start.

## Changing the schema

1. Add `src/main/resources/db/migration/V<N>__<description>.sql`, with N = last version + 1.
2. Update the entities in the same pull request.
3. Never edit a migration that has been merged: Flyway compares checksums and refuses to start. Fix it with a new one.

## Databases created before Flyway (0.1.0)

Such a database has tables but no migration history, so Flyway refuses to touch it. Declare once that it is already at version 1:

```properties
spring.flyway.baseline-on-migrate=true
```

Remove the setting after the first successful start. It stays off by default, so that an unexpected database is never adopted silently.
