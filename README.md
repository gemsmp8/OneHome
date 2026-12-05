# OneHome

OneHome is a native Android home launcher for tablets, developed for the Galaxy Tab A9. The home screen uses Jetpack Compose and [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) for GPU rendered blur and lens refraction over a detailed, locally generated wallpaper. The app library queries installed launcher activities and opens the selected app.

## Build

GitHub Actions builds the debug APK on pushes and manual workflow runs. Download the `OneHome-debug` artifact from the [Actions page](https://github.com/gemsmp8/OneHome/actions), extract the APK and install it. Then choose OneHome in Android's default Home app settings.

The project compiles against Android API 37.2, targets API 35, and uses Java 17 in CI. It has no Gradle wrapper; CI installs Gradle 9.9.3 through `gradle/actions/setup-gradle`.

## Liquid Glass attribution

OneHome uses [`io.github.kyant0:backdrop:2.0.2`](https://github.com/Kyant0/AndroidLiquidGlass), licensed under Apache License 2.0. Copyright 2025 Kyant. The library supplies Compose backdrop capture, blur, vibrancy, lens refraction and highlight effects. See the upstream [license](https://github.com/Kyant0/AndroidLiquidGlass/blob/kmp/LICENSE).

## Current scope

- Landscape and portrait app grid with individual launcher icons.
- Clock and a home page with quick access to the first four apps.
- Draggable spring-animated liquid-glass dock with depth refraction, chromatic aberration, press response and animated Home/Library transitions.
- No device testing has been recorded yet.

