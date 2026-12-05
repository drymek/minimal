# Minimal — agent instructions

- All text in this repository is English: code, comments, docs, commit messages, workflow files. User-facing app strings live in `res/values/strings.xml` (English) with translations in `res/values-pl/strings.xml`; never hardcode UI text.
- Never add `Co-Authored-By: Claude …` or any AI attribution to commits or PRs. The `.githooks/commit-msg` hook strips it; enable hooks with `git config core.hooksPath .githooks`.
- Screenshots in `docs/screenshots` are generated: `./gradlew recordRoborazziDebug`. They must use only fake data (`FakeLauncher`).
- Releases: push a `vX.Y.Z` tag; GitHub Actions builds and signs the APK.
