#!/bin/bash
# Runs ./gradlew for one Minecraft version: mc-gradle.sh <minecraft version> <gradle arguments...>
# Minecraft 26.4 needs a newer Loom than the other versions (26.4's LWJGL version "3.4.3-mojang-2.15.0" breaks
# older Loom; fixed in Loom 1.19.7), and that Loom needs Gradle 9.8. For 26.4 the Gradle wrapper is switched to
# gradle_version_mc26_4 and Loom to loom_version_mc26_4 (both in gradle.properties) for this one run, then the
# wrapper file is put back. Run from the folder that has gradlew and gradle.properties.
set -euo pipefail
mc="$1"; shift
prop() { grep "^$1=" gradle.properties | cut -d= -f2; }
if [ "$mc" = "26.4" ]; then
  wrapper=gradle/wrapper/gradle-wrapper.properties
  cp "$wrapper" "$wrapper.keep"
  trap 'mv "$wrapper.keep" "$wrapper"' EXIT
  sed -i "s/gradle-[0-9.]*-bin\.zip/gradle-$(prop gradle_version_mc26_4)-bin.zip/" "$wrapper"
  ./gradlew "$@" -Ploom_version="$(prop loom_version_mc26_4)"
else
  ./gradlew "$@"
fi
