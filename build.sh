#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR to the Android SDK android.jar}"
mkdir -p res/drawable-nodpi
unzip -p ../Cities-Fix.apk res/drawable-nodpi-v4/icon.png > res/drawable-nodpi/icon.png
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
aapt2 compile --dir res -o "$tmp/res.zip"
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -o shell.apk "$tmp/res.zip"
javac --release 8 -classpath "$ANDROID_JAR" -d "$tmp" ImportActivity.java Pack.java
mkdir -p dex
d8 --min-api 29 --lib "$ANDROID_JAR" --output dex "$tmp"/org/nx2a/*/*.class
