# Technical Decisions (ADR Log) — Road Guide

## Overview

Architecture Decision Records documenting significant technical choices, trade-offs, and rationale.

**Status**: 🟡 Active decision log — implemented and proposed decisions are distinguished below.

---

## ADR Format

| Field | Description |
|-------|-------------|
| **ID** | ADR-YYYYMMDD-XXX |
| **Status** | Proposed / Accepted / Superseded / Deprecated |
| **Date** | Decision date |
| **Context** | Problem statement |
| **Decision** | What was chosen |
| **Consequences** | Trade-offs, follow-up work |
| **Related** | Files, docs, issues |

---

## ADR-20241112-001: Local-First Architecture

**Status**: Accepted
**Date**: 2024-11-12

### Context
Road Guide handles sensitive location data. Users must trust that their daily movements aren't uploaded without consent.

### Decision
- All location data (points, routes, stays) stored locally in Room database
- No automatic cloud sync or analytics
- Environmental API calls use coordinates only (no user identity)
- Optional account/sync as future opt-in feature

### Consequences
- ✅ Privacy by default
- ✅ Works offline
- ❌ No cross-device history without sync
- ❌ Data loss if phone lost (mitigated by export)

### Related
- `03_DATA_MODEL_AND_DATABASE.md` — Room entities
- `10_BACKGROUND_SERVICES_AND_PERMISSIONS.md` — Privacy controls

---

## ADR-20241112-002: Foreground Service for Background Tracking

**Status**: Accepted
**Date**: 2024-11-12

### Context
Android restricts background location access. App must track continuously (screen off, app closed).

### Decision
- Use `ForegroundService` with `FOREGROUND_SERVICE_TYPE_LOCATION`
- Persistent notification with pause/resume actions
- `START_STICKY` + `BootReceiver` for process death recovery
- Adaptive intervals to balance battery vs accuracy

### Consequences
- ✅ Meets Android 10+ background location requirements
- ✅ User awareness via notification
- ✅ Survives process death
- ⚠️ Notification always visible (cannot hide on Android 14+)
- ⚠️ Battery impact (mitigated by adaptive intervals)

### Related
- `04_GPS_AND_TRACKING.md` — Service architecture
- `10_BACKGROUND_SERVICES_AND_PERMISSIONS.md` — Permission flow

---

## ADR-20241112-003: Exposure Model — Relative Score (0–100), Not Medical Dose

**Status**: Accepted
**Date**: 2024-11-12

### Context
Spec explicitly forbids medical claims. Exposure must be "relative ecological load estimation."

### Decision
- Formula: `E = K × P × T × A × R × W × S` → normalized 0–100
- No μg/m³ dose output
- No health risk language
- UI labels: "Estimated Exposure", "Environmental Exposure Score"
- Confidence & Coverage always shown separately

### Consequences
- ✅ Avoids regulatory/liability issues
- ✅ Honest about model limitations
- ⚠️ Users may misinterpret score as absolute
- ⚠️ Requires clear disclaimer in UI (Settings → Environmental Preferences)

### Related
- `05_EXPOSURE_ENGINE_AND_FORMULAS.md` — Full formula documentation
- `08_UI_UX_AND_DESIGN_SYSTEM.md` — Exposure display components

---

## ADR-20241112-004: Open-Meteo Air Quality (CAMS model) for Environmental Data

**Status**: Accepted (superseded by ADR-20261123-001)
**Date**: 2024-11-12

### Context
Need global air quality + weather data. No personal sensors.

### Decision
- Primary: Open-Meteo Weather API + Air Quality API (uses CAMS model as backend)
- No API key required (free tier: 10k/day)
- Hourly resolution, ~11km (EU) / ~45km (global)
- Cache 1 hour, validate: max age 3h, max distance 30km

### Consequences
- ✅ Free, no auth, global coverage
- ✅ Consistent weather + AQ from same provider
- ⚠️ Resolution too coarse for street-level (mitigated by OSM context)
- ⚠️ Modeled data, not measured (documented in Confidence)
- ⚠️ Rate limits (cache aggressively)

