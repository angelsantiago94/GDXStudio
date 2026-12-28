#!/bin/sh
# Comprueba las dependencias de GdxStudio en el sistema actual.
# Uso: scripts/check-deps.sh
set -u
fail=0

check() {
    if [ "$1" -eq 0 ]; then echo "OK    $2"; else echo "FALTA $2"; fail=1; fi
}

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    "$JAVA_HOME/bin/java" -version >/dev/null 2>&1
    check $? "Java (JAVA_HOME=$JAVA_HOME)"
else
    java -version >/dev/null 2>&1
    check $? "Java en PATH (recomendado 25)"
fi

if [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ]; then
    echo "OK    Android SDK: $ANDROID_HOME"
elif [ -d "$HOME/Android/Sdk" ]; then
    echo "OK    Android SDK: $HOME/Android/Sdk"
else
    echo "FALTA Android SDK (ANDROID_HOME no definido ni ~/Android/Sdk)"
    fail=1
fi

[ -x ./gradlew ] && ./gradlew --version >/dev/null 2>&1
check $? "Gradle wrapper del proyecto"

exit $fail
