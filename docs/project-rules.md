# プロジェクトの前提とルール

「なちゅいべ」をモバイル化する Android アプリのリポジトリ。ここに書いたことは、人も AI も必ず守る。
変える場合は、計画担当と人で合意し、ADR を書いてから変える。

## 参照リポジトリ（読み取りのみ。変更しない）

- Web: https://github.com/GokujyouKaisennDonnburi/NatuEve_Web_Frontend
- API: https://github.com/GokujyouKaisennDonnburi/NatuEve_API
- 旧 NatuEve_Mobile の構成は引き継がない

## 確定事項

| 項目 | 内容 |
|---|---|
| applicationId / namespace | `org.natuportal.natueve`（natuive は誤記） |
| SDK | minSdk 26 / targetSdk 36 / compileSdk 37.2（API 37 の minor 2。Compose BOM 2026.12.00 が 37.1 以上を要求するため。#8 で決定） |
| ビルド | AGP 9.5.3、Gradle 9.8.2（AGP の最低 9.6.0 以上で、Kotlin 2.5.0 の対応範囲内）、JDK 17 |
| 言語・UI | Kotlin、Jetpack Compose、Material 3 |
| 画面遷移 | androidx.navigation3（Navigation 2 は使わない） |
| 通信 | Ktor Client + kotlinx.serialization |
| DI | Koin |
| 日時 | kotlinx-datetime |
| 認証 | Supabase Auth |

理由: SDK・ビルドは [ADR-0008](./adr/0008-dependency-management.md)、画面遷移は [ADR-0002](./adr/0002-navigation3.md)、通信は [ADR-0003](./adr/0003-ktor-kotlinx-serialization.md)、DI は [ADR-0004](./adr/0004-koin.md)。

## 依存関係

- BOM があるもの（Compose など）は BOM、それ以外は Version Catalog（`gradle/libs.versions.toml`）で管理する
- `build.gradle.kts` にバージョンを直接書かない
- alpha / beta / RC は使わない
- バージョンは記憶で決めず、公式情報で最新の安定版と互換性を確かめてから決める

理由: [ADR-0008](./adr/0008-dependency-management.md)

## モジュール構成

- UI、ビジネスロジック、データ取得を分ける
- ビジネスロジックとモデルは純粋な Kotlin のモジュールに置き、Android / Java 固有の API に依存させない
- 依存は内側（ビジネスロジック）に向ける
- モジュールは必要最小限にする。増やすときは計画担当に相談する
- UI 層（ViewModel・UiState・画面遷移）の決まりは [ADR-0010](./adr/0010-ui-layer.md) を見る
- 見た目（色・文字・Web との合わせ方）の決まりは [ADR-0013](./adr/0013-web-design-alignment.md) を見る

理由: [ADR-0001](./adr/0001-module-structure.md)、[ADR-0010](./adr/0010-ui-layer.md)

## API

- Web と同じ既存の NatuEve_API を使う。API 側は変更しない
- Kotlin の型は NatuEve_API の `api/swagger.yaml`（Swagger 2.0）から自動で生成し、手書きしない。生成物を手で編集しない
- 地域（地方・都道府県・市区町村）のデータは Web の `src/constants/regions.ts` をコミット SHA を固定して取り込み、ビルドで Kotlin のコードに生成する。手で書き写さない

理由: [ADR-0005](./adr/0005-api-types-from-swagger.md)、地域のデータは [ADR-0012](./adr/0012-region-data-from-web.md)

## 環境と秘密情報

- 開発用（dev）・検証用（stg）・本番用（prod）を product flavor で分け、同じ端末に 3 つとも入れられるようにする
- `devRelease` は作れないようにする（手元の接続先のアプリを配らないため）
- 接続先 URL は公開値なので、flavor ごとの設定に直接書いてよい。`dev` の接続先は `local.properties` で上書きでき、`http` は `dev` の `localhost` だけ許可する（`adb reverse` で PC につなぐ）

