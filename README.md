# Activity Launcher Root Plugin

A plugin for [Activity Launcher](https://github.com/butzist/ActivityLauncher) that launches private
(non-exported) activities through root (`su -c "am start ..."`) instead of Shizuku.

Plain Java, no dependencies, no permissions. The APK is only a few tens of KB.

## Requirements

- Root (Magisk, KernelSU or any other `su`).
- Official Activity Launcher (Google Play, F-Droid or GitHub release). A self-built launcher will not
  see the plugin, see "Security" below.

## Build

### GitHub Actions (manual run only)

1. Push this project to a GitHub repository (the project root is the repository root).
2. Open the Actions tab, pick "Build APK" and press "Run workflow".
3. Download the `root-launcher-apk` artifact from the finished run.

The workflow builds the full release variant (R8 minified) and signs it with a throwaway key that is
generated on every run and discarded afterwards. Re-sign the APK with your own key before installing:

    apksigner sign --ks my.jks --ks-key-alias plugin --out root-launcher-signed.apk app-release.apk
    apksigner verify --print-certs root-launcher-signed.apk

`apksigner` replaces the existing signature and keeps the zip alignment. Use the same key for every
update. The plugin signature does not matter to Activity Launcher.

### Locally

    gradle wrapper
    ./gradlew assembleRelease

Without `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` in the environment the
release APK is unsigned and has to be signed with `apksigner`.

## Usage

Install the APK and grant root access when your su manager asks. In Activity Launcher choose
"ActivityLauncherRootPlugin" when launching a private activity.

## Protocol

- Action: `activitylauncher.intent.action.LAUNCH_ACTIVITY`
- Extra `intent` (String): target intent as a URI (`Intent.URI_INTENT_SCHEME`).
  The legacy name `extra_intent` is also accepted.

## Security

- The manifest has two aliases for the same activity, one per permission family used by Activity
  Launcher (Play and oss). Each alias requires that family's `LAUNCH_ACTIVITY` permission, which is
  `signature|knownSigner`: only the real Activity Launcher holds it, so other apps cannot start the
  plugin. The plugin itself neither declares nor requests these permissions.
- The real activity is not exported, so it can only be reached through the protected aliases.
- No raw string from the caller reaches the shell. The command is rebuilt from the parsed intent
  (component, action, data, type, categories, flags, simple extras). Every value is wrapped in single
  quotes, package and class names are checked with a regex, and NUL characters are rejected.
- The `su` call has a 30 second timeout.
