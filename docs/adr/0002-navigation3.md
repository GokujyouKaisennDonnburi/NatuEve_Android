# ADR-0002: 画面遷移に Navigation 3 を使う

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #8, PR #17

## コンテキストと課題

Compose アプリの画面遷移の仕組みを決める。後から変えると全画面に影響する。

## 決定

画面遷移に androidx.navigation3（`navigation3-runtime` / `navigation3-ui` 1.2.2）を使い、Navigation 2（`navigation-compose`）は使わない。#8 で `NavKey` 1 つ、`rememberNavBackStack`、`NavDisplay` の最小構成だけを入れた。

## 理由

- 親 Issue #7 の確定事項として、人と計画担当が決めた。

## 影響（結果）

### 良い影響
- Navigation 2 を使わないので、後で Navigation 3 へ移行する作業が要らない。

### トレードオフ・制約
- 今回は仮画面 1 つの最小構成だけ。画面遷移の設計は、画面を作る Issue で決める。

## 検討した代替案

- **Navigation 2（navigation-compose）**: 新規採用すると後で移行が要る / 不採用（親 Issue #7 で使わないと決定）。
