# GitHub に登録するキーと環境変数

GitHub（Settings → Secrets and variables → Actions）に登録するものをまとめる。
キーの値そのものは、この文書・Issue・PR・チャットに書かない。

## 今、登録が必要なもの

**無い。** 2026-12-21 時点で、Secrets も Variables も登録していない。

- CI（`.github/workflows/ci.yml`）は静的解析・テスト・stg debug のビルドを行い、`main` への push 時のみ未署名の stg release のビルドも行う。どちらも公開キーが空でもビルドできるので、キーは要らない
- CI が使うトークンは GitHub が自動で渡す `GITHUB_TOKEN` だけ（権限は `contents: read`）。登録は不要

## 将来、登録する予定のもの（未実装）

release を CI で作る・配布するときに必要になる。**今のビルドは `local.properties` からしか読まない**ので、登録するときは、ビルドが環境変数からも読めるようにする作業（Issue）を先に行う。名前は実装時に決め直してよい。

| 種類 | 名前（案） | 中身 | 使う場面 |
|---|---|---|---|
| Secret | `SUPABASE_PROD_PUBLISHABLE_KEY` | prod の Supabase 公開キー | prodRelease のビルド |
| Secret | `SUPABASE_STG_PUBLISHABLE_KEY` | stg の Supabase 公開キー | stg のビルドで認証まで確かめるとき |
| Secret | `ANDROID_KEYSTORE_BASE64` | アップロード鍵のキーストアを Base64 にしたもの | 署名付き release のビルド |
| Secret | `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD` | キーストアのパスワード、鍵の別名、鍵のパスワード | 同上 |

- 公開キー（publishable key）は秘密ではないが、Git に入れない方針なので Secret に置く
- 署名鍵はアプリにも Git にも入れない。Secret に置けるのは、Play App Signing を使う場合のアップロード鍵だけにする（配布の方式は、決めるときに ADR を書く）

## 登録してはいけないもの

- **service_role キー**、NatuEve_API 側のシークレット（DB の接続情報など）。アプリのビルドには不要で、GitHub にも置かない

## 登録・変更のしかた

- 登録と変更は人が行う（AI にキーの値を渡さない）
- `gh secret set <名前>` を実行し、値はプロンプトに貼る（コマンドの引数やシェルの履歴に残さない）
- 登録・削除したら、この文書の表を更新する