### Related
- `06_ENVIRONMENTAL_DATA_AND_INTEGRATIONS.md` — API contracts

---

## ADR-20241112-005: OSM + Overpass for Geographic Context

**Status**: Accepted
**Date**: 2024-11-12

### Context
Need road types, green areas, industrial zones for exposure modifiers.

### Decision
- OpenStreetMap via Overpass API
- Query radius: 200m (segments), 500m (stays)
- Cache 24 hours
- Tags: highway, landuse, leisure, natural, industrial, amenity, railway

### Consequences
- ✅ Rich, global, free geographic data
- ✅ Community maintained
- ⚠️ Overpass public instance rate-limited (self-host for production)
- ⚠️ Data quality varies by region
- ⚠️ Not real-time (OSM updates propagate)

### Related
- `06_ENVIRONMENTAL_DATA_AND_INTEGRATIONS.md` — Overpass queries

---

## ADR-20241112-006: OSRM for Routing (Self-Hosted)

**Status**: Accepted
**Date**: 2024-11-12

### Context
Eco Route Planner needs multiple route alternatives with geometry.

### Decision
- OSRM as primary routing engine
- Self-hosted (public demo unreliable)
- Profiles: driving, walking, cycling
- `alternatives=true` for multiple routes
- Valhalla as fallback/alternative (supports transit)

### Consequences
- ✅ Fast, free, supports alternatives
- ✅ Customizable profiles
- ⚠️ Self-hosting requires infrastructure
- ⚠️ No public transit in OSRM (Valhalla needed)
- ⚠️ Alternative routes not guaranteed

### Related
- `07_ROUTING_AND_MAPS.md` — Routing architecture

---

## ADR-20241112-007: MapLibre + OpenFreeMap for Map Display

**Status**: Accepted
**Date**: 2024-11-12

### Context
Need vector map rendering with custom styling for exposure overlays.

### Decision
- MapLibre Native Android (FOSS fork of Mapbox)
- OpenFreeMap tiles (Liberty style, free, no key)
- Custom style JSON for pastel palette + exposure layers
- Offline caching via MapLibre offline manager

### Consequences
- ✅ No Mapbox token/pricing
- ✅ Full style control
- ✅ GPU accelerated
- ⚠️ Tile provider has no SLA
- ⚠️ Style maintenance burden

### Related
- `07_ROUTING_AND_MAPS.md` — Map stack
- `08_UI_UX_AND_DESIGN_SYSTEM.md` — Map colors

---

## ADR-20241112-008: Jetpack Compose + MVVM + Repository

**Status**: Accepted
**Date**: 2024-11-12

### Context
Modern Android UI, testable architecture, reactive state.

### Decision
- UI: Jetpack Compose (Material 3)
- Architecture: MVVM with Use Cases (Clean Architecture)
- State: `StateFlow` / `MutableStateFlow`
- DI: Hilt (or existing project solution)
- Navigation: Compose Navigation + Bottom Nav

### Consequences
- ✅ Declarative UI, less boilerplate
- ✅ Testable domain layer
- ✅ Reactive updates
- ⚠️ Compose learning curve
- ⚠️ MapLibre Compose integration less mature

### Related
- `02_SYSTEM_ARCHITECTURE.md` — Package structure
- `08_UI_UX_AND_DESIGN_SYSTEM.md` — Compose components

---

## ADR-20241112-009: Room Database with Incremental Migrations

**Status**: Accepted
**Date**: 2024-11-12

### Context
Complex relational data (points, routes, segments, stays, places, env samples).

### Decision
- Room with `@Entity` classes
- Foreign keys with CASCADE/SET_NULL
- Versioned migrations (no destructive in prod)
- Indices on timestamp, routeId, coordinate for query performance
- DataStore for simple preferences

### Consequences
- ✅ Type-safe, compile-time verified SQL
- ✅ Reactive `Flow` queries
- ✅ Migration safety
- ⚠️ Schema changes require migration code
- ⚠️ Large LocationPoint table needs cleanup policy

### Related
- `03_DATA_MODEL_AND_DATABASE.md` — Full schema

---

## ADR-20241112-010: No Dark Mode (v1)

