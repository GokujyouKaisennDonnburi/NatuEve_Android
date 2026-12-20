# Orca の使い方

このリポジトリでは、Orca で複数の AI を動かして開発する。分担の考え方は [development-workflow.md](./development-workflow.md)、コミットとマージの規約は [contributing.md](./contributing.md) を参照。

## 用語

| 用語 | 意味 |
|---|---|
| workspace / worktree | 作業場所。Git の worktree 1 つ。main（プライマリ）と、Issue ごとの `issue-N` がある |
| Chat | worktree の中で動く AI との会話 |
| 計画担当 | main の workspace で動く Claude の Chat。Issue を書き、担当 AI に依頼し、レビューとマージをする |
| ワーカー（担当 AI） | 計画担当が Orca から起動する AI。Antigravity（`antigravity`）、opencode（`opencode`）、Claude Code（`claude`） |
| Task / Dispatch | 計画担当がワーカーに渡した仕事 1 件と、その割り当て。Orca が進み具合と報告を管理する |

## 基本の流れ

1. 人が計画担当に、やりたいことを伝える
2. 計画担当が GitHub に Issue を作る（仕様の正本）
3. 計画担当が、Issue ごとに worktree を作ってワーカーを起動する（1 Issue = 1 worktree = 1 担当 AI）
4. ワーカーは `issue/<番号>` ブランチで実装し、PR を出して計画担当に報告する
5. 迷ったことがあれば、ワーカーは Orca 経由で計画担当に質問する。計画担当は仕様で決まっていることなら自分で答え、決まっていないことは人に聞く
6. 計画担当がレビューし、OK ならマージする（[contributing.md](./contributing.md)）
7. マージ後、計画担当が worktree を片付ける

## 人がやること

- 計画担当（main の Chat）とだけ話せばよい。ワーカーへの指示は計画担当が出す
- 各 worktree の Chat は、Orca の画面でいつでも開いて見られる。直接話しかけてもよいが、そのときは計画担当にも内容を伝える（Issue と食い違わないように）
- 人の作業の Issue（例: 本物の公開キーの設定）は、自分で行う

## 担当 AI の選び方

| 状況 | 担当 |
|---|---|
| 普段の実装 | Antigravity（Chat） |
| ビルドやコマンドを何度も回す作業 | opencode（CLI） |
| 判断が難しい作業、トークンに余裕があるとき | Claude Code |

### トークン切れなどで交代するとき

1. 計画担当が、今の担当の進み具合を読み取る（`orca orchestration worker-read`）
2. 今の担当を止める
3. 同じ worktree に別の AI を起動し、「Issue #N の続き。ここまで済んでいる」と渡す

1 つの worktree を 2 つの AI に同時に触らせない。

## 計画担当が使うコマンド（参考）

Orca の CLI は `orca`（Windows では `ORCA_CLI_COMMAND` が指す実行ファイル）。

| やること | コマンド |
|---|---|
| 入っている AI の確認 | `orca agent installed` |
| ワーカーを新しい worktree で起動 | `orca orchestration worker-start --environment local --worktree new-child --name issue-<番号> --agent <antigravity\|opencode\|claude> --spec-file <Issue の内容を書いたファイル>` |
| 既存の worktree でワーカーを起動（交代など） | `orca orchestration worker-start --environment local --worktree <worktree の指定> --agent <AI> --spec-file <ファイル>` |
| ワーカーに連絡（修正依頼など） | `orca orchestration send --to dispatch:<dispatch_id> --subject '<件名>' --body '<本文>'` |
| ワーカーの出力を読む | `orca orchestration worker-read --dispatch <dispatch_id>` |
| ワーカーの一覧 | `orca orchestration worker-list --environment local` |
| worktree の一覧 | `orca worktree ps` |

- ワーカーの質問と完了報告は Orca が計画担当に届ける。計画担当は待つだけでよく、定期的に確認しに行かない
- 同時に動かすワーカーは 4 つ程度まで。依存がある Issue は、前の Issue がマージされてから起動する
