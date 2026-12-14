# Morphe patches: Hill Climb Racing and Blockit

This repository contains only two patch families:

## Hill Climb Racing 1.75.0

Target package: `com.fingersoft.hillclimb`.

The mod is controlled by holding the **About** row inside Settings for about 0.5–1 second. With the switch off, the game keeps its normal ad and purchase behavior. With the switch on, ad removal, instant rewarded-video rewards, and the free-store behavior are enabled. The patch does not create a persistent fake ad-free purchase.

## Blockit 2.2.9

Target package: `com.hypenet.focused`.

The imported Blockit patches provide free parachute packs and premium unlock support, including the Blockit-only PairIP bypass and extension module.

## Build

GitHub Actions builds the patch bundle on every push and pull request. The workflow uses the current official Morphe patch plugin and uploads the generated `.mpp` file as an artifact.

```bash
./gradlew :patches:buildAndroid --no-daemon
```

The repository intentionally contains no unrelated patch families from the source repositories.
