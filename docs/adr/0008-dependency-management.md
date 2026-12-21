# ADR-0008: 依存は BOM と Version Catalog で管理し、安定版だけを使う

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #8, PR #17, PR #19

## コンテキストと課題

複数のモジュールで、多くのライブラリのバージョンを揃え続ける必要がある。バージョンを記憶で決めると、互換性のない組み合わせや古い版を選びかねない。

## 決定

- BOM があるもの（Compose、Ktor、kotlinx-serialization、kotlinx-coroutines、Koin、supabase-kt、JUnit）は BOM、それ以外は Version Catalog（`gradle/libs.versions.toml`）で管理する。`build.gradle.kts` にバージョンを直接書かない。
- **alpha / beta / RC は使わない。**
- バージョンは、公式情報で最新の安定版と互換性を確かめてから決める（親 Issue #7 の表は 2026-12-20 に確認した）。表に無いライブラリを足すときは、計画担当に確認する。
- Gradle は 9.8.2 にする（9.9.x にしない）。
- compileSdk は 37.2（`compileSdk { version = release(37) { minorApiLevel = 2 } }`、`platforms;android-37.2`）にする。
- JDK は 17 で、Gradle の daemon JVM 設定（`gradle/gradle-daemon-jvm.properties`）で指定する。

## 理由

- BOM と Version Catalog にバージョンを集めると、モジュールをまたいだ版の食い違いを避けられ、更新も 1 か所で済む。
- alpha / beta / RC は、動作や API が変わりうるため使わない（detekt 2.0 を見送った理由は ADR-0007）。
- **compileSdk を 37.2 にした理由**: Compose BOM 2026.12.00（Compose 1.13.1）が `checkStgDebugAarMetadata` で API 37.1 以上を要求し、`platforms;android-37.0`（compileSdk 37）ではビルドできなかった。Compose BOM を変えずに、compileSdk を 37 の minor 2 にした。minSdk 26 と targetSdk 36 は変えていない（#8。2026-12-21 に計画担当が決定し、#18 / PR #19 で `docs/project-rules.md` に反映）。
- **Gradle を 9.8.2 にした理由**: Kotlin 2.5.0 が対応する Gradle の範囲は 9.8.1 までで、AGP 9.5.3 の要求する最低版以上でもある 9.8.2 に合わせた（親 Issue #7）。9.9.x は Kotlin 2.5.0 の対応範囲を超えるので使わない。

## 影響（結果）

### 良い影響
- 依存の更新が Version Catalog と BOM の変更に集まり、レビューしやすい。
- 安定版だけなので、予期しない変更に当たりにくい。

### トレードオフ・制約
- compileSdk 37.2 を使うので、Android Studio の SDK Manager で `android-37.2` を入れる必要がある。
- Gradle を上げるときは、Kotlin と AGP の対応範囲を確かめてから上げる。
- 最新の機能は、安定版になるまで使えない。

## 検討した代替案

- **Compose BOM を下げて compileSdk 37 のままにする**: 親 Issue の採用バージョンを変えることになる / 不採用。
- **Gradle 9.9.x**: Kotlin 2.5.0 の対応範囲外 / 不採用。
- **バージョンを各 `build.gradle.kts` に直接書く**: モジュール間で食い違う / 不採用。
