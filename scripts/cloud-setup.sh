#!/bin/sh
# Installs a Java 17 JDK on Debian or Ubuntu cloud machines.
set -eu

if ls -d /usr/lib/jvm/java-17-openjdk-* >/dev/null 2>&1; then
    echo "Java 17 is already installed."
    exit 0
fi

SUDO=""
if [ "$(id -u)" -ne 0 ]; then
    SUDO="sudo"
fi

$SUDO apt-get update || true
$SUDO apt-get install -y openjdk-17-jdk-headless
