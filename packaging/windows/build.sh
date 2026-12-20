#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
for tool in mvn jar curl sha256sum python3 magick makensis; do
    command -v "$tool" >/dev/null || { echo "Required tool missing: $tool" >&2; exit 1; }
done

stage="$PWD/target/windows"
archive="$PWD/target/zulu21.54.201-ca-jre21.0.13.1-win_x64.zip"
sha256=888995f738298e22c34c3e4bf72230573360e4b63a19455ec76c0bf59235a972
mkdir -p target
if [[ ! -f "$archive" ]]; then
    curl -fLSs --retry 3 "https://cdn.azul.com/zulu/bin/${archive##*/}" -o "$archive.part"
    mv "$archive.part" "$archive"
fi
echo "$sha256  $archive" | sha256sum -c -

rm -rf "$stage" target/classes target/test-classes
mkdir -p "$stage/lib"
mvn -o -B -Djava.awt.headless=true test dependency:copy-dependencies -DincludeScope=runtime \
    -DexcludeClassifiers=linux-x86_64,macosx-x86_64,macosx-arm64 \
    -DexcludeArtifactIds=mysql-connector-j,protobuf-java -DoutputDirectory="$stage/lib"
jar --create --file "$stage/lib/freedom.jar" -C target/classes .
python3 -m zipfile -e "$archive" "$stage"
mv "$stage"/zulu*-win_x64 "$stage/runtime"
magick src/main/resources/images/LOGO2.png -define icon:auto-resize=256,128,64,48,32,16 "$stage/freedom.ico"
makensis -V2 -DSTAGE="$stage" packaging/windows/launcher.nsi
makensis -V2 -DSTAGE="$stage" packaging/windows/installer.nsi
cd target
sha256sum PerpustakaanFreedom-Setup.exe | tee PerpustakaanFreedom-Setup.exe.sha256
