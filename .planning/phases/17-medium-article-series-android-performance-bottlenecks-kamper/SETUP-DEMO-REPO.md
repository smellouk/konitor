# Runbook: extract konitor-demo to its own repository

Moves `konitor-demo/` from the Konitor monorepo to `github.com/smellouk/konitor-demo`, keeping its
history. A person runs these steps; nothing here is automated.

## Before you start

- `konitor-demo/` is committed, and `git status` is clean.
- `gh auth status` shows the `smellouk` account.
- `cd konitor-demo && ./gradlew :app:assembleDebug` succeeds in the monorepo.
- The article outlines are on `main` of the Konitor repository. The README links to them there, and
  `.planning/` is ignored by git, so they have to be added with `git add -f`.
- The Konitor repository is reachable at `github.com/smellouk/konitor`, which the README links to.

**Wait for the first Konitor release if you can.** Until then, everyone who clones the demo also needs
a Konitor checkout, because there are no published artifacts to download.

## Extract and push

From the root of the monorepo:

```bash
# 1. Create a branch that contains only the history of konitor-demo/
git subtree split --prefix=konitor-demo -b konitor-demo-extracted

# 2. Create the public repository
gh repo create smellouk/konitor-demo \
  --public \
  --description "Companion demo app for the Konitor performance monitoring library" \
  --homepage "https://github.com/smellouk/konitor"

# 3. Push the extracted history as main
git push https://github.com/smellouk/konitor-demo.git konitor-demo-extracted:main

# 4. Check the result
gh repo view smellouk/konitor-demo --web
```

## Make the standalone clone build

The default `konitorPath` is `..`, which no longer points to Konitor after extraction. The build then
stops with a message that asks for the path.

```bash
gh repo clone smellouk/konitor-demo
cd konitor-demo
```

**Before a Konitor release**, clone Konitor next to it, run `npm install` in its
`demos/react-native`, and create `local.properties`:

```properties
konitorPath=../konitor
```

**After a Konitor release**:

1. Set `konitorVersion` in `gradle.properties` to the released version.
2. Change the default of `useLocalKonitor` to `"false"` in `settings.gradle.kts`.
3. If the artifacts are not on Maven Central, add their repository to `settings.gradle.kts`.
4. Update the Quick start and mode table in `README.md`.

The overlay stays unavailable in this mode until `libs/ui/kmm` applies the `konitor.publish` plugin.

In both cases, confirm the build:

```bash
./gradlew :app:assembleDebug
```

## Finish the repository

- Copy `LICENSE.txt` from the Konitor repository and commit it.
- Set the topics:

  ```bash
  gh repo edit smellouk/konitor-demo --add-topic konitor,android,performance,kotlin,kmp
  ```

- Decide what happens to `konitor-demo/` in the monorepo:
  - **A. Keep it as the source of truth (recommended while the articles are being published).** To
    sync, repeat steps 1 and 3 with a new branch name. Changes made only in the standalone repository,
    such as the license file, make that push fail; add them to the monorepo copy first.
  - **B. Delete it.** The standalone repository becomes the only copy.

## Roll back

```bash
git branch -D konitor-demo-extracted
gh repo delete smellouk/konitor-demo
```

The second command permanently deletes the GitHub repository and asks for confirmation. It needs the
`delete_repo` scope: `gh auth refresh -s delete_repo`.
