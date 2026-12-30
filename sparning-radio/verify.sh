#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
bash tests/run.sh
: "${ANDROID_HOME:?Ange Android SDK}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
hash=bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01
curl -fsSL --proto '=https' --proto-redir '=https' https://services.gradle.org/distributions/gradle-9.6.0-bin.zip -o "$tmp/g.zip"
echo "$hash  $tmp/g.zip" | sha256sum -c -
unzip -q "$tmp/g.zip" -d "$tmp"
mkdir -p "$tmp/empty" evidence
touch "$tmp/empty/settings.gradle"
"$tmp/gradle-9.6.0/bin/gradle" --no-daemon -p "$tmp/empty" wrapper --gradle-version 9.6.0 --gradle-distribution-sha256-sum "$hash"
cp -r "$tmp/empty/gradle" "$tmp/empty/gradlew" "$tmp/empty/gradlew.bat" .
echo "497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7  gradle/wrapper/gradle-wrapper.jar" | sha256sum -c -
tools="$ANDROID_HOME/build-tools/36.0.0"
{ git rev-parse HEAD || echo 'lokalt arkiv'; java -version; ./gradlew --version; } >evidence/build.txt 2>&1
tasks=(:app:assembleDebug :app:assembleRelease :app:lintDebug :app:lintRelease)
if [[ ! -s gradle/verification-metadata.xml || ! -s app/gradle.lockfile ]];then
  ./gradlew --no-daemon --write-locks --write-verification-metadata sha256 "${tasks[@]}"
  echo 'Första körning. Kontrollera beroendenas kontrollsummor manuellt före godkännande.' | tee evidence/REVIEW.txt
fi
cp -r gradle gradlew gradlew.bat app/gradle.lockfile evidence/
for i in 1 2;do
  ./gradlew --no-daemon --no-build-cache --dependency-verification strict clean "${tasks[@]}"
  cp app/build/outputs/apk/release/app-release-unsigned.apk "evidence/release-$i.apk"
  cp app/build/outputs/apk/debug/app-debug.apk "evidence/debug-$i.apk"
  "$tools/apksigner" verify --verbose --print-certs "evidence/debug-$i.apk" >"evidence/cert-$i.txt"
  "$tools/zipalign" -c 4 "evidence/release-$i.apk"
done
cp app/build/reports/lint-results-*.html evidence/
(cd evidence && sha256sum *.apk >SHA256SUMS && cmp release-1.apk release-2.apk && cmp debug-1.apk debug-2.apk)