**Status**: Accepted
**Date**: 2024-11-12

### Context
Spec defines light pastel palette. Dark mode adds significant design/testing effort.

### Decision
- v1: Light theme only (pastel greens/blues)
- Design tokens support dark mode structurally (separate color scheme)
- Dark mode as post-v1 feature

### Consequences
- ✅ Faster v1 delivery
- ✅ Consistent with spec visuals
- ⚠️ User expectation for dark mode
- ⚠️ Battery on OLED (minor)

### Related
- `08_UI_UX_AND_DESIGN_SYSTEM.md` — Color tokens

---

## ADR-20241112-011: Activity Recognition API Optional

**Status**: Accepted
**Date**: 2024-11-12

### Context
`ACTIVITY_RECOGNITION` permission improves transport classification but requires runtime prompt.

### Decision
- Make Activity Recognition optional
- Core classification uses GPS speed/acceleration/OSM
- If granted → enhance confidence
- If denied → degrade gracefully (show lower confidence)

### Consequences
- ✅ Fewer permission prompts
- ✅ Works without extra permission
- ⚠️ Lower classification accuracy without it
- ⚠️ Must handle both paths in MovementEngine

### Related
- `04_GPS_AND_TRACKING.md` — Movement detection
- `10_BACKGROUND_SERVICES_AND_PERMISSIONS.md` — Permission flow

---

## ADR-20241112-012: Exposure Normalization — Sigmoid Function

**Status**: Proposed
**Date**: 2024-11-12

### Context
Daily raw exposure sum must map to 0–100. Simple capping loses differentiation.

### Decision
- Use logistic/sigmoid normalization: `100 / (1 + exp(-k × (raw - x0)))`
- Calibrate `k` (steepness) and `x0` (midpoint) from test data
- Alternative: percentile mapping from population simulation

### Consequences
- ✅ Smooth, monotonic, bounded
- ✅ Differentiates high-exposure days
- ⚠️ Requires calibration data
- ⚠️ Parameters need validation

### Related
- `05_EXPOSURE_ENGINE_AND_FORMULAS.md` — Daily aggregation

---

## ADR-20241112-013: Private Zones via Geofencing API

**Status**: Accepted
**Date**: 2024-11-12

### Context
Users need to exclude sensitive locations (home, doctor) from detailed history.

### Decision
- Android Geofencing API for enter/exit detection
- Points in zone flagged with `PRIVATE_ZONE` quality bit
- Stays in zone: `privacyStatus = EXCLUDED`
- Timeline shows placeholder; exposure optionally excluded

### Consequences
- ✅ System-managed, battery-efficient
- ✅ Real-time zone awareness
- ⚠️ Geofence limit: 100 per app
- ⚠️ Requires location permission (already have)

### Related
- `10_BACKGROUND_SERVICES_AND_PERMISSIONS.md` — Private zones
- `03_DATA_MODEL_AND_DATABASE.md` — PrivacyZone entity

---

## ADR-20241112-014: Kotlinx Serialization for Export/Import

**Status**: Accepted
**Date**: 2024-11-12

### Context
User data export (GDPR) and potential future sync.

### Decision
- `@Serializable` on export DTOs
- JSON format with version field
- ISO-8601 timestamps, epoch ms for compactness
- Separate export schema from Room entities

### Consequences
- ✅ Multi-platform, Kotlin-native
- ✅ Versioning support
- ⚠️ Custom serializers for Instant/LocalDate

### Related
- `09_API_AND_DATA_CONTRACTS.md` — Export format

---

## ADR-20241112-015: No Crash Reporting SDK (v1)

**Status**: Accepted
**Date**: 2024-11-12

### Context
Privacy-first: no third-party data collection.

### Decision
- v1: No Firebase Crashlytics, Sentry, etc.
- Use Play Console Vitals + local crash logs
- User-initiated bug report via email intent

### Consequences
- ✅ Zero third-party data
- ✅ Simpler build
- ⚠️ Slower crash detection
- ⚠️ Manual reproduction needed

### Related
- `10_BACKGROUND_SERVICES_AND_PERMISSIONS.md` — Privacy controls

