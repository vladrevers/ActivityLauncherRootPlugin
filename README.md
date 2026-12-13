# Activity Launcher Root Plugin

A root-based plugin for [Activity Launcher](https://github.com/butzist/ActivityLauncher) that allows launching private (non-exported) activities.

Plain Java, no dependencies and no Android permissions. The APK is only a few tens of KB.

## Requirements
- Android 5.0 (API 21) or higher.
- Root access (Magisk, KernelSU or any other `su`).
- Official Activity Launcher (Google Play, F-Droid or GitHub release). A self-built Activity Launcher will not see the plugin, see [Security](#security).

## Installation
1. Download and install the latest APK.
2. Launch a private activity from Activity Launcher using this plugin.
3. Grant root access to the plugin when your root manager asks.

The plugin has no launcher icon and no UI of its own.

## Usage
Once installed, Activity Launcher will automatically detect this plugin and offer "ActivityLauncherRootPlugin" as a launch option for private activities. Choose it when launching an activity that cannot be started normally.

### Manual Intent Usage (for developers)
The plugin handles the following intent:

#### Launch Activity
- **Action**: `activitylauncher.intent.action.LAUNCH_ACTIVITY`
- **Extras**:
    - `intent`: (String) Target intent encoded as a URI string (e.g., `intent:#Intent;component=com.android.settings/.Settings;end`) using `Intent.URI_INTENT_SCHEME`.
    - `extra_intent`: legacy name of `intent`, still accepted.

The entry points are protected by Activity Launcher's own permission (see [Security](#security)), so only Activity Launcher itself can send this intent.

## Technical Details

### Root Method
Root can start any activity regardless of its `exported` flag or required permissions, so no workarounds are needed. The plugin parses the target intent and runs:

```
su -c "am start --user current -n <component> ..."
```

The command is rebuilt from the parsed intent and supports the component, action, data, type, categories, flags and simple extras (`String`, `Int`, `Long`, `Boolean`, `Float`). The target must be an explicit component. The `su` call has a 30 second timeout, and errors reported by `am` are shown as a toast.

## Security
- The plugin declares two aliases for the same activity, one for each permission family used by Activity Launcher (Google Play and oss). Each alias requires that family's `LAUNCH_ACTIVITY` permission (`signature|knownSigner`), so only Activity Launcher can start the plugin. The plugin itself neither declares nor requests these permissions, and its signature does not matter to Activity Launcher.
- The real activity is not exported and can only be reached through the protected aliases.
- No raw string from the caller reaches the shell. Every value is wrapped in single quotes, package and class names are validated, and NUL characters are rejected. Only `am start` can be run, not arbitrary commands.