# ADR-0014: Play に出す AAB は、GitHub の Environment に置いたアップロード鍵で GitHub Actions から作る

- ステータス: Accepted
- 日付: 2026-12-27
- 関連: #7, #14, #54, ADR-0006, NatuEve_API の ADR-0040

## コンテキストと課題

Play に出すには、署名した AAB が要る。鍵を失くす・漏らすとアプリを更新できなくなったり、なりすまされたりするので、どの鍵を誰がどこに持つかを決める必要がある。鍵は人の PC に置かない（人の判断、2026-12-27）。リポジトリは公開なので、ワークフローのログと artifact は外の人にも見える。

## 決定

1. **Play App Signing を使う**。利用者に届くアプリの署名鍵は Google が作って保管する。こちらが持つのはアップロード鍵だけにする。
2. **アップロード鍵は GitHub の Environment `production` の Secret に置く**。`production` は NatuEve_API と同じく、`main` だけが使え、承認者（全メンバーの 6 人）の承認が必要で、管理者の迂回は無効にする。
3. **署名付きの AAB は `release.yml` でだけ作る**。手動実行だけで、`main` 以外では動かない。action はコミット SHA で固定し、Gradle のキャッシュは使わない。artifact は AAB と `mapping.txt` だけで、3 日で消す。
4. **Gradle は鍵を環境変数からだけ読む**（`ANDROID_KEYSTORE_FILE`・`ANDROID_KEYSTORE_PASSWORD`・`ANDROID_KEY_ALIAS`）。全部無ければ今までどおり未署名、一部だけなら prodRelease を止める。署名するのは prodRelease だけにする。
5. **鍵は `scripts/create-upload-key.ps1` で人が作る**。作った鍵はその場で登録し、PC からは消す。
6. **applicationId は `org.natuportal.natueve` で確定**（人の判断）。最初の提出の後は変えられない。
7. 最初の提出は人が Play Console で行う。Play への自動アップロードは、この ADR では決めない。

## 理由

- **アップロード鍵だけなら取り返しがつく**: 失くしても漏れても、Play Console で新しい鍵へのリセットを申請できる（[公式](https://support.google.com/googleplay/android-developer/answer/9842756)）。登録した Secret は読み出せず、控えも残さないが、この仕組みがあるので困らない。
- **Environment の Secret は承認されるまで読めない**: 承認が要る Environment では、承認の前のジョブは Secret を読めない（[公式](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments)）。`main` 以外のブランチでワークフローを書き換えても鍵に届かない。
- **パスワードは 1 つ、別名は秘密にしない**: キーストアは PKCS12 で、鍵とキーストアのパスワードを同じにするため、分けて持つ意味が無い。別名（`upload`）を Secret にすると、ログの「upload」という語がすべて伏せ字になり、読めなくなる。
- **SHA での固定**: タグは後から別のコミットに付け替えられる（[公式](https://docs.github.com/en/actions/reference/security/secure-use)）。Secret を使うこのワークフローだけ固定する。
- **キャッシュを使わない**: ほかの実行が書いたものを、署名付きのビルドに混ぜないため。

## 影響（結果）

### 良い影響
- 鍵が PC にも Git にも残らない。誰がいつ承認して作ったかが GitHub に残る。
- 公開キーと鍵を持たない人や CI は、今までどおりビルドできる。

### トレードオフ・制約
- `release.yml` に渡した鍵は、ビルド中に動く Gradle のプラグインからは読める。依存を増やすときの確認（ADR-0008）が前提になる。
- 人の判断で、実行した本人も承認できる設定にした（2026-12-27）。`main` への変更は必ず PR を通るが、PR の承認は 0 人でよいので、承認者 1 人で `release.yml` の変更から承認まで進められる。変更は PR に、承認は実行の履歴に残る。
- キャッシュが無いので、毎回最初からビルドする。
- `production` という Environment が無いままワークフローを動かすと、GitHub が保護の無い Environment を自動で作る（[公式](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments)）。先に人が作る。スクリプトも、保護を確かめてからでないと登録しない。
- ADR-0006 の「署名は今回の範囲外」「本物のキーは `local.properties` に要る」は、この ADR で変わった（公開キーは環境変数 `SUPABASE_PROD_PUBLISHABLE_KEY` でも渡せる）。

## 検討した代替案

- **Google Secret Manager に置く**: NatuEve_API が使用中 / 無料枠の 6 つを使い切っていて、Google Cloud への接続設定も増える。不採用。
- **人の PC に置く**: 設定が要らない / PC の故障や紛失で失くす。人の希望で不採用。
- **リポジトリの Secret に置く**: 設定が簡単 / どのブランチのワークフローからも、承認なしで読める。不採用。
- **アプリの署名鍵も自分たちで持つ**: Play 以外でも同じ署名で配れる / 失くすと更新できなくなる。不採用。
- **一部だけ設定されたときに、すべてのビルドを止める**: 早く気付ける / 署名と関係ない debug や stg のビルドまで止まる。prodRelease だけを止める。
