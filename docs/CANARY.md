# Canary CL builds

`.github/workflows/canary.yml` builds an installable APK for every push to
`main`, so issue/PR replies can point at a current build instead of waiting for
the next release. It can also be started manually from
<https://github.com/0sour/bili-duo/actions/workflows/canary.yml>.

## Required repository secrets

Add these under **Settings → Secrets and variables → Actions → New repository
secret**. Never commit the keystore or its passwords.

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 of `keystore/bili-duo-release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | `storePassword` from `keystore.properties` |
| `ANDROID_KEY_ALIAS` | `keyAlias` from `keystore.properties` |
| `ANDROID_KEY_PASSWORD` | `keyPassword` from `keystore.properties` |

PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("keystore\bili-duo-release.jks"))
```

Git Bash / Linux:

```bash
base64 -w0 keystore/bili-duo-release.jks
```

## Behavior

- Runs on every push to `main` and on `workflow_dispatch`.
- For a fix branch that is not merged yet, use **Run workflow** and pick that
  branch. The artifact is built from the selected ref, so reporters can test a
  fix without waiting for a merge or release.
- Runs `testDebugUnitTest assembleRelease` before uploading.
- Uses the release keystore, so the APK can overlay-install the released app
  and keeps login/settings/downloads.
- `versionName` is `0.2.0-canary.<short-sha>`; `versionCode` stays at the
  current repository value. A later RC with a bumped versionCode can install
  over a canary build.
- The APK is uploaded as artifact `bili-duo-canary-<full-sha>` and kept for
  90 days. GitHub login is required to download artifacts.

## Replying to issues / PRs

Link the workflow page (latest runs) rather than one expiring artifact:

<https://github.com/0sour/bili-duo/actions/workflows/canary.yml>

Ask the reporter to download the artifact, unzip it, and install
`app-release.apk`. The package is signed with the release key, so it replaces
the store/GitHub build in place.
