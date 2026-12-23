# Repository release scope

This repository contains the Java/libGDX game modules, runtime assets, build files, service code, and project documentation needed to rebuild the game.

## Included in the GitHub upload

- `core/`, `desktop/`, `android/`, `ios/`, `services/`, and `SPD-classes/`
- Runtime assets under `core/src/main/assets/`
- Approved source art and packaged assets under `art/` and `artpack/`
- Build scripts, Gradle wrapper files, localization, and necessary project documentation

## Kept out of the upload

- Build outputs such as `build/`, `.gradle/`, APKs, and local distribution files
- Browser profiles, downloaded caches, generated previews, and local audit workspaces
- Private telemetry data and local environment files
- Personal work logs and temporary verification output

The ignore rules cover the local cache directories discovered during this cleanup. Existing tracked files remain unchanged by those rules.

## Verification

Core compilation passed with the repository's JDK 21 runtime.

```text
gradlew.bat --no-daemon :core:compileJava
```

The build emitted four existing varargs warnings in `HeroSprite.java` and `SurfaceScene.java`. No compilation errors were reported.

The current worktree also contains pre-existing feature edits and a large set of encyclopedia-material deletions. Those changes are kept visible for review and are not silently restored or removed by this cleanup.
