# Release guide

## Versions

Raise `versionCode` by one for every release. 1.0.1 was 2 and 2.0.0 is 3. Name the changelogs in `fastlane/metadata/android` after it, such as `3.txt`.

## Google Play

1. In AdMob, under Privacy & messaging, publish a GDPR message for the free app. Without it no consent form can appear.
2. Raise `versionCode` and `versionName` in `app/build.gradle.kts` and merge to `master`.
3. Tag that commit, for example `git tag v2.0.0 && git push origin v2.0.0`.
4. Approve the "Google Play release" run on GitHub. It uploads both apps to the internal track as drafts.
5. Roll the drafts out in Play Console. Check an update from 1.0.1, ads, and a test crash in Crashlytics before going further.

To upload one app or use another track, run the workflow by hand from the Actions tab and pick the tag.

### Secrets

In the `google-play` environment:

| Secret | Value |
|---|---|
| `GOOGLE_SERVICES_JSON` | The real `google-services.json`, covering `com.arupakaman.rutodesu` and `com.arupakaman.rutodesu.pro` |
| `PLAY_SERVICE_ACCOUNT_JSON` | Key of a Google Cloud service account with release access to both apps in Play Console |
| `KEYSTORE_BASE64` | The upload keystore, base64 encoded |
| `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | For that keystore |

In the repository: `CLAUDE_CODE_OAUTH_TOKEN`, from `claude setup-token`, for the Claude workflows. They also need the [Claude GitHub App](https://github.com/apps/claude) on this repository.

### Building by hand

Put the real `google-services.json` in `app/` and create `secure.properties` in the project root. Never commit either.

```
storeFilePath=/absolute/path/to/keystore.jks
storePassword=
keyAlias=
keyPassword=
```

Then run `./gradlew bundleAdsGPlayRelease bundleProGPlayRelease`.

### Data safety form

A starting point based on the libraries in the app. Check it against Google's current [AdMob](https://developers.google.com/admob/android/privacy/play-data-disclosure) and [Firebase](https://firebase.google.com/docs/android/play-data-disclosure) pages before submitting.

| | Free (AdMob, Crashlytics) | Pro (Crashlytics) |
|---|---|---|
| Collects or shares data | Yes | Yes |
| Approximate location (from the IP address) | Ads | No |
| App interactions | Ads | No |
| Crash logs and diagnostics | Crash reports, ads | Crash reports |
| Device or other IDs | Ads, crash reports | Crash reports |
| Encrypted in transit | Yes | Yes |
| Uses the advertising ID | Yes | No |

The root report itself stays on the phone unless the user copies or shares it.

## F-Droid

The `fDroid` flavour has no Google, Firebase or ad libraries. The store texts and images come from `fastlane/metadata/android`.

The same `v2.0.0` tag is used here. Once it exists, open a merge request in [fdroiddata](https://gitlab.com/fdroid/fdroiddata) with this as `metadata/com.arupakaman.rutodesu.yml`:

```yaml
Categories:
  - System
License: MIT
AuthorName: Arupakaman Studios
SourceCode: https://github.com/Noddy20/rutodesu
IssueTracker: https://github.com/Noddy20/rutodesu/issues

AutoName: rutodesu

RepoType: git
Repo: https://github.com/Noddy20/rutodesu.git

Builds:
  - versionName: 2.0.0
    versionCode: 3
    commit: v2.0.0
    subdir: app
    gradle:
      - fDroid
    prebuild: sed -i -e '/libs\.plugins\.google\.services/d' -e '/libs\.plugins\.firebase/d' build.gradle.kts ../build.gradle.kts

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 2.0.0
CurrentVersionCode: 3
```

F-Droid signs with its own key and shares the application id with the free Play version, so people can't update from one to the other without reinstalling.
