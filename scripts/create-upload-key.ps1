<#
.SYNOPSIS
Play に出すときのアップロード鍵を作り、GitHub の Environment「production」の Secret に登録する。

.DESCRIPTION
人が 1 回だけ実行する。手順は docs/release.md、理由は ADR-0014。
鍵とパスワードは一時フォルダとメモリの中だけで扱い、最後に必ず一時フォルダを消す。
値は画面・コマンドの引数・履歴に出さない。登録した値は GitHub からも読み出せない。

.PARAMETER DryRun
GitHub に一切つながず、鍵の作成・受け渡しの確認・後片付けだけを試す。

.PARAMETER Replace
登録済みの鍵を新しい鍵で置き換える。最初の提出の後は、Play Console でアップロード鍵のリセットも必要。

.EXAMPLE
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-upload-key.ps1 -DryRun
#>
[CmdletBinding()]
param(
    [switch]$DryRun,
    [switch]$Replace
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Stop'

$repository = 'GokujyouKaisennDonnburi/NatuEve_Android'
$environmentName = 'production'
$keystoreSecret = 'ANDROID_KEYSTORE_BASE64'
$passwordSecret = 'ANDROID_KEYSTORE_PASSWORD'
# release.yml の ANDROID_KEY_ALIAS と同じ値にする
$keyAlias = 'upload'
$temporaryPrefix = 'natueve-upload-key-'

# 外部コマンドを実行する。秘密の値は引数ではなく、標準入力か子プロセスだけの環境変数で渡す。
# PowerShell 5.1 のパイプは末尾に改行を足すので使わず、標準入力にバイト列をそのまま書く。
function Invoke-Tool {
    param(
        [string]$Path,
        [string]$Arguments,
        [hashtable]$Environment = @{},
        [byte[]]$InputBytes = [byte[]]@()
    )

    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $Path
    $startInfo.Arguments = $Arguments
    $startInfo.UseShellExecute = $false
    $startInfo.RedirectStandardInput = $true
    $startInfo.RedirectStandardOutput = $true
    $startInfo.RedirectStandardError = $true
    # 通信の内容を出す設定が残っていても、無効にして実行する
    $startInfo.EnvironmentVariables['GH_DEBUG'] = ''
    $startInfo.EnvironmentVariables['GH_PROMPT_DISABLED'] = '1'
    foreach ($name in $Environment.Keys) {
        $startInfo.EnvironmentVariables[$name] = $Environment[$name]
    }

    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $startInfo
    $started = $false
    try {
        $started = $process.Start()
        $stdout = $process.StandardOutput.ReadToEndAsync()
        $stderr = $process.StandardError.ReadToEndAsync()
        try {
            if ($InputBytes.Length -gt 0) {
                $process.StandardInput.BaseStream.Write($InputBytes, 0, $InputBytes.Length)
                $process.StandardInput.BaseStream.Flush()
            }
            $process.StandardInput.Close()
        } catch [System.IO.IOException] {
            # 相手が先に終わった場合。下の終了コードで失敗として扱う
            Write-Verbose '標準入力を最後まで渡せませんでした。'
        }
        # 引数なしの WaitForExit は Ctrl+C でも戻らないので、短く区切って待つ
        while (-not $process.WaitForExit(200)) { }
        return [pscustomobject]@{
            ExitCode = $process.ExitCode
            StdOut   = $stdout.Result
            StdErr   = $stderr.Result
        }
    } finally {
        # 中断したときに子プロセスを残さない（鍵のファイルを開いたままだと消せない）
        if ($started -and -not $process.HasExited) {
            $process.Kill()
            [void]$process.WaitForExit(5000)
        }
        $process.Dispose()
    }
}

function Invoke-CheckedTool {
    param(
        [string]$Description,
        [string]$Path,
        [string]$Arguments,
        [hashtable]$Environment = @{},
        [byte[]]$InputBytes = [byte[]]@()
    )

    $result = Invoke-Tool -Path $Path -Arguments $Arguments -Environment $Environment -InputBytes $InputBytes
    if ($result.ExitCode -ne 0) {
        throw "${Description}に失敗しました（終了コード $($result.ExitCode)）。$($result.StdErr.Trim())"
    }
    return $result.StdOut
}

function Find-Tool {
    param([string]$Name, [string]$Fallback, [string]$Hint)

    $command = Get-Command -Name $Name -CommandType Application -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($null -ne $command) { return $command.Path }
    if ($Fallback -and (Test-Path -LiteralPath $Fallback)) { return $Fallback }
    throw "$Name が見つかりません。$Hint"
}

function Get-Sha256 {
    param([byte[]]$Bytes)

    $sha256 = [System.Security.Cryptography.SHA256]::Create()
    try {
        return [System.BitConverter]::ToString($sha256.ComputeHash($Bytes)).Replace('-', '')
    } finally {
        $sha256.Dispose()
    }
}

# 記号や改行を含まない、256 bit のランダムなパスワード（16 進の 64 文字）
function New-RandomPassword {
    $bytes = New-Object byte[] 32
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $random.GetBytes($bytes)
    } finally {
        $random.Dispose()
    }
    return [System.BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
}

# gh に渡すのと同じ方法で別のプロセスに渡し、届いたバイト列が元の値と同じか
# （末尾の改行や先頭の BOM が混ざらないか）を、長さとハッシュで確かめる
function Assert-SecretDelivery {
    param([string]$Name, [string]$Value)

    if ($Value -notmatch '\A[A-Za-z0-9+/=]+\z') {
        throw "$Name に改行などの余分な文字が混ざっています。"
    }
    $receiver = @'
$in = [Console]::OpenStandardInput()
$memory = New-Object IO.MemoryStream
$in.CopyTo($memory)
$bytes = $memory.ToArray()
$hash = [BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($bytes)).Replace('-', '')
[Console]::Out.Write("$($bytes.Length):$hash")
'@
    $encoded = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($receiver))
    $bytes = [System.Text.Encoding]::ASCII.GetBytes($Value)
    $powershell = (Get-Process -Id $PID).Path
    $received = Invoke-CheckedTool -Description '値の受け渡しの確認' -Path $powershell `
        -Arguments "-NoProfile -NonInteractive -EncodedCommand $encoded" -InputBytes $bytes
    if ($received -ne "$($bytes.Length):$(Get-Sha256 -Bytes $bytes)") {
        throw "$Name が別のプロセスに正しく渡りませんでした（改行や BOM が混ざった可能性があります）。"
    }
}

# 保護されていない Environment に鍵を入れないように、docs/release.md の設定になっているかを確かめる（読み取りだけ）
function Assert-ProtectedEnvironment {
    param([string]$Gh)

    $path = "repos/$repository/environments/$environmentName"
    $settings = Invoke-CheckedTool -Description "Environment「$environmentName」の確認（まだ無いときは docs/release.md の手順で先に作る）" -Path $Gh `
        -Arguments "api $path" | ConvertFrom-Json
    $problems = @()
    if ($settings.can_admins_bypass -ne $false) {
        $problems += '管理者の迂回が有効です。'
    }
    $reviewerRules = @($settings.protection_rules | Where-Object {
            $_.type -eq 'required_reviewers' -and @($_.reviewers).Count -gt 0
        })
    if ($reviewerRules.Count -eq 0) {
        $problems += '承認者（Required reviewers）が設定されていません。'
    }
    $branchPolicy = $settings.deployment_branch_policy
    if ($null -eq $branchPolicy -or -not $branchPolicy.custom_branch_policies) {
        $problems += '使えるブランチが main だけに絞られていません。'
    } else {
        $policies = Invoke-CheckedTool -Description '使えるブランチの確認' -Path $Gh `
            -Arguments "api $path/deployment-branch-policies" | ConvertFrom-Json
        $allowed = @($policies.branch_policies)
        if ($allowed.Count -ne 1 -or $allowed[0].name -ne 'main' -or $allowed[0].type -ne 'branch') {
            $problems += '使えるブランチが main だけに絞られていません。'
        }
    }
    if ($problems.Count -gt 0) {
        throw "Environment「$environmentName」の設定が足りません: $($problems -join ' ') docs/release.md の手順で直してください。"
    }
}

function Get-RegisteredSecretName {
    param([string]$Gh)

    $secrets = Invoke-CheckedTool -Description '登録済みの Secret の確認' -Path $Gh `
        -Arguments "secret list --repo $repository --env $environmentName --json name" | ConvertFrom-Json
    return @($secrets | ForEach-Object { $_.name })
}

function Remove-TemporaryDirectory {
    param([string]$Path)

    # ウイルス対策ソフトなどが一時的に開いていることがあるので、少し待ってやり直す
    foreach ($attempt in 1..10) {
        if (-not (Test-Path -LiteralPath $Path)) { return }
        Remove-Item -LiteralPath $Path -Recurse -Force -ErrorAction SilentlyContinue
        if (-not (Test-Path -LiteralPath $Path)) { return }
        Start-Sleep -Milliseconds 300
    }
    throw "一時フォルダを消せませんでした。鍵が入っているので、必ず手で消してください: $Path"
}

$exitCode = 1
$temporaryRoot = [System.IO.Path]::GetTempPath()
$temporaryDirectory = Join-Path $temporaryRoot ($temporaryPrefix + [guid]::NewGuid().ToString('N'))
$originalInputEncoding = $null
# 登録の開始と完了。中断や通信エラーで、鍵とパスワードの組がそろわなくなった可能性を finally で判断する
$registrationStarted = $false
$registeredCount = 0
$password = $null
$keystoreBase64 = $null

try {
    # .NET Framework は、標準入力の文字コードが BOM 付き UTF-8 だと、渡す値の先頭に BOM を足す。BOM なしに変えて防ぐ
    try {
        $originalInputEncoding = [Console]::InputEncoding
        [Console]::InputEncoding = New-Object System.Text.UTF8Encoding($false)
    } catch [System.IO.IOException] {
        # コンソールが無い場合。BOM が混ざれば Assert-SecretDelivery で止まる
        $originalInputEncoding = $null
    }

    $leftovers = @(Get-ChildItem -LiteralPath $temporaryRoot -Directory -Filter "$temporaryPrefix*")
    if ($leftovers.Count -gt 0) {
        throw "前回の一時フォルダが残っています。鍵が入っている可能性があるので、消してからやり直してください: $($leftovers.FullName -join ', ')"
    }

    $javaHomeKeytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/keytool.exe' } else { '' }
    $keytool = Find-Tool -Name 'keytool' -Fallback $javaHomeKeytool -Hint 'JDK 17 を入れて PATH を通してください。'

    if ($DryRun) {
        Write-Host '試すモード: GitHub には登録しません。'
    } else {
        $gh = Find-Tool -Name 'gh' -Fallback '' -Hint 'GitHub CLI を入れて gh auth login を実行してください。'
        Assert-ProtectedEnvironment -Gh $gh
        $existing = @(Get-RegisteredSecretName -Gh $gh |
                Where-Object { $_ -eq $keystoreSecret -or $_ -eq $passwordSecret })
        if ($existing.Count -gt 0) {
            if (-not $Replace) {
                throw "すでに登録されています: $($existing -join ', ')。上書きしません。置き換えるときは docs/release.md を読んでから -Replace を付けてください。"
            }
            Write-Host '登録済みの鍵を置き換えます。前の鍵は取り戻せません。'
            Write-Host '最初の提出の後なら、Play Console でアップロード鍵のリセットを申請するまで提出できなくなります。'
            if ((Read-Host '続けるなら REPLACE と入力') -cne 'REPLACE') {
                throw '中止しました。登録済みの鍵は変わっていません。'
            }
        }
    }

    [void](New-Item -ItemType Directory -Path $temporaryDirectory)
    $keystorePath = Join-Path $temporaryDirectory 'upload.p12'
    $password = New-RandomPassword
    $keytoolEnvironment = @{ NATUEVE_KEYSTORE_PASSWORD = $password }
    $keystoreArguments = "-J-Duser.language=en -keystore `"$keystorePath`" -storetype PKCS12 " +
        "-storepass:env NATUEVE_KEYSTORE_PASSWORD -alias $keyAlias"

    # Play の条件は RSA 2048 bit 以上、有効期間は 25 年以上がすすめられている。4096 bit・30 年にする
    [void](Invoke-CheckedTool -Description '鍵の作成' -Path $keytool -Environment $keytoolEnvironment `
            -Arguments ("-genkeypair $keystoreArguments -keyalg RSA -keysize 4096 -validity 10950 " +
                '-dname "CN=NatuEve Android Upload Key"'))
    $details = Invoke-CheckedTool -Description '作った鍵の確認' -Path $keytool `
        -Environment $keytoolEnvironment -Arguments "-list -v $keystoreArguments"
    if ($details -notmatch 'SHA256:\s*([0-9A-F]{2}(:[0-9A-F]{2}){31})') {
        throw '作った鍵の証明書を確かめられませんでした。'
    }
    $fingerprint = $Matches[1]
    Write-Host '鍵を作りました（RSA 4096 bit、30 年）。'

    $keystoreBase64 = [Convert]::ToBase64String([System.IO.File]::ReadAllBytes($keystorePath))
    Assert-SecretDelivery -Name $keystoreSecret -Value $keystoreBase64
    Assert-SecretDelivery -Name $passwordSecret -Value $password
    Write-Host '値の末尾に改行などが混ざらずに渡ることを確かめました。'

    if (-not $DryRun) {
        $secrets = @(
            @{ Name = $keystoreSecret; Value = $keystoreBase64 },
            @{ Name = $passwordSecret; Value = $password }
        )
        $registrationStarted = $true
        foreach ($secret in $secrets) {
            [void](Invoke-CheckedTool -Description "$($secret.Name) の登録" -Path $gh `
                    -Arguments "secret set $($secret.Name) --repo $repository --env $environmentName" `
                    -InputBytes ([System.Text.Encoding]::ASCII.GetBytes($secret.Value)))
            $registeredCount++
            Write-Host "$($secret.Name) を登録しました。"
        }
    }

    # 証明書のフィンガープリントは公開してよい値（AAB にも入る）。Play Console の表示と見比べるために出す
    Write-Host "アップロード証明書の SHA-256: $fingerprint"
    $exitCode = 0
} catch {
    Write-Host "失敗: $($_.Exception.Message)" -ForegroundColor Red
} finally {
    $password = $null
    $keystoreBase64 = $null
    if ($null -ne $originalInputEncoding) {
        [Console]::InputEncoding = $originalInputEncoding
    }
    # Ctrl+C の後は Write-Host が例外になり、残りの後片付けが飛ぶことがあるので、[Console] に直接書く
    try {
        Remove-TemporaryDirectory -Path $temporaryDirectory
        [Console]::WriteLine('一時フォルダが残っていないことを確かめました。')
    } catch {
        $exitCode = 1
        [Console]::WriteLine($_.Exception.Message)
    }
    # gh が失敗を返しても、GitHub には届いていることがある。完了を確かめられたもの以外は、そろっていないとみなす
    if ($registrationStarted -and $registeredCount -lt 2) {
        [Console]::WriteLine('警告: 登録の途中で止まりました。鍵とパスワードの組がそろっていない可能性があります。-Replace を付けてやり直してください。')
    }
}

exit $exitCode
