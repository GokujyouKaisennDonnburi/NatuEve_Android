# NatuEve Android

「なちゅいべ」をモバイル化する Android アプリ。Web 版と同じ既存の [NatuEve_API](https://github.com/GokujyouKaisennDonnburi/NatuEve_API) を使う。

## 必要な環境

| 項目 | 内容 |
|---|---|
| JDK | 17（Temurin など）。Gradle の daemon JVM も 17 を指定している（`gradle/gradle-daemon-jvm.properties`） |
| Android Studio | Rabbit 2（2026.2.2）以上（AGP 9.5 に対応する版） |
| Android SDK | Platform `android-37.2`（compileSdk 37.2）と Build-Tools。Android Studio の SDK Manager から入れる |
| Git | 最近の版 |

## セットアップ

1. リポジトリをクローンする。
2. `local.properties.example` を `local.properties` にコピーする（`local.properties` は Git に入れない）。

   ```sh
   cp local.properties.example local.properties
   ```

3. `local.properties` に次を書く。
   - `sdk.dir`: Android SDK の場所。環境変数 `ANDROID_HOME` を設定してあれば省略できる。Android Studio で開くと自動で書かれる。
     Windows では `\` と `:` をエスケープする（例: `sdk.dir=C\:\Users\name\AppData\Local\Android\Sdk`）。
     エスケープしないと Android Lint が `PropertyEscape` で失敗する。
   - `dev.apiBaseUrl` / `dev.webBaseUrl` / `dev.supabaseUrl`: 手元の開発環境（`dev`）の接続先の上書き。書かなくても既定値（`http://localhost:8085`、`http://localhost:3000`、検証環境と同じ Supabase Auth）で動く。`http` を許可するのは `localhost` だけ。
   - `supabase.dev.publishableKey` / `supabase.stg.publishableKey` / `supabase.prod.publishableKey`: Supabase の公開キー（publishable key）。
     空のままでも debug はビルドできる。**prodRelease だけは、`supabase.prod.publishableKey` が空だと失敗する**（環境変数 `SUPABASE_PROD_PUBLISHABLE_KEY` でも渡せる）。
     **service_role キーは絶対に書かない。**
4. Android Studio で開くか、下のコマンドを実行する（Android Studio で最初に選ばれるのは `devDebug`）。

## 手元の開発の始め方（dev）

普段の開発は、手元の PC で動かす NatuEve_API につなぐ `devDebug` を使う。検証環境のデータで見たいときは `stgDebug` を選ぶ。

1. PC で NatuEve_API を起動する（`http://localhost:8085`）。「参加を申し込む」で開くページも確認するなら、NatuEve_Web_Frontend も起動する（`http://localhost:3000`）。
2. 端末（エミュレータまたは USB 接続の実機）から PC のポートへつなげるため、`adb reverse` を実行する。端末が複数あるときは `-s <シリアル>` で相手を指定する。

   ```sh
   adb reverse tcp:8085 tcp:8085
   adb reverse tcp:3000 tcp:3000
   ```

3. `devDebug` を入れて起動する。

   ```sh
   ./gradlew installDevDebug
   ```

- 通信エラーになるときは、次を確かめる。
  - NatuEve_API が `localhost:8085` で起動しているか
  - `adb reverse --list` に `tcp:8085` が載っているか（USB の抜き直しやエミュレータの再起動で外れるため、そのたびに実行し直す）
  - `local.properties` で `dev.apiBaseUrl` を変えている場合、`http` が許可されるのは `localhost` だけである点（`10.0.2.2` や LAN の IP の `http` はブロックされる）
- `devRelease` は、手元の接続先のアプリを誤って配らないよう無効にしている。

## よく使うコマンド

Windows では `./gradlew` を `.\gradlew.bat` に読み替える。ここに載せたコマンドは実際に実行して確かめてある。

| 目的 | コマンド |
|---|---|
| dev の debug をビルド | `./gradlew assembleDevDebug` |
| dev の debug を端末へ入れる | `./gradlew installDevDebug` |
| stg の debug をビルド | `./gradlew assembleStgDebug` |
| prod の debug をビルド | `./gradlew assembleProdDebug` |
| stg の release をビルド（未署名） | `./gradlew assembleStgRelease` |
| prod の release をビルド（未署名。公開キーが必要） | `./gradlew assembleProdRelease` |
| 静的解析（ktlint・detekt・Android Lint）とテストをすべて実行 | `./gradlew check` |
| CI と同じ内容を実行（PR 時） | `./gradlew ktlintCheck detekt lintStgDebug :domain:test :data:testDebugUnitTest :app:testStgDebugUnitTest assembleStgDebug` |
| 単体テストだけ | `./gradlew :domain:test :data:testDebugUnitTest :app:testStgDebugUnitTest` |
| `:domain` の依存に Android が無いことを確かめる | `./gradlew :domain:dependencies --configuration runtimeClasspath` |
| API の swagger を取り直す | `./gradlew updateApiSpec -Pref=<40 桁のコミット SHA かブランチ名>` |
| 地域のデータ（Web の regions.ts）を取り直す | `./gradlew :domain:updateRegionData -Pref=<40 桁のコミット SHA かブランチ名>` |

- Play に出す署名付きの AAB は、GitHub Actions の Release ワークフローで作る（[docs/release.md](docs/release.md)）。
- CI は今までどおり `stg` を使う（手元の接続先が無いため）。`main` への push 時のみ、`assembleStgRelease`（未署名）も実行する。
- `devRelease` は作れないようにしている。
- APK は `app/build/outputs/apk/<flavor>/<buildType>/` に出る。
- API の型は `:data` のビルドで自動生成される（`data/build/generated/`）。手で編集しない。
- 地域のデータは `:domain` のビルドで `regions/regions.ts` から自動生成される（`domain/build/generated/regions/`）。手で編集しない。
- dev・stg・prod は applicationId が違い、同じ端末に 3 つとも入れられる（[development-workflow.md](docs/development-workflow.md)）。

## ドキュメント

| 文書 | 内容 |
|---|---|
| [docs/project-rules.md](docs/project-rules.md) | 前提とルール（人も AI も必ず守る） |
| [docs/development-workflow.md](docs/development-workflow.md) | ビルドの種類（flavor × build type）と AI との分担 |
| [docs/orca-guide.md](docs/orca-guide.md) | Orca の使い方 |
| [docs/contributing.md](docs/contributing.md) | ブランチ・コミット・PR・マージの規約 |
| [docs/github-settings.md](docs/github-settings.md) | GitHub に登録するキーと環境変数 |
| [docs/release.md](docs/release.md) | Play に出す手順（鍵の登録、AAB の作成、最初の提出、鍵を失くしたとき） |
| [docs/adr/](docs/adr/README.md) | 技術選定とモジュール構成の理由（ADR） |
| [CLAUDE.md](CLAUDE.md) / [AGENTS.md](AGENTS.md) | AI 向けの要点（モジュールの境界、依存のルール、禁止事項） |
