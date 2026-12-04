#!/usr/bin/env bash
set -e

project_dir="$(cd -- "$(dirname -- "$0")" && pwd)"
launcher="$project_dir/lwjgl3/build/install/lwjgl3/bin/lwjgl3"

if [ ! -x "$launcher" ]; then
    echo 'Настольная сборка не найдена. Собери её один раз из папки game:' >&2
    echo 'JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew :lwjgl3:installDist' >&2
    exit 1
fi

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ] && "$JAVA_HOME/bin/java" -version 2>&1 | head -n 1 | grep -qE 'version "17([.\"]|$)'; then
    :
elif [ -x /usr/lib/jvm/java-17-openjdk/bin/java ]; then
    export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
else
    echo 'Нужна Java 17. Установи её и укажи путь в JAVA_HOME.' >&2
    exit 1
fi

art_dir="${1:-$project_dir/art/aseprite}"
art_dir="$(realpath -m -- "$art_dir")"
exec "$launcher" --dev "$art_dir"
