# Play に出す手順（人向け）

署名付きの AAB を GitHub Actions で作り、Play Console に手で提出する。理由は [ADR-0014](./adr/0014-play-release-signing.md)、Secret の一覧は [github-settings.md](./github-settings.md)。

- **鍵の登録と Environment の設定は人が行う。** AI に本物の鍵・パスワード・公開キーを渡さない。
- **Environment の設定と Secret の登録には、リポジトリの管理者（admin）の権限が要る**（公式: [Environment](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments)、[Secret](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets)）。
- 鍵・パスワード・公開キーを、Git・Issue・PR・チャットに貼らない。
- Play Console のメニューの名前は 2026-12-27 に公式ヘルプで確かめた。画面が違うときは、公式ヘルプを見る。

## 1. 最初の 1 回だけ: GitHub の準備

必ずこの順番で行う。**Environment を作る前にワークフローを動かさない**（保護の無い `production` が自動で作られるため）。

### 1-1. Environment `production` を作る

リポジトリの Settings → Environments → New environment で `production` を作り、次のとおりに設定する（NatuEve_API の `production` と同じ）。

| 設定 | 値 |
|---|---|
| Required reviewers | 有効。NatuEve_API と同じ 6 人（全メンバー） |
| Prevent self-review | NatuEve_API の今の設定に合わせて無効（有効にすると、実行した本人は承認できない） |
| Allow administrators to bypass configured protection rules | **無効** |
| Deployment branches and tags | Selected branches and tags にして、ブランチ `main` だけを足す |

### 1-2. アップロード鍵を作って登録する

Windows の PowerShell で、リポジトリのフォルダから実行する。JDK 17 と、`gh auth login` を済ませた [GitHub CLI](https://cli.github.com/) が要る。

1. まず、登録せずに試す。

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-upload-key.ps1 -DryRun
   ```

2. 「一時フォルダが残っていないことを確かめました。」と出たら、本番を実行する。

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-upload-key.ps1
   ```

3. 最後に出る「アップロード証明書の SHA-256」を控える。公開してよい値で、後で見比べるのに使う。

- 鍵とパスワードは画面に出ず、PC にも残らない。GitHub からも読み出せない。
- 途中で止めるときは Ctrl+C を使う。ウィンドウを閉じる・電源を切るなどで強制終了すると、一時フォルダが残ることがある。次に実行したときに場所が表示されるので、消してからやり直す。

### 1-3. 本番の公開キーを登録する

```powershell
gh secret set SUPABASE_PROD_PUBLISHABLE_KEY --env production --repo GokujyouKaisennDonnburi/NatuEve_Android
```

値はプロンプトに貼る。Supabase の **publishable key** を使い、service_role キーは絶対に入れない。

## 2. 出すたびに: バージョンを上げる

`app/build.gradle.kts` の `defaultConfig` を書き換え、PR でマージする。

| 項目 | 上げ方 |
|---|---|
| `versionCode` | **Play に 1 回でもアップロードしたら、次は必ず 1 増やす**。同じ番号は二度と使えない。戻さない（[公式](https://developer.android.com/studio/publish/versioning)） |
| `versionName` | 利用者に見える番号。`0.1.0` の形で、直しは末尾、機能の追加は真ん中を上げる |

最初の提出は、今の値（`versionCode = 1`）のままでよい。

## 3. 出すたびに: 署名付きの AAB を作る

1. Actions → **Release** → Run workflow で、ブランチが `main` になっていることを確かめて実行する。
2. 承認者が、実行画面の Review deployments で、コミットが出したいものかを見てから承認する。
3. 終わったら Summary の「アップロード証明書の SHA-256」が 1-2 で控えた値と同じことを確かめる。
4. artifact `prod-release-<番号>` をダウンロードする。**3 日で消える**ので、早めに取る。中身は次の 2 つ。
   - `app-prod-release.aab`: Play に出すファイル
   - `mapping.txt`: クラッシュの記録を読める形に戻す対応表。AAB の中にも入っていて Play が自動で使うので、別にアップロードしなくてよい

## 4. 最初の提出（Play Console）

1. Play Console で「アプリを作成」を押し、アプリ名などを入れる。パッケージ名は `org.natuportal.natueve`。**最初にアップロードした後は変えられない。**
2. 「テストとリリース」→「テスト」→「内部テスト」を開き、「テスター」タブでテスターのメーリング リストを作る。
3. 「新しいリリースを作成」を押す。「Play アプリ署名」は、Google が鍵を作る既定のままにする。**自分の鍵をアプリの署名鍵として渡さない。**
4. `app-prod-release.aab` をアップロードし、リリース名とリリースノートを書いて「次へ」→ 内容を確かめて公開を開始する。
5. Play Console の Play アプリ署名のページで、「アップロード鍵の証明書」の SHA-256 が 1-2 で控えた値と同じことを確かめる。

公式ヘルプ: [アプリの作成](https://support.google.com/googleplay/android-developer/answer/9859152?hl=ja)、[内部テスト](https://support.google.com/googleplay/android-developer/answer/9845334?hl=ja)、[リリースの作成](https://support.google.com/googleplay/android-developer/answer/9859348?hl=ja)

## 5. 鍵を失くした・漏れたとき

アップロード鍵は作り直せる。利用者に届くアプリの署名鍵は Google が持っているので、影響しない。

1. 新しい鍵に置き換える。確認で `REPLACE` と入力し、表示された SHA-256 を控える。

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-upload-key.ps1 -Replace
   ```

2. **まだ 1 回も Play に提出していなければ、これで終わり。**
3. 提出したことがあれば、3 の手順で AAB を作り、新しい鍵の証明書（公開してよい値）を取り出す。

   ```powershell
   keytool -printcert -rfc -jarfile app-prod-release.aab > certificate.txt
   ```

   `certificate.txt` の `-----BEGIN CERTIFICATE-----` から `-----END CERTIFICATE-----` までを `upload_certificate.pem` に保存する。
4. Play Console の Play アプリ署名のページにある「アップロード鍵の証明書」で、アップロード鍵のリセットを申請し、`upload_certificate.pem` を渡す（管理者の権限が要る。[公式](https://support.google.com/googleplay/android-developer/answer/9842756?hl=ja)）。
5. 新しい鍵が使えるようになってから、3 で作った AAB を提出する。使えるようになる時期は Play Console の表示で確かめる。

漏れたときは、1 をすぐに行い、4 の申請まで急いで終える。申請が通るまでは、漏れた鍵も Play で有効なままになる。原因（誰の権限で何が読まれたか）も調べる。

## うまくいかないとき

| 症状 | 直し方 |
|---|---|
| ワークフローがスキップされる | `main` 以外で実行している。`main` を選び直す |
| `Missing environment variables: ANDROID_KEYSTORE_PASSWORD` | Secret が足りない。1-2 の登録をやり直す（片方だけあるなら `-Replace`） |
| `keystore password was incorrect` | 鍵とパスワードの組がそろっていない（登録の途中で止まったときなど）。`-Replace` を付けて 1-2 をやり直し、両方を新しくする。提出したことがあれば 5 の 3 以降も行う |
| スクリプトが「登録の途中で止まりました」と警告する | 同上。GitHub には片方だけ届いていることがある |
| `supabase.prod.publishableKey is empty` | 1-3 の公開キーを登録する |
| スクリプトが「すでに登録されています」で止まる | 上書きを防いでいる。本当に置き換えるときだけ 5 を行う |
| スクリプトが「設定が足りません」で止まる | 1-1 の表のとおりに Environment を直す |
