#!/usr/bin/env bash
set -euo pipefail

mode="${1:-}"
case "$mode" in
  swing|javafx) ;;
  *) printf 'Usage: %s {swing|javafx} [--compile-only | --check | --data-dir DIRECTORY]\n' "$0" >&2; exit 2 ;;
esac
shift

gui="$(cd -- "$(dirname -- "$0")" && pwd -P)"
project="$(cd -- "$gui/.." && pwd -P)"
output="$project/out/gui-$mode"
data="$project/.demo-data/$mode"
compile_only=false
check=false
case "${1:-}" in
  '') ;;
  --compile-only) compile_only=true; shift ;;
  --check)
    check=true
    data="$(mktemp -d "${TMPDIR:-/tmp}/bowie-$mode-check.XXXXXX")"
    shift ;;
  --data-dir)
    if [[ $# -lt 2 ]]; then printf '%s\n' 'Missing directory after --data-dir.' >&2; exit 2; fi
    data="$2"
    shift 2 ;;
  *) printf 'Unknown option: %s\n' "$1" >&2; exit 2 ;;
esac
if [[ $# -ne 0 ]]; then printf '%s\n' 'Unexpected extra arguments.' >&2; exit 2; fi

javac=javac
java=java
if [[ -n "${JAVA_HOME:-}" ]]; then
  javac="$JAVA_HOME/bin/javac"
  java="$JAVA_HOME/bin/java"
fi
mkdir -p "$output"
compile_args=(-encoding UTF-8 -d "$output")
runtime_args=(-Duser.language=en -Duser.country=US -Dbowie.source="$project/src" -Dbowie.assets="$gui/assets" -cp "$output")
entry=BowieSwing
test_entry=SwingWindowChecks
if [[ "$mode" == javafx ]]; then
  fx="${JAVAFX_LIB:-$gui/.sdk/javafx-sdk-25.0.5.1/lib}"
  if [[ ! -f "$fx/javafx.controls.jar" ]]; then
    printf '%s\n' 'JavaFX SDK missing. Set JAVAFX_LIB to the SDK lib directory. See README.txt.' >&2
    exit 1
  fi
  compile_args+=(--module-path "$fx" --add-modules javafx.controls)
  runtime_args+=(--module-path "$fx" --add-modules javafx.controls --enable-native-access=javafx.graphics)
  entry=BowieFx
  test_entry=FxWindowChecks
fi
"$javac" "${compile_args[@]}" \
  "$project"/src/*.java "$gui"/shared/*.java "$gui/$mode"/*.java

if [[ "$compile_only" == true ]]; then exit 0; fi

# Use an independent working directory because the existing file readers use relative paths.
mkdir -p "$data"
data="$(cd -- "$data" && pwd -P)"
if [[ "$data" == "$project" || "$data" == "$project/../Project_COSC113-review" || "$data" -ef "$project/../Project_COSC113-review" ]]; then
  printf '%s\n' 'Choose a separate demo data directory.' >&2
  exit 1
fi
for name in clubs students faculty memberships users club_assignments; do
  if [[ -L "$data/$name.txt" || "$data/$name.txt" -ef "$project/$name.txt" ]]; then
    printf 'Use a separate copy of %s.txt in the demo data folder.\n' "$name" >&2
    exit 1
  fi
  if [[ ! -e "$data/$name.txt" ]]; then cp "$project/$name.txt" "$data/$name.txt"; fi
done
cd -- "$data"
if [[ "$(uname -s)" == Darwin ]]; then runtime_args+=(-Xdock:name="BowieConnect $mode"); fi
if [[ "$check" == true ]]; then
  : > .bowie-check-fixture
  "$javac" "${compile_args[@]}" -cp "$output" \
    "$gui/tests/DemoCoreChecks.java" "$gui/tests/DemoDataChecks.java" "$gui/tests/$test_entry.java"
  "$java" "${runtime_args[@]}" DemoDataChecks
  "$java" "${runtime_args[@]}" DemoCoreChecks
  if [[ -n "${BOWIE_CAPTURE_DIR:-}" ]]; then
    exec "$java" "${runtime_args[@]}" "$test_entry" "$BOWIE_CAPTURE_DIR/bowie-$mode.png"
  fi
  exec "$java" "${runtime_args[@]}" "$test_entry"
fi
exec "$java" "${runtime_args[@]}" "$entry"
