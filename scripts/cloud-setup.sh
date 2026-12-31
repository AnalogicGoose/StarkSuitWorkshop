#!/bin/sh
# Installs the JDKs the build needs on Debian or Ubuntu cloud machines:
# 17 compiles the mod, while ForgeGradle also uses 25 and 8 to prepare Minecraft.
set -eu

missing=""
for version in 8 17 25; do
    if ! ls /usr/lib/jvm/java-"$version"-openjdk-*/bin/javac >/dev/null 2>&1; then
        missing="$missing openjdk-$version-jdk-headless"
    fi
done

if [ -z "$missing" ]; then
    echo "Java 8, 17 and 25 are already installed."
    exit 0
fi

SUDO=""
if [ "$(id -u)" -ne 0 ]; then
    SUDO="sudo"
fi

$SUDO apt-get update || true
# $missing is a list of package names, so it is left unquoted on purpose.
$SUDO apt-get install -y $missing