---

## Decision Index

| ID | Topic | Status |
|----|-------|--------|
| ADR-001 | Local-first architecture | Accepted |
| ADR-002 | Foreground Service tracking | Accepted |
| ADR-003 | Relative exposure score (0–100) | Accepted |
| ADR-004 | Open-Meteo + CAMS | Accepted |
| ADR-005 | OSM + Overpass | Accepted |
| ADR-006 | OSRM self-hosted routing | Accepted |
| ADR-007 | MapLibre + OpenFreeMap | Accepted |
| ADR-008 | Compose + MVVM + Repository | Accepted |
| ADR-009 | Room with migrations | Accepted |
| ADR-010 | No dark mode v1 | Accepted |
| ADR-011 | Activity Recognition optional | Accepted |
| ADR-012 | Sigmoid normalization | Proposed |
| ADR-013 | Geofencing for private zones | Accepted |
| ADR-014 | Kotlinx Serialization | Accepted |
| ADR-015 | No crash reporting SDK | Accepted |
| ADR-20261127-016 | Map style — OpenFreeMap Liberty + local raster fallback | Accepted |
| ADR-20261127-017 | MapLibre version discrepancy — local AAR 13.5.4 vs catalog 11.1.0 | Accepted |

---

## Process for New Decisions

1. Create ADR file in `docs/architecture/decisions/ADR-YYYYMMDD-XXX.md`
2. Use format above
3. Link from relevant technical document
4. Update this index
5. Never delete — mark Superseded if overturned
---

## ADR-20261113-009: Build Toolchain Unblock & Data Layer Integration (TASK-009/011)

**Status**: Accepted  
**Date**: 2026-11-13

### Context
Repo had a broken/incomplete Gradle configuration and partially integrated TASK-011 sources: missing `[libraries]`/misaligned plugin aliases in `libs.versions.toml`, root/app scripts out of sync, no Room/KSP/DataStore wiring, JDK mismatch in environment (default JDK 25 incompatible with Gradle 8.10.2/AGP 8.7.3; JDK 17 absent initially), and Room entities/DAOs/DB/converters with syntax/integration issues.

### Decision
- **Toolchain (Variant A):** Gradle wrapper 8.10.2, AGP 8.7.3, Kotlin 2.0.21 + `org.jetbrains.kotlin.plugin.compose`, KSP 2.0.21-1.0.28, Compose BOM 2024.10.01, `compileSdk/targetSdk 35`, `minSdk 26`, Java 17 (`jvmToolchain(17)` + `compilerOptions.jvmTarget=JVM_17`, `source/targetCompatibility 17`).
- **Environment:** installed JDK 17 (`/usr/local/sdkman/candidates/java/17.0.21.0+2-ms`) and run wrapper with `JAVA_HOME=<jdk17>`; keep constrained flags `-Dorg.gradle.jvmargs="-Xmx1536m -XX:MaxMetaspaceSize=512m" -Dorg.gradle.daemon=false --no-build-cache`.
- **Gradle config:** rebuilt `libs.versions.toml` (`[versions]/[libraries]/[plugins]`) and aligned root/app `build.gradle.kts` (Compose enabled, Room runtime/ktx + KSP compiler, DataStore Preferences, test deps, `ksp { room.schemaLocation = "$projectDir/schemas" }`).
- **Data layer v1:** fixed/integrated Room entities, DAOs, `Converters`, and `RoadGuideDatabase` (v1, `exportSchema=true`) to compile against spec-aligned schema baseline; added minimal `TrackingPrefs` DataStore skeleton; set `ExposureConstants`/`ValidatorConstants` to exact spec values.
- **Cleanup:** removed deprecated `package` from `AndroidManifest.xml`; cleaned invalid `gradle.properties` content.

