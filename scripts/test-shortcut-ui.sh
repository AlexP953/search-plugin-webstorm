#!/usr/bin/env bash
set -euo pipefail

if [[ $# != 2 || -z ${JAVA_HOME:-} || -z ${DISPLAY:-} ]]; then
    echo "Usage with JDK 25 (JAVA_HOME) and an X11 display (DISPLAY): $0 WEBSTORM_HOME PLUGIN_ZIP" >&2
    exit 2
fi

webstorm=$(realpath "$1")
plugin=$(realpath "$2")
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
if [[ ! -x "$webstorm/bin/webstorm.sh" || ! -f "$plugin" ||
      $(cat "$webstorm/build.txt") != WS-262.12573.63 ]]; then
    echo "Expected WebStorm build WS-262.12573.63 and a built plugin ZIP." >&2
    exit 2
fi

work=$(mktemp -d)
ide_pid=
cleanup() {
    if [[ -n "$ide_pid" ]]; then
        kill "$ide_pid" 2>/dev/null || true
        wait "$ide_pid" 2>/dev/null || true
    fi
    find "$work" -depth -delete
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

mkdir -p "$work/classes" "$work/config" "$work/plugins" "$work/project/one" "$work/project/two"
touch "$work/config/idea.config.imported"
printf '%s\n' com.intellij.platform.daemon > "$work/config/disabled_plugins.txt"
if [[ -n ${WEBSTORM_TEST_LICENSE:-} ]]; then
    install -m 600 "$WEBSTORM_TEST_LICENSE" "$work/config/webstorm.key"
fi
printf 'A.B first\naxb\na.b last\n' > "$work/project/one/search.txt"
printf 'a.b other\n' > "$work/project/two/search.txt"

"$JAVA_HOME/bin/javac" -proc:none -classpath "$webstorm/lib/*" -d "$work/classes" "$script_dir/ShortcutUiTest.java"
printf 'Premain-Class: ShortcutUiTest\n' > "$work/manifest"
"$JAVA_HOME/bin/jar" --create --file "$work/test.jar" --manifest "$work/manifest" -C "$work/classes" .
(cd "$work/plugins" && "$JAVA_HOME/bin/jar" --extract --file "$plugin")

cat > "$work/idea.properties" <<EOF
idea.config.path=$work/config
idea.system.path=$work/system
idea.plugins.path=$work/plugins
idea.log.path=$work/log
idea.initially.ask.config=false
EOF
printf '%s\n' '-Dawt.toolkit.name=XToolkit' '-Duser.language=en' '-Duser.country=US' \
    '-Dide.experimental.ui.onboarding=false' "-javaagent:$work/test.jar=$work/project" > "$work/vmoptions"
WEBIDE_PROPERTIES="$work/idea.properties" WEBIDE_VM_OPTIONS="$work/vmoptions" \
    timeout --kill-after=10s 130s "$webstorm/bin/webstorm.sh" "$work/project" > "$work/ide.log" 2>&1 &
ide_pid=$!

deadline=$((SECONDS + 120))
while [[ ! -s "$work/result" && $SECONDS -lt $deadline ]] && kill -0 "$ide_pid" 2>/dev/null; do
    sleep 1
done
if [[ -f "$work/result" ]]; then
    cat "$work/result"
    if ! grep -qx PASS "$work/result"; then
        tail -40 "$work/log/idea.log" >&2
        exit 1
    fi
else
    echo "WebStorm exited or timed out before reporting a test result." >&2
    tail -40 "$work/ide.log" >&2
    exit 1
fi
