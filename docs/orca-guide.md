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
7. マージ後、計画担当が worktree を削除する（下の「worktree の片付け」）

## 人がやること

- 計画担当（main の Chat）とだけ話せばよい。ワーカーへの指示は計画担当が出す
- 各 worktree の Chat は、Orca の画面でいつでも開いて見られる。直接話しかけてもよいが、そのときは計画担当にも内容を伝える（Issue と食い違わないように）
- 人の作業の Issue（例: 本物の公開キーの設定）は、自分で行う

## 担当 AI の選び方

普段は Antigravity が実装する。Antigravity のトークンが少なくなったら、上から順に交代先を選ぶ。

| 順 | 担当 | 起動の指定 |
|---|---|---|
| 普段 | Antigravity（Chat） | `--agent antigravity --model gemini-helium --effort medium` |
| 交代 1 | opencode の DeepSeek Free | `--agent opencode --model opencode/deepseek-v4.1-flash-free --effort max`（重いときは `high`） |
| 交代 2 | Claude Sonnet | `--agent claude --model claude-sonnet-5-5 --effort medium` |

- Antigravity の思考レベルは普段 `medium`。指定しないと既定の `high` になるので、必ず指定する
  - やることが具体的に決まった小さな修正（レビュー指摘の反映など）は `low`
  - つまずきやすい作業（ツールの組み合わせの相性が怪しいものなど）は `high`
  - medium で質問の質が落ちたり、やり直しが増えたりしたら、計画担当が high に戻す
- Free のモデルは時期によって入れ替わる。計画担当は起動の直前に `orca agent models` で確かめ、DeepSeek の Free が無ければ人に確認する
- opencode でモデルを指定するときは、先に worktree を作ってから起動する（`--worktree new-child` と `--model` は一緒に使えない）

### opencode を起動するときの準備

1. worktree を作る（`orca worktree create --name issue-<番号> --repo path:E:/cording/NatuEve_Android --base-branch main --branch issue/<番号> --issue <番号> --parent-worktree path:E:/cording/NatuEve_Android`）
2. worktree の直下に `opencode.json` を置く。中身は `{"default_agent":"build"}`
   - 人のグローバル設定は `default_agent: plan`（読むだけのモード）なので、置かないとワーカーがファイルを変更できない
   - `opencode.json` は `.git/info/exclude` で Git から外してある（コミットしない）
3. spec に「Web 検索を使わない。調べたいことは計画担当に質問する」と書き、必要な事実（バージョンなど）は spec に書いておく
   - opencode は Web 検索のたびに人の承認待ちになり、Orca のメッセージでは解除できない
4. `--worktree path:<worktree の場所> --agent opencode --model <モデル> --effort <レベル>` で起動する
- Free のモデルは入力が学習に使われることがある。秘密情報を扱う作業は AI に渡さない（人の作業の Issue にする）
- 選べるモデルと思考レベルの一覧は `orca agent models` で見られる。思考レベルは `--effort`（none / minimal / low / medium / high / xhigh / max）

### 役割ごとの担当

| 役割 | 担当 | 起動の指定 |
|---|---|---|
| 難度「高」の Issue の実装 | Claude Opus | `--agent claude --model claude-opus-5-5 --effort medium` |
| PR のレビュー | Claude Opus（小さな PR は計画担当だけ。[contributing.md](./contributing.md#レビューとマージ)） | `--agent claude --model claude-opus-5-5 --effort medium` |
| 実装判断の相談役 | Claude Opus | `--agent claude --model claude-opus-5-5 --effort high` |

#### PR のレビュー

1. 担当 AI が PR を出して報告したら、計画担当がレビュー担当を起動する（PR の worktree で。コードは変更させない）
2. レビュー担当は、Issue の完了条件・親 Issue の禁止事項・CI の結果と照らして PR を読み、指摘を計画担当に報告する
3. 指摘があれば、計画担当が実装の担当 AI に修正を依頼する
4. レビュー担当が OK を出したら、計画担当が最終確認し、[contributing.md](./contributing.md) の手順でマージする

#### 実装判断の相談

1. 担当 AI は、迷ったら Orca で計画担当に質問する（担当 AI どうしで直接やり取りはしない）
2. 計画担当は、仕様で決まっていることなら自分で答える
3. 仕様で決まっておらず、技術的な判断が難しいときは、相談役を起動する。相談役は判断と理由を返すだけで、コードは変更しない
4. 計画担当が相談役の答えを担当 AI に伝える。方針に関わる判断は人に確認し、決まったことは Issue に追記する

### トークン切れなどで交代するとき

1. 計画担当が、今の担当の進み具合を読み取る（`orca orchestration worker-read`）
2. 今の担当を止める
3. 同じ worktree に別の AI を起動し、「Issue #N の続き。ここまで済んでいる」と渡す

1 つの worktree を 2 つの AI に同時に触らせない。

## worktree の片付け

PR をマージしたら、計画担当がその Issue の worktree をすぐ削除する。

```
orca worktree rm --worktree path:C:/Users/tamago/orca/workspaces/NatuEve_Android/issue-<番号> --delete-branch
```

- `issue:<番号>` の指定は Issue と紐づけていない worktree では見つからないので、`path:` で指定する
- 手元のブランチも一緒に消える。ただし Orca が「マージ済み」と確かめられた場合だけ（リモートのブランチはマージ時に消える）
- 未コミットの変更があると止まる。その場合は中身を確かめてから判断する（`--force` は内容を捨てるので、人に確認してから使う）
- worktree の中の AI の Chat も一緒に止まる。続けて使う予定があるときは消さない
- マージせずに閉じた Issue の worktree は、人に確認してから消す
- `Filename too long` で消せないときは、ビルドの出力のパスが長すぎるのが原因。`git worktree prune` のあと、空のフォルダを `robocopy <空のフォルダ> <worktree> /MIR` でミラーして中身を消し、フォルダを削除する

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
