# riiced morphe patches

Patches that I use and like, collected in one small Morphe source.

This repository currently contains selected patches for **Chess.com** and **Blockit**. Unrelated patches from the original repositories are intentionally not included.

## Add to Morphe

[Add riiced morphe patches to Morphe](https://morphe.software/add-source?github=riiced/riiced-morphe-patches)

Or add this source manually:

```text
https://github.com/riiced/riiced-morphe-patches
```

## Included patches

- **Chess.com** — based on [riiced/Noams-Morphe-Patches](https://github.com/riiced/Noams-Morphe-Patches), including the live-game Hint patch and Game Review work.
- **Blockit** — selected from [hxreborn/morphe-patches](https://github.com/hxreborn/morphe-patches).

## Build and test

The Actions are intentionally split into two roles:

- **`dev` and `main`:** `release.yml` runs on pushes to these branches. It performs the real patch build. A `feat:` or `fix:` commit on `dev` creates a pre-release and uploads the `.mpp` file to the GitHub Release. A stable release from `main` does the same.
- **Other branches and pull requests:** `Check patches` runs only as a compilation check. It does not publish a release and does not upload an `.mpp` artifact.

This means a normal commit on a branch such as `game-review-fix` or `blockit-test` only checks whether the project compiles. To create a downloadable patch bundle, merge or push the tested changes to `dev`; to publish a stable bundle, merge `dev` into `main`.

For a local build:

```bash
./gradlew buildAndroid
```

The generated bundle is written to `patches/build/libs/`.

## Development workflow

Use `dev` for normal development. You can also work on a separate branch such as `game-review-fix` or `blockit-test`; pushing a commit there runs the check workflow only.

Use semantic commit messages:

```text
feat: add a patch
fix: repair Game Review
chore: update documentation
```

When `dev` is ready, merge it into `main` for a stable release. Do not manually edit generated release files such as `patches-list.json`, `patches-bundle.json`, `PATCHES.md`, or `CHANGELOG.md`.

<!-- PATCHES_START -->

The patch list is generated automatically after the first release.

<!-- PATCHES_END -->

## Attribution and license

This project is licensed under [GPL-3.0](LICENSE). Chess.com sources are based on Noam's work in [riiced/Noams-Morphe-Patches](https://github.com/riiced/Noams-Morphe-Patches), and Blockit sources are based on work in [hxreborn/morphe-patches](https://github.com/hxreborn/morphe-patches). Original notices and license files are retained.

This is an independent third-party patch source and is not affiliated with Morphe, Chess.com, Blockit, or the upstream authors.
