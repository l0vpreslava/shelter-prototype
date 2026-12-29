# Audio QA tools

Independent checks for the audio integration. These tools do not modify
production files, author audio, `art/**` or `assets/**` (except the harness
writing its own results under `tools/audio-qa/results/`).

## Media audit (read-only, AUDIO-01)

```sh
python3 tools/audio-qa/audit-media.py
```

Writes `tools/audio-qa/results/media-audit.json`: format, duration vs
`art/AUDIO-BRIEF.md`, sample peak/RMS/clipping, head/tail silence, OGG decode
errors, EBU R128 loudness/true peak, loop-boundary step, catalog coverage,
masters. It does not re-encode or normalise anything. A clean JSON is a
technical result, **not** a listening test.

## Model/backend tests (JUnit 4, Java 17)

New tests are in `core/src/test/java/org/l0vpre/shelter/QaAudio*Test.java`.
They use only the frozen contract in `design/audio/contract.md`.

When production A/B are ready, the authoritative run is Gradle:

```sh
JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
ANDROID_HOME=/home/viktoria/Android/Sdk \
GRADLE_USER_HOME=/tmp/shelter-gradle-home \
./gradlew --offline :core:test --rerun-tasks -x exportArt
```

Do not omit `-x exportArt` on this machine: it protects the user's Aseprite
graphics from being regenerated.

Fixtures in the tests (direct weapon placement, 16 weapons, reflection to
VICTORY) are labelled in comments and are not ordinary playthroughs.

## Real desktop GL + real audio harness

`DesktopAudioQa.java` starts the production `ShelterPrototype` through a real
`Lwjgl3Application` with audio **enabled**, uses the real OpenAL backend, and
prints/writes explicitly labelled fixtures:

`menu`, `Expand`, `Shop`, `combat`, `trait`, `result`, `Restart`,
`16weapons3x`, `lifecycle`.

Mandatory isolation: before `Lwjgl3Application` the harness calls
`config.setPreferencesConfig(<unique QA dir>, FileType.Absolute)`; it never
uses the player's standard preferences/records. The actual directory is
printed as `QA_PREFS ...` and `bestScore` is logged as `QA_BASELINE`/`QA_FINAL`.
It also checks that `Gdx.audio` is not a mock, reads OpenAL `noDevice` by
reflection when present, opens/plays/stops a real `Sound` probe, asks the
production `AudioManager` for `isAvailable()`, current music cue and active
voice count, and writes screenshots plus
`tools/audio-qa/results/desktop-qa.txt`. UI actions use real input callbacks:
Play, Escape pause/continue, result Restart, and the two MENU/PAUSED audio
buttons (Music x 16..156, SFX x 164..304, world y 892..944 at 960 height;
centers 86,918 and 234,918; volume 0 is the per-channel off state, there is no
separate global mute button).

Build and run only after B reports the integration ready (from `game/`):

```sh
# 1. Build the production desktop distribution once (audio assets included).
JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
GRADLE_USER_HOME=/tmp/shelter-gradle-home \
./gradlew --offline :lwjgl3:classes :lwjgl3:installDist -x exportArt

# 2. Compile the harness against the installed distribution.
mkdir -p tools/audio-qa/classes
CP="$(printf '%s:' lwjgl3/build/install/lwjgl3/lib/*.jar)"
javac -source 17 -target 17 -cp "$CP" \
  -d tools/audio-qa/classes tools/audio-qa/DesktopAudioQa.java

# 3. Run with a real display/device and a private preferences directory.
QA_HOME="/tmp/opencode/audio-qa-home-$(date +%Y%m%d%H%M%S)"
mkdir -p "$QA_HOME"
QUA_PREFS="/tmp/opencode/audio-qa-prefs-$(date +%Y%m%d%H%M%S)"
java -Duser.home="$QA_HOME" -Dshelter.qa.prefs="$QUA_PREFS" \
  -cp "lwjgl3/build/install/lwjgl3/lib/*:tools/audio-qa/classes" \
  org.l0vpre.shelter.DesktopAudioQa
```

The harness exits `0` only when the real backend/device probe and all fixtures
pass; `3` means preferences/session setup failed and `4` means a fixture/audio
assertion or device probe failed. A non-zero result is reported, not hidden;
the screenshots still prove rendering only, never sound quality.

## Standalone JAR outside the project

Must be checked from a directory that has no `assets/` and no Aseprite:

```sh
JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
GRADLE_USER_HOME=/tmp/shelter-gradle-home \
./gradlew --offline :lwjgl3:desktopJar -x exportArt

STANDALONE="/tmp/opencode/audio-standalone-$(date +%Y%m%d%H%M%S)"
mkdir -p "$STANDALONE"
cp lwjgl3/build/libs/shelter-desktop.jar "$STANDALONE/"
unzip -l "$STANDALONE/shelter-desktop.jar" \
  | grep -E 'audio/(sfx|music)/' | head

cd "$STANDALONE"
QA_HOME="$STANDALONE/home"
mkdir -p "$QA_HOME"
timeout 20s java -Duser.home="$QA_HOME" -jar shelter-desktop.jar 2>&1 | tee run.log
# expected: "audio ready"; timeout 124 means the game was still running.
```

Do not rebuild `dist/shelter-desktop.jar` without Sol's final confirmation.

## Android (compile only)

```sh
JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
ANDROID_HOME=/home/viktoria/Android/Sdk \
GRADLE_USER_HOME=/tmp/shelter-gradle-home \
./gradlew --offline :android:compileDebugJavaWithJavac -x exportArt
```

No `assemble`, no APK, no install/ADB. Report "Android compiles" separately
from "sound was heard on a device".