### Consequences
- ✅ `:app:assembleDebug` and `:app:lint` **BUILD SUCCESSFUL** with JDK 17 + constrained flags (verified 2026-11-13).
- ✅ Data layer sources are wired into the build (KSP/Room codegen runs) and constants match spec.
- ⚠️ Room schema/DAO coverage is a compiling v1 baseline; requires continued parity checks vs `03_DATA_MODEL_AND_DATABASE.md`, proper migrations (dev currently allows destructive fallback), and repository/usecase integration.
- ⚠️ Build depends on selecting a compatible JDK (JDK 25 default fails); document `JAVA_HOME` for reproducibility.

---

## ADR-20261127-016: Map Style — OpenFreeMap Liberty as Primary, Local Raster Fallback

**Status**: Accepted  
**Date**: 2026-11-27

### Context
`map/MapView.kt` used `https://demotiles.maplibre.org/style.json` (MapLibre demo style) — not real cartography, unsuitable for a daily exposure tracker. Spec (`07_ROUTING_AND_MAPS.md`) targets OpenFreeMap tiles. Fallback style already existed as `assets/map_style.json` (raster OpenFreeMap hybrid tiles).

### Decision
- Primary style: `https://tiles.openfreemap.org/styles/liberty` — complete OpenStreetMap-derived vector style, sprite + glyphs included, no API key, no registration (community-funded OpenFreeMap).
- Offline fallback: local `assets/map_style.json` — raster `tile.openfreemap.org/maps/hybrid/{z}/{x}/{y}.png`, tileSize 256, preserved unchanged.
- Rejected: `demotiles.maplibre.org/style.json` — demo-only style, no real cartography.
- Attribution remains enabled after style load (existing code in `loadStyleWithFallback`).
- Style is loaded at runtime on the device; build-time DNS reachability of `tiles.openfreemap.org` is not a blocker.

### Consequences
- ✅ Real vector cartography for tracker map + route overlays
- ✅ No Mapbox token/pricing, no API key
- ✅ Offline fallback preserved for no-network scenarios
- ⚠️ Tile provider has no SLA (mitigated by raster fallback)
- ⚠️ Requires verification on device/emulator (deferred to T-03)

### Related
- `app/src/main/java/com/roadguide/app/map/MapView.kt` — `MAP_STYLE_URI`, `MAP_STYLE_ASSET`
- `docs/project-knowledge/07_ROUTING_AND_MAPS.md` — Map stack (tile source OpenFreeMap Liberty)
- `tasks/T-02-map-style.md` — Task acceptance criteria

---

## ADR-20261127-017: MapLibre Version Discrepancy — Local AAR 13.5.4 vs Catalog 11.1.0

**Status**: Accepted  
**Date**: 2026-11-27

### Context
`gradle/libs.versions.toml` declares `maplibre-android = { module = "org.maplibre.maplibre-android:maplibre", version = "11.1.0" }`, but this dependency is not referenced in `app/build.gradle.kts`. The actual build uses a local AAR `app/libs/maplibre-android-13.5.4.aar` (declared via `implementation(files("libs/maplibre-android-13.5.4.aar"))`) because `maven.maplibre.org` is unreachable by DNS and the alternative requires authentication.

### Decision
- Fix the actual build version as MapLibre Native Android **13.5.4** (local AAR in `app/libs/`).
- Mark the `libs.versions.toml` entry `11.1.0` as unused / not wired into the build.
- Do not change the declared version without audit (sacred versions rule); document the discrepancy instead.
- `org.maplibre.android.MapLibre.getInstance(Context)` exists in both 11.1.0 and 13.5.4 APIs, so T-01/T-02 code is version-agnostic for this call.

### Consequences
- ✅ Build resolves and compiles against local AAR 13.5.4
- ✅ No dependency on unreachable maven.maplibre.org
- ⚠️ Version declared in catalog (11.1.0) does not match built AAR (13.5.4) — future dependency cleanup should align them
- ⚠️ Local AAR is not a Maven-published version; pin manually for reproducibility

### Related
- `app/build.gradle.kts` — MapLibre dependency declaration
- `gradle/libs.versions.toml` — unused `maplibre-android = 11.1.0` entry
- `app/src/main/java/com/roadguide/app/RoadGuideApplication.kt` — T-01 MapLibre init
- `docs/project-knowledge/13_CURRENT_IMPLEMENTATION_STATUS.md` — build toolchain section
