#!/bin/sh
# 실기기용 앱 묶음(./gradlew :iosApp:deviceApp)을 배포 인증서로 서명해 App Store 에 올릴 .ipa 로 묶는다.
#   sh iosApp/package-ipa.sh <프로비저닝 프로파일.mobileprovision> [서명 이름]
# 서명 이름을 주지 않으면 키체인의 "Apple Distribution" 인증서를 쓴다. 결과: iosApp/build/device/EquationGarden.ipa
# 준비물(한 번만): iosApp/README.md 의 "스토어에 올리기".
set -eu
here="$(cd "$(dirname "$0")" && pwd)"
app="$here/build/device/EquationGarden.app"
profile="${1:?프로비저닝 프로파일(.mobileprovision) 경로를 주세요}"
identity="${2:-Apple Distribution}"
[ -d "$app" ] || { echo "앱 묶음이 없습니다. 먼저 ./gradlew :iosApp:deviceApp" >&2; exit 1; }

work="$here/build/device/ipa"
rm -rf "$work"; mkdir -p "$work/Payload"
cp -R "$app" "$work/Payload/"
target="$work/Payload/EquationGarden.app"
cp "$profile" "$target/embedded.mobileprovision"

# 권한은 프로파일에 적힌 것을 그대로 쓴다(앱 ID, 팀 ID, get-task-allow=false).
security cms -D -i "$profile" > "$work/profile.plist"
/usr/libexec/PlistBuddy -x -c "Print :Entitlements" "$work/profile.plist" > "$work/entitlements.plist"
bundle="$(/usr/libexec/PlistBuddy -c "Print :CFBundleIdentifier" "$target/Info.plist")"
appid="$(/usr/libexec/PlistBuddy -c "Print :application-identifier" "$work/entitlements.plist")"
case "$appid" in
  *".$bundle") ;;
  *) echo "프로파일의 앱 ID($appid)가 번들 ID($bundle)와 맞지 않습니다" >&2; exit 1 ;;
esac

rm -rf "$target/_CodeSignature"
codesign --force --sign "$identity" --entitlements "$work/entitlements.plist" --generate-entitlement-der "$target"
codesign --verify --strict "$target"

out="$here/build/device/EquationGarden.ipa"
rm -f "$out"
(cd "$work" && zip -qry "$out" Payload)
echo "만든 것: $out ($(du -h "$out" | cut -f1))"
echo "올리기: Transporter 앱(Mac App Store)을 열어 이 파일을 끌어다 놓고 '전송'."
