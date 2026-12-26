# Sweet Dreams - Chapter 1 (Fabric, Minecraft 26.3)

## Build the jar
Easy way (no setup): upload this folder to a new GitHub repository, open the Actions tab, wait for the build, download the artifact.
On your PC: install JDK 25, then run `gradlew.bat build` (Windows) or `./gradlew build`. The jar is in `build/libs/` (use the one without "sources").

## Play
1. Install Fabric Loader for 26.3, put Fabric API and this jar in `mods`.
2. Create a NEW world: name must contain `horror`, world type Superflat. Singleplayer only.
   The mod flattens and overwrites an area around x=0 z=0. Never use a world you care about.
3. Turn Master volume up. Hold SHIFT to stay silent while hiding.

## Customise
- Sounds: replace files in `assets/horror/sounds/` with your own recordings (mono .ogg, same names). `voice_girl` plays on each of her lines.
- TV: edit `textures/font/tv.png` (24 frames of 64x32 side by side).
- Skins: `textures/entity/girl.png`, `girl_angry.png`, `devil.png`.
- Dialogue: `Story.java`.
