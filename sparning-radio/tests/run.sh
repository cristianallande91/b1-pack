#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
src=app/src/main/java/se/sparningradio/diagnostics
java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -encoding UTF-8 -d "$tmp" "$src"/{Snapshot,Diagnosis}.java tests/*.java
java -cp "$tmp" Parse "$src"/*.java
java -cp "$tmp" DiagnosisTest
java -cp "$tmp" SnapshotTest
python3 - <<'PY'
import json,pathlib,xml.etree.ElementTree as et,re
p=pathlib.Path('app/src/main')
for file in p.rglob('*.xml'):et.parse(file)
assert "versionCode 22000; versionName '2.2.0'" in pathlib.Path("app/build.gradle").read_text()
m=et.parse(p/'AndroidManifest.xml')
a='{http://schemas.android.com/apk/res/android}'
assert {x.get(a+'name').split('.')[-1] for x in m.findall('uses-permission')}=={'READ_PHONE_STATE','ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION','ACCESS_NETWORK_STATE'}
assert not m.findall('.//service') and not m.findall('.//receiver')
code=next(p.rglob('MainActivity.java')).read_text()
assert not any(k in code for k in ('getLatitude','getLongitude','getImei','getSubscriberId','getCellIdentity','getAllCellInfo','getLine1Number'))
assert set(re.findall(r'(?<!android\.)R.string\.(\w+)',code))<={x.get('name') for x in et.parse(p/'res/values/strings.xml').getroot()}
macro=json.load(open('open-radio.macro'))['macro']
act,=macro['m_actionList']
assert act['m_classType']=='LaunchActivityAction' and act['m_packageToLaunch']=='se.sparningradio.diagnostics'
print('XML, behörigheter, API-anrop, strängreferenser och makro kontrollerade')
PY
