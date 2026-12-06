# OneHome

OneHome is a native, immersive Android home dashboard for tablets, developed for the Galaxy Tab A9. Its Home and Library destinations use Jetpack Compose; Android widgets are hosted through `AppWidgetHost`.

## Build and install

GitHub Actions builds the production APK (`io.onehome.launcher`) and isolated device-test APK (`io.onehome.launcher.devicetest`) on pushes and manual runs, then publishes both in the `OneHome-apks` artifact. The test package supports device checks without replacing an existing signed installation. Download the artifact from the [Actions page](https://github.com/gemsmp8/OneHome/actions), extract it, and install the intended APK. Select the production OneHome app as Android's default Home app when ready.

CI uses Java 17 and Gradle 9.9.3, compiling against API 37.2 and targeting API 35. The repository has no Gradle wrapper; CI provisions Gradle through `gradle/actions/setup-gradle`.

## Current functionality

- Full-screen Home with configurable favorite app shortcuts, six clock faces, gallery photo backgrounds, and hosted Android widgets.
- Separate Home and searchable Library destinations. Installed apps launch through Android package launch intents.
- Dedicated Settings screen for gallery access, background photo selection, clock face, favorite apps, and adding widgets.
- Existing widget host ID (`0x4F4E45`), `homeview` preferences file, preference keys, and production application ID are preserved.
- Android's widget picker, binding, configuration, updates, and removal use the platform `AppWidgetHost` flow.
- The Backdrop dependency is retained for a later visual phase; costly glass effects are not used in this foundation phase. Home Assistant and media integrations are out of scope.

The device-test artifact is a separate app installation; it does not migrate production app data or widget bindings.
