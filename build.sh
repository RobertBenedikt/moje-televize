#!/bin/bash
set -eu
B="${BUILD_TOOLS:?}"
A="${ANDROID_JAR:?}"
cd "$(dirname "$0")"
mkdir -p build
cp Main.java Apps.java Updates.java Saver.java PosterCache.java AndroidManifest.xml build/
cp -r res build/
cd build
mkdir -p obj
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -classpath "$A" -d obj Main.java Apps.java Updates.java Saver.java PosterCache.java
"$B/d8" --min-api 28 --lib "$A" obj/cz/domaci/televize/*.class
"$B/aapt" package -f -M AndroidManifest.xml -I "$A" -S res -F base.apk
"$B/aapt" add base.apk classes.dex
"$B/zipalign" -f 4 base.apk MojeTV.apk
"$B/apksigner" sign --ks ../signing.p12 --ks-pass file:../pass MojeTV.apk
"$B/apksigner" verify MojeTV.apk
