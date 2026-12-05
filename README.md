# OneHome

OneHome is a native Android home launcher for tablets, developed for the Galaxy Tab A9. The immersive HomeView-style screen is built with Jetpack Compose, uses a permission-backed gallery photo as its background when enabled, and launches installed apps and Android widgets.

## Build

GitHub Actions builds the debug APK on pushes and manual workflow runs. Download the `OneHome-debug` artifact from the [Actions page](https://github.com/gemsmp8/OneHome/actions), extract the APK and install it. Then choose OneHome in Android's default Home app settings.

The project compiles against Android API 37.2, targets API 35, and uses Java 17 in CI. It has no Gradle wrapper; CI installs Gradle 9.9.3 through `gradle/actions/setup-gradle`.

## Liquid Glass attribution

OneHome uses [`io.github.kyant0:backdrop:2.0.2`](https://github.com/Kyant0/AndroidLiquidGlass), licensed under Apache License 2.0. Copyright 2025 Kyant. The library supplies Compose backdrop capture, blur, vibrancy, lens refraction and highlight effects. See the upstream [license](https://github.com/Kyant0/AndroidLiquidGlass/blob/kmp/LICENSE).

## Current scope

- Immersive full-screen HomeView launcher with transient system bars available by edge swipe.
- Gallery photo backgrounds, with first-run media permission, Android 14 selected-photo access, and Settings controls to disable or cycle photos.
- Swipe-up shelf showing up to eight user-selected apps; the full launcher app grid remains one tap away.
- Six clock faces with animated transitions; tap the clock or change its style in Settings.
- Android AppWidgetHost support: add widgets through the system picker, complete bind/configuration flows, and remove widgets from Home.
- The Backdrop dependency remains available for the later liquid-glass visual pass; the current feature pass focuses on launcher behavior.
- GitHub Actions builds the APK. No on-device behavior or performance testing has been recorded yet.
