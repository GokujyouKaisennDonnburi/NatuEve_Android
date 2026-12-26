# ADR-0006: stg / prod の flavor と公開キーの扱い

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #8, #14, PR #17, ADR-0009

## コンテキストと課題

検証用（stg）と本番用（prod）の 2 つの環境につなぎ、同じ端末に両方入れたい。Supabase の公開キーは Git に入れられないが、キーを持たない開発者や CI でも debug はビルドしたい。

## 決定

product flavor `stg` / `prod`（次元は `environment`）で分ける。stg は `applicationIdSuffix = ".stg"` とアプリ名「なちゅいべ stg」。API・Web・Supabase の URL は公開値なので flavor ごとに `BuildConfig` へ直接書く。Supabase の公開キーは `local.properties`（`supabase.stg.publishableKey` / `supabase.prod.publishableKey`）から読んで `BuildConfig` に入れる。**キーが空でも debug は通し、prodRelease だけキーが空ならビルドを失敗させる**（`validateProdReleaseSupabaseKey`）。

## 理由

- applicationId が違うので、stg と prod を同じ端末に同時に入れられる（#8）。
- URL は公開値で、秘密にする意味が無い。キーは `local.properties` に置けば Git に入らない。service_role キーは公開キーとは別物で、アプリにも Git にも入れない。
- debug は、キーが無くても開発と CI（Secrets を使わない）でビルドできるように通す。
- prodRelease だけ失敗させるのは、キーが空のままログインできないアプリを利用者に配ってしまうのを防ぐため。エラー文は「`supabase.prod.publishableKey` is empty in `local.properties`」と、原因と直し方が分かるものにした。

## 影響（結果）

### 良い影響
- 秘密情報が Git に入らない。
- CI が公開キー無しで stgDebug をビルドできる。

### トレードオフ・制約
- prodRelease を作るには、手元の `local.properties` に本物のキーが要る（#14 は人の作業）。
- stgRelease や prodDebug は、キーが空でもビルドできてしまう。空のキーでは、その版でログインできない。
- release は R8 を有効にした未署名のビルド。署名は今回の範囲外。

## 検討した代替案

- **キーを `build.gradle.kts` や Git に書く**: 秘密情報を Git に入れない原則に反する / 不採用。
- **キーが空ならすべてのビルドを失敗させる**: キーを持たない開発者や CI が debug をビルドできない / 不採用。
- **flavor を使わず build type だけで分ける**: 同じ端末に stg と prod を両方入れられない / 不採用。
