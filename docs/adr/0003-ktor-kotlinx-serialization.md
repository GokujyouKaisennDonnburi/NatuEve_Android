# ADR-0003: 通信に Ktor Client + kotlinx.serialization を使い、本文ログを出さない

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #9, PR #24, ADR-0005

## コンテキストと課題

NatuEve_API を呼ぶ通信の仕組みを決める。API のレスポンスには、希少種・外来種の座標が含まれうる。

## 決定

通信に Ktor Client（BOM 3.6.3。core / content-negotiation / serialization-kotlinx-json、エンジンは OkHttp）と kotlinx.serialization（BOM 1.13.0）を使う。**Ktor の Logging プラグインは入れない。**

## 理由

- 親 Issue #7 の確定事項として、Ktor Client + kotlinx.serialization を使う。生成する API の型も kotlinx.serialization の `@Serializable` に揃える（ADR-0005）。
- Logging プラグインは、リクエストとレスポンスの本文をログに出せる。本文には座標が含まれうるので、「生の座標をログに残さない」（親 Issue #7 の CRITICAL）を、人の注意ではなく依存を入れないことで守る。
- エンジンは OkHttp にした（親 Issue #7 の採用バージョン表）。

## 影響（結果）

### 良い影響
- 座標を含む本文が、アプリのログに出る経路が無い。
- 通信の型変換が kotlinx.serialization に統一される。

### トレードオフ・制約
- 通信の不具合を調べるときに、本文をログで見られない。必要なら本文を出さない形（ステータスコードやパスだけ）で、計画担当と相談して足す。
- 今回は依存と設定の受け口（`ApiConfig`）だけで、API 呼び出しは作っていない。

## 検討した代替案

- **Ktor の Logging プラグインを入れ、ログの設定で本文を抑える**: 設定ミスで本文が出るおそれが残る。入れないのが確実 / 不採用。
