[![Android](https://img.shields.io/badge/Android-Kotlin-7F77DD?style=flat)](https://developer.android.com/) [![Kotlin](https://img.shields.io/badge/Kotlin-2.2-1D9E75?logo=kotlin&logoColor=white&style=flat)](https://kotlinlang.org) [![CI](https://img.shields.io/github/actions/workflow/status/Syzygy-Hub/syzygy-example-android/ci.yml?label=ci&style=flat)](https://github.com/Syzygy-Hub/syzygy-example-android/actions/workflows/ci.yml) [![Version](https://img.shields.io/badge/version-3.5.0-D85A30?style=flat)](https://github.com/Syzygy-Hub/syzygy-example-android/releases) [![License](https://img.shields.io/badge/License-MIT-green?style=flat)](LICENSE)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-dark-1200.png">
  <img src="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-light-1200.png" alt="Syzygy" width="600">
</picture>

# syzygy-example-android

An Android example app (Kotlin, Jetpack Compose): the [syzygy-base-android](https://github.com/Syzygy-Hub/syzygy-base-android) 3.5.0 app, with the same login, session handling, navigation and theming, plus a **Features** screen that shows the Syzygy libraries at work.

> This is an example application. It is **not published** to any package registry. Its only release artefact is a GitHub Release.

## Requirements

- Android 10 (API 29) or later on the device
- Android SDK 37.1 to build, with an Android Studio version that supports Android Gradle Plugin 9.3
- JDK 17 or later

## How to run

```sh
git clone https://github.com/Syzygy-Hub/syzygy-example-android.git
cd syzygy-example-android
./gradlew ktlintCheck test assembleDebug
```

Open the project in Android Studio and run the `debug` variant. JitPack resolves the Syzygy libraries at 3.5.0.

## Demo login

With no API base URL, the debug app is in **demo mode** (the login screen says so): sign in with `demo@syzygy.dev` / `demo1234`. These are demo values, not secrets. The demo backend is compiled into debug builds only. A release build with no base URL refuses login with "API base URL not configured", so use the debug variant to try the app.

## Features screen

Sign in, then choose **Features**. Everything runs inside the app: it works offline and needs no API key.

| Card | What it does | Library APIs |
|---|---|---|
| Networking | A request that succeeds, one the server fails, and a retry | Services `OkHttpNetworkClient`, `NetworkError` |
| Token refresh | Expires the access token, sends 5 requests at once and counts the refreshes | Services `JWTAuthProvider`, `AuthenticatedNetworkClient` |
| Events | Publishes an event and shows what the subscriber received | Core `EventBus` |
| State | A counter driven by a state store | Core `StateStore` |
| Streaming | A reply that arrives word by word, with Cancel | AI `OpenAICompatibleProvider`, `HttpTransport` |
| Theme | System, light, dark and a custom teal light and dark theme | UI `SyzygyThemeProvider` |

The in-app server is an OkHttp interceptor (`features/features/data/DemoServer.kt`), and the chat stream comes from `DemoChatTransport.kt`. The token refresh demo keeps its own tokens in memory, so it never touches your sign-in. The theme choice lasts until the app process ends.

## Pointing at your server

Set the URLs in `gradle.properties` (or pass them with `-P`). They must be `https`.

```
app.apiBaseUrl.dev=https://dev.api.your-domain.com
app.apiBaseUrl.prod=https://api.your-domain.com
```

`dev` is used by `debug`, `prod` by `release`. The requests the app sends are described in the [Base README](https://github.com/Syzygy-Hub/syzygy-base-android#pointing-at-your-server).

## Release builds

- R8 is on. Rules are in `app/src/main/keepRules`.
- Release builds are unsigned until you set `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` in `~/.gradle/gradle.properties` or with `-P`. Never commit them.

## Library compatibility

| Example release | Foundation | Core | Services | AI | UI | Status |
|---|---|---|---|---|---|---|
| 3.5.0 | 3.5.0 | 3.5.0 | 3.5.0 | 3.5.0 | 3.5.0 | Current |
| 3.0.0 | 3.0.0 | 3.0.0 | 3.0.0 | 3.0.0 | 3.0.0 | Previous release |

## Versioning and release

This example versions independently of the Syzygy libraries. Releases are tagged with bare strict semver, for example `3.5.0`, with no `v` prefix. The release workflow creates a GitHub Release from the matching CHANGELOG section. Nothing is published to a registry.

## Contributing

Follow the [Syzygy contribution guide](https://github.com/Syzygy-Hub/.github/blob/main/CONTRIBUTING.md). Open a pull request against `main`.

## Security

Report security issues through the [Syzygy security policy](https://github.com/Syzygy-Hub/.github/blob/main/SECURITY.md).

## License

MIT © [Ayush Kumar Sethi](https://github.com/aks5686). See [LICENSE](LICENSE).
