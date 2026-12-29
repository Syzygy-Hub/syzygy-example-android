[![Android](https://img.shields.io/badge/Android-Kotlin-7F77DD?style=flat)](https://developer.android.com/) [![Kotlin](https://img.shields.io/badge/Kotlin-2.2-1D9E75?logo=kotlin&logoColor=white&style=flat)](https://kotlinlang.org) [![CI](https://img.shields.io/github/actions/workflow/status/Syzygy-Hub/syzygy-example-android/ci.yml?label=ci&style=flat)](https://github.com/Syzygy-Hub/syzygy-example-android/actions/workflows/ci.yml) [![Version](https://img.shields.io/badge/version-3.5.7-D85A30?style=flat)](https://github.com/Syzygy-Hub/syzygy-example-android/releases) [![License](https://img.shields.io/badge/License-MIT-green?style=flat)](LICENSE)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-dark-1200.png">
  <img src="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-light-1200.png" alt="Syzygy" width="600">
</picture>

# syzygy-example-android

An Android example app (Kotlin, Jetpack Compose): a full app grown from the [syzygy-base-android](https://github.com/Syzygy-Hub/syzygy-base-android) skeleton, with sign-in, Home, Activity, an AI Assistant and Settings, plus a **Showcase** of the Syzygy libraries.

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

Open the project in Android Studio and run the `debug` variant. This version needs the 3.5.7 libraries. Until they are released, build against local checkouts with the switches in `settings.gradle.kts`.

## Demo mode

Demo mode is on when the app first starts, in debug and release builds. A **Demo** badge shows above every screen. An in-app backend (`demo/DemoBackend.kt`) answers every request, whatever server address is set, so nothing leaves the device. On "Sign in", choose **Use the demo account** (`demo@syzygy.dev` / `demo1234`; demo values, not secrets).

Turn it off in **Settings**. That signs the demo user out, clears the demo data and builds the app's dependencies again for your server. A real session is stored apart: it is kept while Demo mode is on and comes back when you turn it off. With Demo mode off and no server address, "Sign in" says "API base URL not configured".

## Assistant and AI Settings

**Assistant** is a streaming chat. Ask for "dark mode" and it changes the app's appearance through a tool call. It starts with a demo assistant that needs no key or network.

**Settings** > **AI Settings** connects a real service: an OpenAI-style one, Claude, or your own (`features/assistant/data/CustomService.kt` is the template to copy). While Demo mode is on, or without a key, the demo assistant is used. Keys are kept in secure storage only, left out of backups, and never shown again. A key stored on a device can be extracted, so a production app should call its own server.

## Showcase

**Home** > **Showcase** opens one page per library, and **Together**, which combines them. Everything runs inside the app and needs no API key.

## Pointing at your server

Set the URLs in `gradle.properties` (or pass them with `-P`). Release builds accept `https` only; debug builds also accept `http`. The access token is only ever sent over `https`.

```
app.apiBaseUrl.dev=https://dev.api.your-domain.com
app.apiBaseUrl.prod=https://api.your-domain.com
```

`dev` is used by `debug`, `prod` by `release`. Turn Demo mode off to use them. The app sends:

| Request | Answer |
|---|---|
| `POST /auth/login` with JSON `email` and `password` | `{"access_token","refresh_token","expires_in"}`; 400, 401 or 403 for wrong details |
| `POST /auth/refresh`, form encoded `grant_type=refresh_token&refresh_token=...` | The same as login; 400 or 401 signs the user out |
| `POST /auth/logout` | Any answer; the app has already signed out on the device |
| `GET /me` | `{"name","email"}` |
| `GET /items?page=1&page_size=20`, newest first | `{"items":[{"id","title","created_at"}],"page","page_size","total"}`; `id` is a string, `created_at` is ISO 8601 in UTC |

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
