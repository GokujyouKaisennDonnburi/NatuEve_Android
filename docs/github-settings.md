# GitHub に登録するキーと環境変数

GitHub に登録するものをまとめる。
キーの値そのものは、この文書・Issue・PR・チャットに書かない。

## CI（`ci.yml`）に必要なもの

**無い。** 静的解析・テスト・stg のビルドは、公開キーも鍵も空のまま動く。使うトークンは GitHub が自動で渡す `GITHUB_TOKEN` だけ（権限は `contents: read`）。

## Release（`release.yml`）に必要なもの

**Environment `production` の Secret** に登録する。リポジトリの Secret には入れない（どのブランチのワークフローからも読めるため）。理由は [ADR-0014](./adr/0014-play-release-signing.md)、Environment の設定と登録の手順は [release.md](./release.md)。

| 種類 | 名前 | 中身 | 登録のしかた |
|---|---|---|---|
| Secret | `ANDROID_KEYSTORE_BASE64` | アップロード鍵のキーストア（PKCS12）を Base64 にしたもの | `scripts/create-upload-key.ps1` |
| Secret | `ANDROID_KEYSTORE_PASSWORD` | キーストアのパスワード（鍵のパスワードも同じ） | 同上 |
| Secret | `SUPABASE_PROD_PUBLISHABLE_KEY` | prod の Supabase 公開キー | `gh secret set`（プロンプトに貼る） |

- 登録は人が行う。2026-12-27 時点では、Environment も Secret もまだ作っていない
- 公開キー（publishable key）は秘密ではないが、Git に入れない方針なので Secret に置く
- 鍵の別名は `upload` で、秘密ではないので `release.yml` に直接書く
- 置いてよい署名鍵はアップロード鍵だけ。利用者に届くアプリの署名鍵は Google が持つ（Play App Signing）

### Gradle が読む環境変数

`release.yml` が Secret から作って渡す。手元で設定する必要は無い。

| 名前 | 中身 |
|---|---|
| `ANDROID_KEYSTORE_FILE` | 一時フォルダに書き出したキーストアのパス |
| `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` | 上のパスワードと別名 |
| `SUPABASE_PROD_PUBLISHABLE_KEY` | prod の公開キー。`local.properties` より優先する |

`ANDROID_` の 3 つがすべて空なら prodRelease は未署名になり、一部だけなら足りない名前を出して止まる。

## `main` の保護（ruleset「main の保護」）

2026-12-27 に、人の許可を得て計画担当が有効にした。

| 設定 | 値 |
|---|---|
| `main` への変更 | PR が必須。必要な承認は 0 人 |
| 削除・force push | 禁止 |
| 迂回できる人 | なし |

## 登録してはいけないもの

- **service_role キー**、NatuEve_API 側のシークレット（DB の接続情報など）。アプリのビルドには不要で、GitHub にも置かない

## 登録・変更のしかた

- 登録と変更は人が行う（AI にキーの値を渡さない）
- 公開キーは `gh secret set <名前> --env production` を実行し、値はプロンプトに貼る（コマンドの引数やシェルの履歴に残さない）
- 登録・削除したら、この文書の表を更新する
