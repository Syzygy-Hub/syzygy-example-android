# Changelog

All notable changes to `syzygy-example-android` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [3.5.7] - 2026-12-30

The app now starts from the syzygy-base-android 3.5.7 skeleton.

### Added
- Demo mode in every build, release included: on by default, switched in Settings, with a "Demo" badge on every screen. An in-app backend answers every request, so nothing leaves the device
- Home greets the user by name from `GET /me`, and Activity lists `GET /items` page by page with pull to refresh
- Settings opens from "Sign in" too, and has an Appearance choice that is kept across restarts
- Assistant: a streaming chat that can change the app's appearance through a tool call
- AI Settings: demo, OpenAI-style, Claude or a custom service, each with its own values and its own key in secure storage. In Demo mode the demo assistant is always used
- Showcase list with one page per Syzygy library
- Crash handling, lifecycle forwarding, online/offline detection, console analytics and the fake AI provider, as in Base
- Off-by-default switches that build against local Foundation, Core, Services, UI and AI checkouts

### Changed
- The Features screen is now the "Together" page of the showcase, and its Theme card themes only a preview panel
- Signing out clears every screen's data
- Demo and real sessions are stored apart, so Demo mode never touches a real session
- Debug builds accept an `http` server address; the access token is still sent over `https` only
- `versionName` 3.5.7, `versionCode` 350700

### Removed
- The debug-only demo backend

## [3.5.0] - 2026-12-26

The app is rebuilt from syzygy-base-android 3.5.0.

### Added
- Features screen with six offline demos: networking with retry, shared token refresh, event bus, state store, streaming reply with Cancel, and themes including a custom light and dark theme
- From Base: login, session restore, token refresh and logout against `{base}/auth/...`, Settings screen, crash-reporting hook, release signing placeholders
- Tests for the demo logic, the login flow, the DI container and demo mode in debug and release

### Changed (breaking)
- Syzygy Foundation, Core, Services, AI and UI 3.5.0
- Demo login is now `demo@syzygy.dev` / `demo1234` (was `demo@syzygy.example` / `demo-password`)
- The demo login is in debug builds only; a release build with no API base URL refuses login
- `BASE_URL` build field replaced by `API_BASE_URL`, set from `app.apiBaseUrl.dev` / `app.apiBaseUrl.prod`
- The session is stored securely and restored at launch (was in memory only)
- `versionName` 3.5.0, `versionCode` 350000

### Removed (breaking)
- The layer-by-layer Features screen, `OfflineLLMProvider`, `DemoAuthRepository`, `AuthUseCase` and the `USE_DEMO_LOGIN` flag
- Retrofit, Gson, the OkHttp logging interceptor, AndroidX Security, `TokenRefreshNetworkClient` and template tests
- `setup.sh`

## [3.0.0] - 2026-10-18

### Added
- Release workflow `.github/workflows/release.yml` from the Hub's app release template. It fires on strict bare-semver tags and calls `app-release.yml@main`.
- Library compatibility table in the README.
- The demo login is documented as shipping in all build types, including release builds.

### Changed
- CI caller aligned with the Hub's Android app CI template: `project_type: app`, `module: ':app'`, Java 21. Triggers are push-only with tags excluded.
- Lint: one ktlint setup, the ktlint-cli 1.0.1 task in `app/build.gradle.kts`, now checks Kotlin sources. The ktlint Gradle plugin is removed.
- Removed the placeholder instrumented test template.
- README rewritten to the v3.0.0 facts. The one-time rename steps are removed.
- `versionName` 3.0.0, `versionCode` 2.

## [1.0.0] - 2026-10-16

### Added
- Home screen showing the signed-in email, with buttons to open Features and to log out
- Features screen demonstrating each layer with public APIs and no keys: Foundation (`SyzygyID`), Core (`ConfigRegistry`, `FeatureFlag`), Services (`StorageProvider`, `StorageTypeMismatchError`), AI (`LLMProvider` with an offline provider written in the app) and UI (`PrimaryButton`, `CardView`, `ProgressBar`)
- Offline `LLMProvider` implementation in the app (`OfflineLLMProvider`)

### Changed
- App renamed from SyzygyBase to Syzygy Example (applicationId `com.syzygyhub.example`, project `SyzygyExample`)
- Syzygy layers remain declared at 3.0.0 on JitPack (Foundation, Core, Services, AI, UI)

