# ADR-0001: 3 モジュール構成とし、domain を純粋な Kotlin にする

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #9, #11, PR #24, PR #28

## コンテキストと課題

UI、ビジネスロジック、データ取得を分け、ビジネスロジックを Android に依存させたくない。一方、モジュールを増やしすぎると設定と保守が重くなる。旧 NatuEve_Mobile の構成は引き継がない。

## 決定

`:app`（Android アプリ）、`:data`（Android ライブラリ）、`:domain`（`java-library` + `kotlin("jvm")` の純粋な Kotlin）の 3 モジュールにする。依存の向きは app → domain、data → domain、app → data（DI の組み立てのためだけ）とする。`:domain` が依存するのは kotlinx-coroutines-core と kotlinx-datetime だけにする。convention plugin（build-logic）は作らない。

## 理由

- `:domain` を JVM だけのモジュールにすると、Android のコンパイルなしで速くテストでき、Android 固有の API が入り込めない。
- 依存を内側（`:domain`）に向けるので、通信や認証の実装を `:data` の中で差し替えられる。
- `:app` が `:data` に依存するのは Koin で組み立てるためだけにして、画面から `:data` の実装を直接使わない。
- `:domain` の公開 API（`Flow` や日時の型）で使う依存は、`implementation` ではなく `api` で宣言する。PR #24 のレビューで、`implementation` だと `:domain` を使う側のモジュールからこれらの型が見えない問題を指摘され、`java-library` を足して `api` に直した。
- `:domain` が純粋な Kotlin であることは、人の注意に頼らず detekt の ForbiddenImport で `android.*` / `java.*` / `javax.*` の import を禁止して保証する（#11、PR #28。`import java.util.Date` を足すと detekt が失敗することを確かめた）。

## 影響（結果）

### 良い影響
- `:domain` のテストが JVM だけで動く。`./gradlew :domain:dependencies --configuration runtimeClasspath` で Android の依存が無いことを確かめられる。
- 依存の向きが決まっているので、レビューで境界の破れを見つけやすい。

### トレードオフ・制約
- `:domain` で `java.time` など Java の API を使えない。日時は kotlinx-datetime を使う。
- モジュールは必要最小限にする。増やすときは計画担当に相談する。
- convention plugin が無いので、各モジュールの `build.gradle.kts` に似た設定が重複する。3 モジュールの間は許容する。

## 検討した代替案

- **`:domain` を Android ライブラリにする**: Android の API が入り込めてしまい、純粋さを保証できない / 不採用。
- **`:domain` の依存を `implementation` にする**: 公開 API の型が使う側から見えない / PR #24 のレビューで `api` に変更。
- **機能ごとにモジュールを分ける**: 現時点では画面も API 呼び出しも無く、過剰 / 不採用。
- **build-logic（convention plugin）を作る**: 3 モジュールでは設定の重複が小さく、仕組みの重さに見合わない / 不採用。
