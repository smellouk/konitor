# Publishing

Merging the release pull request publishes everything. Before the first release, do the [one-time setup](#one-time-setup).

All packages have the same version and are released together, from one tag such as `konitor-v1.0.0`.

| Package | Where |
|---|---|
| Kotlin libraries, `io.github.smellouk.konitor:*` | Maven Central, GitHub Packages |
| `Konitor` for iOS (XCFramework) | Swift Package Manager, GitHub release |
| `react-native-konitor` | npm |
| `konitor_flutter` | pub.dev |

The version is `VERSION_NAME` in `gradle.properties`. npm and pub.dev need it in their own files too, so Release Please changes those in the same commit, and `.github/scripts/check-versions.sh` fails the checks and every publish job when one of them differs.

The only package with a version code is the iOS framework. Its build number is calculated from the version: `1.2.3` becomes `10203`. Android libraries, npm, and pub.dev have no version code.

## How a release works

1. Commits land on `main`. `feat` and `fix` commits cause a release; `chore`, `docs`, `test`, and `refactor` do not.
2. [Release Please](https://github.com/googleapis/release-please) keeps a release pull request open with the next version and the changelog. Do not edit versions by hand.
3. Merging that pull request creates the tag and the GitHub release, then publishes in this order: Maven Central and the Swift package first, npm and pub.dev after them.

A `feat` or `fix` in any package releases all of them, also those that did not change. Commits that only touch the demos do not cause a release.

### The Swift package

Swift Package Manager reads versions from plain tags such as `1.0.0`, and `Package.swift` must contain the checksum of the finished XCFramework zip. The "Publish Swift package" workflow therefore builds the zip, attaches it to the release `konitor-v1.0.0`, and only then creates the tag `1.0.0`, on an extra commit that adds `Package.swift`. That file is not on `main`. Never create, move, or delete a plain version tag by hand.

### The Konitor version inside the React Native and Flutter packages

Both packages contain a thin bridge. On Android, an app downloads the Konitor libraries from Maven Central when it is built. For iOS, the XCFramework is inside the package: the publish workflow downloads it from the GitHub release with `.github/scripts/fetch-xcframework.sh`. Both platforms use the version in the package's `android/build.gradle`, on the line marked `x-release-please-version`. It is the version of the release itself.

## One-time setup

Do these steps before merging the first release pull request. A published version can never be replaced.

### 1. GitHub

- Make `main` the default branch (Settings > General). GitHub only starts manual workflows that exist on the default branch, and the pub.dev step needs that.
- Allow Actions to create pull requests (Settings > Actions > General).
- Optional: add the secret `RELEASE_PLEASE_TOKEN`, a personal access token with write access to contents, issues, and pull requests. Without it, the checks do not run on the release pull request.

Add the secrets below under Settings > Secrets and variables > Actions.

### 2. Maven Central

1. Sign in to [central.sonatype.com](https://central.sonatype.com) and choose GitHub, as the user `smellouk`. That verifies the namespace `io.github.smellouk` automatically, and `io.github.smellouk.konitor` belongs to it. Check that it is listed under Namespaces.
2. Generate a user token. Save it as `SONATYPE_USERNAME` and `SONATYPE_PASSWORD`.
3. Create a GPG key and publish its public half:

   ```bash
   gpg --full-generate-key
   gpg --list-secret-keys --keyid-format short
   gpg --keyserver keyserver.ubuntu.com --send-keys <key id>
   gpg --armor --export-secret-keys <key id>
   ```

4. Save the output of the last command as `SIGNING_KEY`, the 8-character key ID as `SIGNING_KEY_ID`, and the passphrase as `SIGNING_PASSWORD`.

### 3. npm

Create a granular access token on [npmjs.com](https://www.npmjs.com) that may publish packages and bypass two-factor authentication. Save it as `NPM_TOKEN`. These tokens expire, so note the date.

### 4. pub.dev

pub.dev accepts automated uploads only for a package that already exists, so the first version is uploaded by hand:

1. Merge the release pull request. The "Publish Flutter" workflow fails this first time.
2. When the Kotlin and Swift package jobs have finished, upload from the tag:

   ```bash
   git fetch --tags && git switch --detach konitor-v1.0.0
   .github/scripts/stage-flutter-package.sh /tmp/konitor_flutter
   cd /tmp/konitor_flutter && flutter pub publish
   ```

3. On the package's Admin page, enable publishing from GitHub Actions: repository `smellouk/konitor`, tag pattern `konitor-v{{version}}`, and turn on publishing from `workflow_dispatch` events.

Later versions need no secret and no manual step.

## Check a package before releasing

None of these commands upload anything.

```bash
# Kotlin: publishes to build/maven, then checks that all Konitor dependencies resolve (macOS)
./gradlew publishAllPublicationsToLocalMavenRepository --no-configuration-cache
.github/scripts/check-maven-packages.sh build/maven

# iOS: packages the XCFramework, then builds an app with the Swift package (macOS)
./gradlew :libs:apple-sdk:assembleKonitorReleaseXCFramework --no-configuration-cache
.github/scripts/package-xcframework.sh "$(sed -n 's/^VERSION_NAME=//p' gradle.properties)" /tmp/konitor_apple
.github/scripts/check-swift-package.sh /tmp/konitor_apple

# React Native: lists the files that would be uploaded
(cd libs/ui/rn && npm pack --dry-run)

# Flutter: validates the staged package
.github/scripts/stage-flutter-package.sh /tmp/konitor_flutter --without-framework
(cd /tmp/konitor_flutter && flutter pub publish --dry-run)
```

The Flutter check warns that the changelog does not mention the version until Release Please adds the entry. You can ignore that warning.

Before the first release there is no XCFramework to download, so the React Native and Flutter checks run without it. The checks on each pull request run all of these.

## When something fails

- **A secret is missing.** The job stops before it builds and names the secret. Add it, then choose "Re-run failed jobs".
- **One publish job failed.** Choose "Re-run failed jobs" on the Release Please run. Jobs that succeeded are not repeated.
- **Run one workflow again.** Start "Publish Kotlin", "Publish Swift package", or "Publish npm" from the Actions tab and enter the tag. For "Publish Flutter", select the tag in the branch menu.
- **"The Swift package is already published".** The tag `1.0.0` exists, so that release is complete. Building it again would change the checksum and break it for its users.
- **A version is broken.** It cannot be replaced. Merge a fix and release the next version.
