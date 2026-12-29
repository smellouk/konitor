# Contributing

## Setup

Follow the Quick start in [README.md](README.md): JDK 17, an Android SDK with API 35, a Konitor
checkout, and Node.js. Check your setup with:

```bash
./gradlew :app:assembleDebug
```

## Choosing the Konitor source

`useLocalKonitor` is `true` by default, which compiles Konitor from the checkout at `konitorPath`
(default `..`). Changes made there are picked up by the next build. Set it to `false` to use
published artifacts, which only works once Konitor has been released.

Keep the AGP and Kotlin versions in `gradle/libs.versions.toml` and the Gradle version in
`gradle/wrapper/` equal to those of Konitor. Both builds run in the same Gradle invocation.

If you add a Konitor artifact, also add its substitution in `settings.gradle.kts`.

## Adding a screen

1. Add a layout named `screen_<name>.xml` and a `<name>/<Name>Screen.kt` class.
2. Extend `ToggleLoadScreen` for a load that runs until stopped, or `BottleneckScreen` otherwise.
   Override `stopBottleneck()` to undo everything the screen started.
3. Set view references to null in `onDestroyView()`.
4. In `MainActivity`, install the module, add the listener and add the tab. Filter out `INVALID`.
5. Add a row to the Screens table in `README.md`.

A bottleneck must be safe to trigger repeatedly and must not run the app out of memory.

## Code style

- Kotlin official style, 120 columns, no wildcard imports.
- No `TODO:` or `FIXME:` comments and no `println`.
- While this project is inside the Konitor repository, `./gradlew detekt` in the repository root
  checks it too. It must report no issues.

## Commits and pull requests

Use [Conventional Commits](https://www.conventionalcommits.org/): `<type>(<scope>): <description>`.

- Types: `feat`, `fix`, `chore`, `docs`, `test`, `refactor`
- Scopes: `cpu`, `fps`, `memory`, `network`, `issues`, `jank`, `gc`, `thermal`, `ui`, `build`, `deps`
- Imperative mood, lowercase, no trailing period, no emojis

Example: `feat(memory): show native heap size`

Open pull requests against `main`. They are squash merged.
