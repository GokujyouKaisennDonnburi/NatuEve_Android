#!/usr/bin/env bash
# AAB が、環境変数で渡したアップロード鍵で署名されていることを確かめる。
# 使い方: ANDROID_KEYSTORE_FILE・ANDROID_KEYSTORE_PASSWORD・ANDROID_KEY_ALIAS を設定して
#   bash scripts/verify-bundle-signature.sh <AAB のパス>
set -euo pipefail

aab="$1"

# jarsigner は未署名でも終了コード 0 を返すので、出力の「jar verified.」で判断する。
# アップロード鍵は自己署名なので、証明書の警告で必ず失敗する -strict は付けない
result="$(jarsigner -J-Duser.language=en -verify "$aab")"
if ! grep -q '^jar verified\.' <<< "$result"; then
  echo "::error::AAB の署名を検証できませんでした: ${result}"
  exit 1
fi

fingerprint() {
  sed -n 's/^[[:space:]]*SHA256: \([0-9A-F:]*\)$/\1/p' | sort -u
}

# 意図した鍵で署名されたかを、証明書のフィンガープリント（公開してよい値）で比べる
actual="$(keytool -J-Duser.language=en -printcert -jarfile "$aab" | tr -d '\r' | fingerprint)"
expected="$(keytool -J-Duser.language=en -list -v -keystore "$ANDROID_KEYSTORE_FILE" -storetype PKCS12 \
  -storepass:env ANDROID_KEYSTORE_PASSWORD -alias "$ANDROID_KEY_ALIAS" | tr -d '\r' | fingerprint)"
if [ -z "$expected" ] || [ "$actual" != "$expected" ]; then
  echo "::error::AAB の証明書がアップロード鍵と一致しません（AAB: ${actual:-なし}、鍵: ${expected:-なし}）。"
  exit 1
fi

echo "署名を検証しました。アップロード証明書の SHA-256: ${actual}"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "- コミット: \`${GITHUB_SHA:-}\`"
    echo "- アップロード証明書の SHA-256: \`${actual}\`"
  } >> "$GITHUB_STEP_SUMMARY"
fi
