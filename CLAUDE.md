# NatuEve Android: AI 向けの要点

作業の前に必ず [docs/project-rules.md](docs/project-rules.md) と [docs/contributing.md](docs/contributing.md) を読む。
理由は [docs/adr/](docs/adr/README.md) にある。仕様の正本は GitHub Issue（親 Issue は #7）。

## モジュールの境界

```
:app     Android アプリ。UI（Compose・Navigation 3・テーマ）、Koin の起動、flavor の設定
:data    Android ライブラリ。Ktor、生成した API の型、Supabase Auth の受け口、Repository の実装
:domain  純粋な Kotlin/JVM。モデル、Repository のインターフェース、UseCase
```

- 依存の向き: app → domain、data → domain、app → data（DI の組み立てのためだけ）。`:domain` は他のモジュールに依存しない。
- `:domain` は Android / Java 固有の API に依存させない。`android.*` / `java.*` / `javax.*` の import は detekt の ForbiddenImport で禁止している。依存は kotlinx-coroutines-core と kotlinx-datetime だけ。
- `:domain` の公開 API に出る依存は `api` で宣言する。
- モジュールを増やさない。build-logic（convention plugin）は作らない。増やしたいときは計画担当に相談する。

## UI 層（理由は [ADR-0010](docs/adr/0010-ui-layer.md)）

- 公式アーキテクチャガイドに合わせる。UI 層 = `:app`、ドメイン層 = `:domain`、データ層 = `:data`。
- 機能ごとに `ui/<機能>/` を作り、`XxxScreen.kt` / `XxxViewModel.kt` / `XxxUiState.kt` を置く。
- 単方向データフロー: ViewModel は `StateFlow<XxxUiState>` を公開し、画面は `collectAsStateWithLifecycle()` で集める。操作は ViewModel の関数を呼んで伝える。
- 画面（Compose）は UiState を描いて操作を伝えるだけ。ルール（入力チェック、並び替え、判定など）は `:domain` に書き、ViewModel や Compose に書かない。座標の公開判定はアプリで作らない（API の責務）。
- ViewModel は `:domain` の UseCase / Repository インターフェースだけを呼ぶ。`:data` を直接使わない。
- Android 固有の機能（位置情報、カメラ、ファイル、端末内保存など）は `:domain` にインターフェース、実装は `:app` か `:data`。
- ライブラリは iOS でも使えるもの（KMP 対応）を優先する。KMP への移行は iOS をやると決まってからで、今はしない。
- Koin: ViewModel は `viewModel { }` で登録し、画面で `koinViewModel()` で受け取る。
- 見た目は Web に合わせる（[ADR-0013](docs/adr/0013-web-design-alignment.md)）。色は `ui/theme/Color.kt`、文字は `NatuEveTextStyles` に置き、**画面のコードに色の値を書かない**。色を足すときはライトとダークの両方を決める。押せる範囲は 48dp 以上。取り込んだ画像とアイコンは [docs/web-assets.md](docs/web-assets.md) に記録する。
- Navigation 3: `NavDisplay` に `entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator())` をこの順で入れる（`entryDecorators` を指定すると既定が置き換わるため）。画面（entry）ごとに ViewModel を持ち、閉じたら破棄される。

## 依存のルール

- BOM があるものは BOM、それ以外は Version Catalog（`gradle/libs.versions.toml`）で管理する。**`build.gradle.kts` にバージョンを直接書かない。**
- **alpha / beta / RC は使わない。**
- 親 Issue #7 の採用バージョンを変えない。表に無いライブラリを足さない。バージョンを変えたいときや迷ったときは、自分で決めずに計画担当に質問する。
- ktlint は全モジュール、detekt はルートプロジェクトにだけ適用する（型解析なし）。

## 禁止事項

- **座標の保護（CRITICAL）**: 希少種・外来種の座標の保護は API サーバーの責務。アプリ側で座標をぼかす処理や公開判定を実装しない。生の座標をログや端末内の保存領域に残さない。Ktor の Logging プラグインを入れない。`allowBackup=false` と `dataExtractionRules` を外さない。画像はディスクにキャッシュしない（Coil の `diskCache(null)`。[ADR-0011](docs/adr/0011-image-loading-coil.md)）。
- **秘密情報**: service_role キー、署名鍵、NatuEve_API 側のシークレットをアプリにも Git にも入れない。`local.properties` をコミットしない。キーを Issue・PR・チャットに貼らない。本物のアップロード鍵の作成と、GitHub の Environment・Secret の設定は人が行う（[ADR-0014](docs/adr/0014-play-release-signing.md)）。
- **生成物を手で編集しない**: API の型は `api/swagger.yaml` から自動生成する（`data/build/generated/`）。`api/swagger.yaml` も手で編集せず、`./gradlew updateApiSpec -Pref=<40 桁のコミット SHA かブランチ名>` で取り込む（ブランチ名は SHA に解決される）。
- **地域のデータを手で書き写さない**: 地方・都道府県・市区町村は Web の `regions.ts` を `regions/regions.ts` に取り込み、`:domain` のビルドで Kotlin のコードに生成する（[ADR-0012](docs/adr/0012-region-data-from-web.md)）。`regions/regions.ts` も手で編集せず、`./gradlew :domain:updateRegionData -Pref=<40 桁のコミット SHA かブランチ名>` で取り込む。
- NatuEve_Web_Frontend・NatuEve_API は読み取りのみ。変更しない。
- Navigation 2 は使わない（Navigation 3 を使う）。

## 作業の進め方

- ブランチは `issue/<番号>`。`main` に直接 push しない。コミットは種別プレフィックス + 末尾に `#<番号>`、種別ごとに分ける。
- PR 本文に `Closes #<番号>` と完了条件ごとの確認結果を書く。**自分でマージしない。**
- 作業ごとにビルドして確かめる。静的解析とテストは `./gradlew check`（コマンドは [README.md](README.md)）。
- コード・設定ファイルのコメントは日本語で書く（識別子や固有名詞はそのままでよい）。
- **確認できなかったことは、できたことにせず理由を報告する。**