| flavor | API | Web（申し込みや説明などで開く） | Supabase |
|---|---|---|---|
| dev | http://localhost:8085（既定） | http://localhost:3000（既定） | https://mxtjfurilkrewjdwslxl.supabase.co（既定。stg と同じ開発用 Auth） |
| stg | https://natueve-api-stg.natuportal.org | https://natueve-web-stg.natuportal.org | https://mxtjfurilkrewjdwslxl.supabase.co |
| prod | https://natueve-api.natuportal.org | https://natueve-web.natuportal.org | https://tpszowxdhvthxyqorvwr.supabase.co |

- Supabase の公開キーは `local.properties` から読む。項目名は `local.properties.example` に書く。prod だけは環境変数 `SUPABASE_PROD_PUBLISHABLE_KEY` でも渡せる
- 公開キーが未設定でも debug はビルドでき、prodRelease は失敗する（[development-workflow.md](./development-workflow.md)）
- **service_role キー、署名鍵、NatuEve_API 側のシークレットは、アプリにも Git にも入れない**
- `local.properties` をコミットしない。キーを Issue・PR・チャットに貼らない
- Play に出す署名付きの AAB は `release.yml` でだけ作る。アップロード鍵は GitHub の Environment `production` の Secret に置き、鍵の作成と Environment・Secret の設定は人が行う（[release.md](./release.md)）

理由: [ADR-0006](./adr/0006-flavors-and-public-keys.md)、署名は [ADR-0014](./adr/0014-play-release-signing.md)

## CRITICAL: 座標の保護

- 希少種・外来種の座標の保護は API サーバーの責務
- **アプリ側で座標をぼかす処理や公開判定を実装しない**
- **生の座標をログや端末内の保存領域に残さない**（通信の本文をログに出さない、バックアップを無効にする）
- 画像（イベントの写真など）は端末のストレージにキャッシュしない。写真の EXIF に位置情報が残っている可能性があるため（メモリキャッシュだけにする）

理由: [ADR-0003](./adr/0003-ktor-kotlinx-serialization.md)（本文をログに出さない）、[ADR-0009](./adr/0009-no-backup-or-transfer.md)（バックアップと端末間移行）、[ADR-0011](./adr/0011-image-loading-coil.md)（画像のキャッシュ）

## 品質

- 静的解析: ktlint、detekt、Android Lint
- 単体テストの基盤を持つ
- GitHub Actions: PR で静的解析、テスト、stg debug のビルドを回す。`main` への push では未署名の stg release のビルドも回す
- edge-to-edge と文字サイズの拡大に対応できるテーマにする

理由: 静的解析は [ADR-0007](./adr/0007-static-analysis.md)

## ドキュメント

| 場所 | 内容 |
|---|---|
| `README.md` | 必要な環境、セットアップ手順、コマンド |
| `CLAUDE.md` / `AGENTS.md` | モジュールの境界、依存のルール、禁止事項（AI 向け） |
| [`docs/adr/`](./adr/README.md) | 技術選定とモジュール構成の理由（NatuEve_API の ADR の書式に合わせる） |
| [`docs/web-assets.md`](./web-assets.md) | Web から取り込んだ画像とアイコンの出どころ |
| `docs/project-rules.md` | この文書。前提とルール |
| `docs/development-workflow.md` | ビルドの種類と AI との分担 |
| `docs/orca-guide.md` | Orca の使い方 |
| `docs/contributing.md` | コミット・ブランチ・PR・マージの規約 |
| `docs/github-settings.md` | GitHub に登録するキーと環境変数 |
| `docs/release.md` | Play に出す手順（鍵の登録、AAB の作成、最初の提出、鍵を失くしたとき） |

## 進め方

- 作業は Issue ごとのブランチ（`issue/<番号>`）で行い、`main` に直接 push しない
- 1 つずつ追加し、そのたびにビルドして確かめる
- コード・設定ファイルのコメントは日本語で書く（識別子や固有名詞はそのままでよい）
- **確認できなかったことは、できたことにせず理由を報告する**
