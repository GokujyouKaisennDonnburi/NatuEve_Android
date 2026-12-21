# ADR-0009: バックアップと端末間移行でデータを持ち出さない

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #29, PR #28, PR #31

## コンテキストと課題

親 Issue #7 の CRITICAL として、生の座標を端末内の保存領域に残さない。アプリのデータがクラウドバックアップや端末間の移行で持ち出されると、座標が意図しない場所に残る。PR #28 の Android Lint が DataExtractionRules の警告を出し、Android 12 以上では `android:allowBackup="false"` が効くのはクラウドバックアップだけで、端末間の移行（device-transfer）は止まらないことが分かった。

## 決定

- `android:allowBackup="false"` を残す（Android 11 以下用）。
- `app/src/main/res/xml/data_extraction_rules.xml` を作り、`cloud-backup` と `device-transfer` の**両方で、`device_root` を含む全ドメイン**（root / device_root / file / database / sharedpref / external）を除外する。Manifest に `android:dataExtractionRules="@xml/data_extraction_rules"` を足す。
- `android:fullBackupContent="false"` を併記する。

## 理由

- Android 12 以上は `dataExtractionRules` で `cloud-backup` と `device-transfer` を別々に制御する。`allowBackup="false"` だけでは device-transfer を止められない。
- 端末保護ストレージ（`/data/user_de/`）は `root` では除外されない。PR #31 のレビューで指摘され、`device_root` の除外（`path="."`）を両方に足した。
- minSdk 26 で `dataExtractionRules` を設定すると、Lint が `fullBackupContent` の同時指定を要求する。Android 11 以下は `allowBackup="false"` でバックアップが無効なので、追加の除外 XML は作らず `false` を明示した。
- 検証として、`lintStgDebug` で DataExtractionRules の警告が消えることと、`aapt2 dump xmltree` で APK 内の設定を確かめた（PR #31）。

## 影響（結果）

### 良い影響
- 端末間の移行やクラウドバックアップに、アプリのデータが入らない。

### トレードオフ・制約
- 機種変更のとき、アプリのデータは引き継がれない。
- 実際の端末間移行（D2D）やクラウドバックアップの実機での挙動は確認していない。エミュレータでは移行操作を再現できないため、設定値の確認までにとどまる。
- この設定は、保存されたデータが持ち出されるのを止める保険。座標を保存しないこと自体は、別途アプリ側で守る（[project-rules.md](../project-rules.md)）。

## 検討した代替案

- **`allowBackup="false"` だけにする**: Android 12 以上の device-transfer が止まらない / 不採用。
- **`root` ドメインだけを除外する**: `/data/user_de/` が対象外になる / PR #31 のレビューで変更。
