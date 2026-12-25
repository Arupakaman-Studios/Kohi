# Kohi

<img alt="Logo" src="assets/app_logo.png" width="120" />

Keep your screen/display awake (on) as long as you want with just one click.
Instead of messing around in the settings, directly toggle the screen on service from the quick settings tile.

-------------------------------------------------
Kohi – Features
-------------------------------------------------

- Keep display always on
- Direct toggle via quick settings (add Kohi by editing the quick settings menu)
- Quick toggle shortcut via home screen
- Automatic shutdown on low battery
- Disable when device is locked
- Auto start service after device start up

Kohi is available on the Google Play Store.  
<a href="https://play.google.com/store/apps/details?id=com.arupakaman.kohi">
    <img alt="Get it on Google Play"
        height="80"
        src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" />
</a>


<div style="display:flex;">
<img alt="App image" src="assets/02.png" width="30%">
<img alt="App image" src="assets/04.png" width="30%">
<img alt="App image" src="assets/06.png" width="30%">
</div>

## Building

Needs JDK 17 or newer and Android SDK 37.2.

| Flavour | What it is | Command |
| --- | --- | --- |
| `noGPlay` | F-Droid version, no Google libraries | `./gradlew assembleNoGPlayDebug` |
| `withGPlay` | Kohi on Google Play, with ads | `./gradlew assembleWithGPlayDebug` |
| `proGPlay` | Kohi Pro on Google Play | `./gradlew assembleProGPlayDebug` |

The Google Play flavours need your own Firebase config in `app/google-services.json`.

Release builds are signed only if `secure.properties` exists in the project root, with `storeFilePathFree`,
`storeFilePathPro`, `storePassword`, `keyAlias` and `keyPassword`.

Tests: `./gradlew testNoGPlayDebugUnitTest`, and `./gradlew connectedNoGPlayDebugAndroidTest` with a device attached.

## Releasing to Google Play

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts` and merge to `main`.
2. On GitHub, open Actions > Google Play release > Run workflow, and choose the app and track.

It uploads a draft to the internal track unless you choose otherwise. It needs these secrets in the `google-play`
environment (Settings > Environments):

| Secret | Value |
| --- | --- |
| `GOOGLE_SERVICES_JSON` | Contents of `app/google-services.json` |
| `KEYSTORE_FREE_BASE64`, `KEYSTORE_PRO_BASE64` | Each keystore, from `base64 -i <file>` |
| `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | Same values as in `secure.properties` |
| `PLAY_SERVICE_ACCOUNT_JSON` | Key of a Google Cloud service account with release access in Play Console |

We hope this app serves you well.

Kohi is developed by Arupakaman Studios.
Arupakaman Studios is a group of independent developers working on various applications and services.

You can send us your feedback and app suggestions via email.

## Contact Us

Contact us at: arupakamanstudios[AT]gmail[DOT]com

## Licensing

Kohi is licensed under the [MIT License.](LICENSE)