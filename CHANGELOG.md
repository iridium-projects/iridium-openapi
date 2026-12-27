# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project uses **Feature-driven Calendar Versioning** (`YY.RELEASE.PATCH`):

- **Releases are driven by completed features** — no fixed release dates or artificial deadlines.
- **Bugfixes can be released independently** by incrementing `PATCH` (`YY.RELEASE.PATCH`).
- **Breaking changes are documented transparently** under `### Changed` or `### Removed` with a `**BREAKING:**` prefix.
- **The release counter resets each calendar year** (e.g., `27.x.y` → `28.0.0`).

## [Unreleased]

### Added

- Initial `27.0.0` baseline and Feature-driven Calendar Versioning (`YY.RELEASE.PATCH`).
- Added `iridium.openapi.enabled` configuration property (default `true`) to toggle OpenAPI endpoint registration, `OpenApiConfig.of(title, version)` factory method, and `OpenApiWebRegistrar` for configuration-driven route registration.

### Changed

- **BREAKING:** Moved all packages and the Maven group from `cc.asylum` to `io.iridium4j` (`cc.asylum.iridium.*` → `io.iridium4j.*`, `cc.asylum.forgery.*` → `io.iridium4j.forgery.*`). Migration: replace `cc.asylum.iridium` with `io.iridium4j` and `cc.asylum` with `io.iridium4j` in imports, dependency coordinates and `META-INF/services` file names.
- **BREAKING:** Added `enabled` and `path` components to `OpenApiConfig` and converted `OpenApiController` from a static `@RestController` to a `@Component` registered dynamically by `OpenApiWebRegistrar` (with `OpenApiController#ui()` returning `Response<?>`). Migration: replace two-argument `new OpenApiConfig(title, version)` calls with `OpenApiConfig.of(title, version)` or the four-argument canonical constructor.

### Deprecated

### Removed

### Fixed

### Security

- Upgraded `swagger-core` from `2.2.54` to `2.2.56`.
- Honoured `iridium.openapi.path` (default `/api-docs`) for route mounting and the Swagger UI specification URL, rejected unsafe path characters, and added `iridium.openapi.enabled` to disable OpenAPI endpoints (`INFO-04`).
