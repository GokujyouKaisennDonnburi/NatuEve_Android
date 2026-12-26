# Architecture Decision Records (ADR)

このディレクトリは、NatuEve_Android における重要な設計上の意思決定を記録する。
「なぜその技術・構成を選んだのか」を後から追えるようにするためのもの。書式は NatuEve_API の `docs/adr/` に合わせている。

## 運用ルール

- 1 ファイル = 1 決定。ファイル名は `NNNN-短いスラッグ.md`（連番は 4 桁ゼロ埋め）。
- 新規作成時は [`template.md`](./template.md) をコピーする。
- 一度 Accepted にした ADR は原則書き換えない。決定を覆す場合は新しい ADR を起こし、
  旧 ADR のステータスを `Superseded by ADR-XXXX` に更新する。
- ステータス: `Proposed`（提案中） / `Accepted`（採用） / `Deprecated`（非推奨） / `Superseded`（置換済み）。
- ルールそのものは [project-rules.md](../project-rules.md) に書き、ここには理由だけを書く。

## 一覧

| ADR | タイトル | ステータス |
|---|---|---|
| [0001](./0001-module-structure.md) | 3 モジュール構成とし、domain を純粋な Kotlin にする | Accepted |
| [0002](./0002-navigation3.md) | 画面遷移に Navigation 3 を使う | Accepted |
| [0003](./0003-ktor-kotlinx-serialization.md) | 通信に Ktor Client + kotlinx.serialization を使い、本文ログを出さない | Accepted |
| [0004](./0004-koin.md) | DI に Koin を使い、クライアントは使われるまで作らない | Accepted |
| [0005](./0005-api-types-from-swagger.md) | API の型を swagger.yaml の取り込みから生成する | Accepted |
| [0006](./0006-flavors-and-public-keys.md) | stg / prod の flavor と公開キーの扱い | Accepted |
| [0007](./0007-static-analysis.md) | 静的解析は ktlint 2.0.0 と、ルートだけに適用する detekt 1.23.8 | Accepted |
| [0008](./0008-dependency-management.md) | 依存は BOM と Version Catalog で管理し、安定版だけを使う | Accepted |
| [0009](./0009-no-backup-or-transfer.md) | バックアップと端末間移行でデータを持ち出さない | Accepted |
| [0010](./0010-ui-layer.md) | UI 層は ViewModel と UiState の単方向データフローにし、ルールは domain に置く | Accepted |
| [0011](./0011-image-loading-coil.md) | 画像の読み込みに Coil 3 を使い、ディスクにはキャッシュしない | Accepted |
| [0012](./0012-region-data-from-web.md) | 地域のデータを Web の regions.ts から取り込み、Kotlin のコードに生成する | Accepted |
| [0013](./0013-web-design-alignment.md) | 見た目は Web のデザインに合わせ、色と文字の大きさを ui/theme にまとめる | Accepted |
| [0014](./0014-play-release-signing.md) | Play に出す AAB は、GitHub の Environment に置いたアップロード鍵で GitHub Actions から作る | Accepted |
