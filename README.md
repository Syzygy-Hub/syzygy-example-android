[![Android](https://img.shields.io/badge/Android-Kotlin-7F77DD?style=flat)](https://developer.android.com/) [![Kotlin](https://img.shields.io/badge/Kotlin-2.2-1D9E75?logo=kotlin&logoColor=white&style=flat)](https://kotlinlang.org) [![CI](https://img.shields.io/github/actions/workflow/status/Syzygy-Hub/syzygy-example-android/ci.yml?label=ci&style=flat)](https://github.com/Syzygy-Hub/syzygy-example-android/actions/workflows/ci.yml) [![Version](https://img.shields.io/badge/version-3.5.7-D85A30?style=flat)](https://github.com/Syzygy-Hub/syzygy-example-android/releases) [![License](https://img.shields.io/badge/License-MIT-green?style=flat)](LICENSE)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-dark-1200.png">
  <img src="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-light-1200.png" alt="Syzygy" width="600">
</picture>

# syzygy-example-android

The [Syzygy Base](https://github.com/Syzygy-Hub/syzygy-base-android) skeleton grown into a full Jetpack Compose app: sign-in, a paged list, an AI assistant, settings, and a showcase of every library feature.

> This is an example application. It is **not published** to any package registry. Its only release artefact is a GitHub Release.

## What is inside

| Screen | What it does |
|---|---|
| Sign in | Email and password, checked by your server or by the demo backend |
| Home | A greeting from `GET /me`, and links to the other screens |
| Activity | `GET /items` page by page, with relative dates and pull to refresh |
| Assistant | A chat with a streamed reply and a tool that changes the theme |
| Showcase | Every public feature of the five libraries, live |
| Settings | Demo mode, Appearance, AI Settings, app details and **Sign out** |

## Demo mode

On by default, in debug and release builds. A **Demo** badge shows on every screen, and a backend inside the app answers every request, whatever server address is set. No request leaves the device.

| Field | Value |
|---|---|
| Email | `demo@syzygy.dev` |
| Password | `demo1234` |

These are demo values only, not secrets. **Use the demo account** on the sign-in screen fills them in.

Turn Demo mode off in **Settings**. That signs the demo user out, clears the demo data and switches to your server. With no address set, sign-in says "API base URL not configured". A real session is kept while Demo mode is on and comes back when it is turned off.

## Assistant and AI Settings

The assistant works without a key: it then uses the demo assistant, which runs on the device. Try "dark mode". To use a real service, turn Demo mode off and open **Settings > AI Settings**:

| Provider | Fields |
|---|---|
| OpenAI-style | Base URL, model, API key |
| Claude | Model, API key |
| Custom | URL, model, API key |

- While Demo mode is on, the demo assistant is always used, whatever is saved.
- The key is encrypted with an Android Keystore key, left out of backups, never shown or logged, and **Remove key** deletes it.
- A key stored on a device can still be extracted. A production app should call its own server.
- For another service, copy `features/assistant/data/CustomService.kt` and change the request and the two readers.

## Showcase

Each entry has a control and a visible result. Everything runs on the device, against fakes or servers inside the app.

| Page | Entries |
|---|---|
| Together | Networking, token refresh, events, state, streaming, theme |
| Foundation | IDs, time, versions, errors, load state, paging, every contract |
| Core | Dependency injection, configuration, event bus, flags, navigation, scheduling, state, validation |
| Services | Networking, authentication, storage, files, WebSocket, push, redaction, online and offline |
| UI | Every component with its main states, plus themes and tokens |
| AI | Chat, errors, memory, search, the three connectors, agent |

`showcase-coverage.json` lists the little that is not shown, with a reason for each.

## Project structure

```
app/src/main/java/com/syzygyhub/example/
├── MainActivity.kt, SyzygyExampleApplication.kt  Entry points and theme
├── config/, crash/, di/, navigation/, storage/   Settings, crash reporting, composition root, navigation shell
├── demo/, network/, theme/                       Demo mode, JSON requests, Appearance
├── features/                                     The app: auth, home, activity, assistant, settings
└── showcase/                                     One folder per page; only shows the libraries
app/src/test/, app/src/testDebug/                 Unit tests and Compose screen tests
```

The app starts from Base: the same folders, start-up order, crash reporting and server address rules. The files listed under `sharedWithBase` in `showcase-coverage.json` are the same as in Base apart from the app's name. Nothing in `features/` uses `showcase/`, so you can delete that folder with its routes in `navigation/`, its `clearShowcase` parameter in `di/` and its line in `data_extraction_rules.xml`.

## Requirements

- Android 10 (API 29) or later on the device
- Android SDK 37.1, with an Android Studio version that supports Android Gradle Plugin 9.3
- JDK 17 or later

## Getting started

1. Clone the repository:
   ```sh
   git clone https://github.com/Syzygy-Hub/syzygy-example-android.git
   cd syzygy-example-android
   ```
2. This version needs the 3.5.7 libraries, and the project still pins 3.5.0. Until 3.5.7 is published, build against local clones of the five libraries. Set each path in the untracked `local.properties`:
   ```
   syzygy.localFoundation=/path/to/syzygy-foundation-android
   syzygy.localCore=/path/to/syzygy-core-android
   syzygy.localServices=/path/to/syzygy-services-android
   syzygy.localUi=/path/to/syzygy-ui-android
   syzygy.localAi=/path/to/syzygy-ai-android
   ```
   The libraries have the same switch for Foundation, so set `syzygy.localFoundation` in each of their `local.properties` too, or set the environment variable `SYZYGY_LOCAL_FOUNDATION` once for all.
3. Run the `app` configuration on an emulator or device, and choose **Use the demo account**.

## Connect your server

Set the addresses in `gradle.properties` or with `-P`: `app.apiBaseUrl.dev` for debug builds, `app.apiBaseUrl.prod` for release builds. Both accept `https`; debug builds also accept `http` to `localhost` or `127.0.0.1` (run `adb reverse tcp:8080 tcp:8080` to reach a server on your computer). Then turn Demo mode off. The server answers:

| Request | Answer |
|---|---|
| `POST /auth/login` with JSON `email`, `password` | `{"access_token","refresh_token","expires_in"}`; 400, 401 or 403 when refused |
| `POST /auth/refresh` with form fields `grant_type=refresh_token`, `refresh_token` | The same fields; 400 or 401 signs the user out |
| `POST /auth/logout` | Any answer; the device is signed out either way |
| `GET /me` | `{"name","email"}` |
| `GET /items?page=1&page_size=20` | `{"items":[{"id","title","created_at"}],"page","page_size","total"}`, newest first |

`/me` and `/items` get `Authorization: Bearer <access token>` over `https`. `id` is a string and `created_at` is ISO 8601, for example `2026-12-30T10:00:00Z`.

## Release

- Release builds are unsigned until you set `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` in `~/.gradle/gradle.properties` or with `-P`. Never commit them.
- R8 is on. Its rules are in `app/src/main/keepRules`.
- The app's logger writes nothing in release builds, which accept only an `https` server address.
- Demo mode is part of release builds. For a real app, remove `demo/` and the switch in Settings.

## Checks

```sh
./gradlew ktlintCheck test lint assembleDebug assembleRelease
```

The tests open every showcase entry and use its first control. The [example check](https://github.com/Syzygy-Hub/.github/tree/main/engineering/tooling/example-check) reports a public feature that is not shown and a shared file that differs from Base.

## Library compatibility

Version 3.5.7 needs the 3.5.7 libraries; its row is added when it is released. The table format is in the [example apps standard](https://github.com/Syzygy-Hub/.github/blob/main/engineering/standards/example-apps-standard.md#4-compatibility-table).

| Example release | Foundation | Core | Services | AI | UI | Status |
|---|---|---|---|---|---|---|
| 3.5.0 | 3.5.0 | 3.5.0 | 3.5.0 | 3.5.0 | 3.5.0 | Latest release |
| 3.0.0 | 3.0.0 | 3.0.0 | 3.0.0 | 3.0.0 | 3.0.0 | Earlier release |

## Versioning and release

This example versions independently of the Syzygy libraries. Releases are tagged with bare strict semver, for example `3.5.0`, with no `v` prefix. The release workflow creates a GitHub Release from the matching CHANGELOG section. Nothing is published to a registry.

## Contributing

Follow the [Syzygy contribution guide](https://github.com/Syzygy-Hub/.github/blob/main/CONTRIBUTING.md). Open a pull request against `main`.

## Security

Report security issues through the [Syzygy security policy](https://github.com/Syzygy-Hub/.github/blob/main/SECURITY.md).

## License

MIT. Copyright (c) 2026 [Ayush Kumar Sethi](https://github.com/aks5686). See [LICENSE](LICENSE).
