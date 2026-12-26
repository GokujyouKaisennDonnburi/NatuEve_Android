# 開発の進め方

前提条件と守るべきルールは [project-rules.md](./project-rules.md) を参照。

## ビルドの種類（flavor × build type）

アプリは「接続先（flavor）」と「ビルドの種類（build type）」の組み合わせで 5 通りに作り分ける（`devRelease` は作れないようにしている）。

|  | debug（開発中に動かす版） | release（配布する版） |
|---|---|---|
| **dev**（手元の PC の API につなぐ。Android Studio の既定） | **devDebug ← 普段の開発** | （作成不可） |
| **stg**（検証用サーバーにつなぐ。CI でも使用） | stgDebug | stgRelease |
| **prod**（本番サーバーにつなぐ） | prodDebug | **prodRelease ← 利用者に配る版** |

| flavor | applicationId | API | Web | Supabase |
|---|---|---|---|---|
| dev | `org.natuportal.natueve.dev` | http://localhost:8085（既定） | http://localhost:3000（既定） | https://mxtjfurilkrewjdwslxl.supabase.co（既定） |
| stg | `org.natuportal.natueve.stg` | https://natueve-api-stg.natuportal.org | https://natueve-web-stg.natuportal.org | https://mxtjfurilkrewjdwslxl.supabase.co |
| prod | `org.natuportal.natueve` | https://natueve-api.natuportal.org | https://natueve-web.natuportal.org | https://tpszowxdhvthxyqorvwr.supabase.co |

- applicationId が違うので、dev・stg・prod は同じ端末に 3 つとも入れられる。
- 接続先 URL は公開値なので、flavor ごとの設定に直接書く。
- `dev` は `local.properties` で接続先を上書きできる（`dev.apiBaseUrl` / `dev.webBaseUrl` / `dev.supabaseUrl`）。端末から PC につなぐ方法は `adb reverse` を使い、`http` は `dev` の `localhost` だけ許可する。
- 検証環境のデータで見たいときは `stgDebug` を選ぶ。

### Supabase の公開キー

- 公開キー（publishable key）は `local.properties` に書く。`local.properties` は Git に入れない。
- prod の公開キーは環境変数 `SUPABASE_PROD_PUBLISHABLE_KEY` でも渡せる（GitHub Actions 用。両方あれば環境変数を使う）。
- 項目名は `local.properties.example` を参照する（`supabase.dev.publishableKey` / `supabase.stg.publishableKey` / `supabase.prod.publishableKey`）。
- 公開キーが空でも **debug はビルドできる**。
- **prodRelease だけは、公開キーが空だとビルドを失敗させる。** 空のままでは、ログインできないアプリを利用者に配ってしまうため。
- service_role キー、署名鍵、NatuEve_API 側のシークレットは、アプリにも Git にも入れない。

### 署名

- release は、鍵の環境変数が無ければ未署名でビルドされる。署名するのは prodRelease だけ。
- Play に出す署名付きの AAB は、GitHub Actions の Release ワークフローで作る。バージョンの上げ方と手順は [release.md](./release.md)。

## AI との分担（GitHub Issue × Orca）

| 担当 | やること |
|---|---|
| 計画担当（main の Chat に常駐） | Issue を書く、担当 AI を起動する、質問に答える、PR をレビューし、OK ならマージする。コードは書かない |
| 担当 AI（Antigravity / opencode / Claude Code） | Issue の内容を実装し、PR を出して、計画担当に報告する |
| 人 | 方針の判断、仕様で決まっていないことへの回答 |

Orca の具体的な使い方は [orca-guide.md](./orca-guide.md)、コミット・PR・マージの規約は [contributing.md](./contributing.md) を参照。

- **GitHub Issue が仕様の正本。** 作業内容・完了条件・禁止事項は Issue に書く。途中で方針が変わったら Issue に追記する。
- **Orca は実行と連絡に使う。** 担当 AI の起動、進み具合の確認、質問とその回答を Orca で行う。

### 1 Issue = 1 worktree = 1 担当 AI

- Issue ごとに worktree（`issue-N`）を作り、担当 AI を 1 つ割り当てる。
- 担当 AI はその worktree で `issue/<番号>` ブランチを切り、実装し、PR を出す。main で直接作業しない。
- 1 つの worktree を複数の AI が同時に触らない。
- 担当 AI を交代するとき（トークン切れなど）は、前の担当を止めてから、同じ worktree で次の AI を起動する。
  Issue と、それまでの作業内容（コミット・PR・報告）を引き継ぎに使う。
- 依存の無い Issue は並行して進めてよい（同時に 4 つ程度まで）。

### 担当 AI の選び方

普段は Antigravity、トークンが少なくなったら opencode の DeepSeek Free、次に Claude Sonnet に交代する。
モデルと思考レベルの指定は [orca-guide.md](./orca-guide.md#担当-ai-の選び方) を参照。

### Issue のタイトル

`難度：高|中|低：タスク：内容` の形で書く。
