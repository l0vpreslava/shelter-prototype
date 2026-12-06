#!/usr/bin/env bash
set -e

project_dir="$(cd -- "$(dirname -- "$0")" && pwd)"
art_dir="${1:-$HOME/Documents/Salvation Breakers Assets/aseprite}"

if [ ! -d "$art_dir" ]; then
    echo 'Не найдена общая папка рисунков. Укажи её первым аргументом.' >&2
    exit 1
fi

exec "$project_dir/run-dev.sh" "$art_dir"
