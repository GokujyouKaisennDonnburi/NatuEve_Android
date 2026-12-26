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
   - `supabase.stg.publishableKey` / `supabase.prod.publishableKey`: Supabase の公開キー（publishable key）。
     空のままでも debug はビルドできる。**prodRelease だけは、`supabase.prod.publishableKey` が空だと失敗する**（環境変数 `SUPABASE_PROD_PUBLISHABLE_KEY` でも渡せる）。
     **service_role キーは絶対に書かない。**
4. Android Studio で開くか、下のコマンドを実行する。

## よく使うコマンド

Windows では `./gradlew` を `.\gradlew.bat` に読み替える。ここに載せたコマンドは実際に実行して確かめてある。

| 目的 | コマンド |
|---|---|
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
- CI は `main` への push 時のみ、`assembleStgRelease`（未署名）も実行する。
- APK は `app/build/outputs/apk/<flavor>/<buildType>/` に出る。
- API の型は `:data` のビルドで自動生成される（`data/build/generated/`）。手で編集しない。
- 地域のデータは `:domain` のビルドで `regions/regions.ts` から自動生成される（`domain/build/generated/regions/`）。手で編集しない。
- stg と prod は applicationId が違い、同じ端末に両方入れられる（[development-workflow.md](docs/development-workflow.md)）。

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
