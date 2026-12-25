param(
    [switch]$SadeceSunucu,
    [string]$DataDirectory = (Join-Path $PSScriptRoot 'data'),
    [ValidateRange(1024, 65535)]
    [int]$BackendPort = 16060
)

$ErrorActionPreference = 'Stop'
$db = Join-Path $PSScriptRoot 'postgres'
$DataDirectory = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($DataDirectory)
$pgData = Join-Path $DataDirectory 'postgres'
$inbox = Join-Path $DataDirectory 'test-kutusu'
$backendJar = Join-Path $PSScriptRoot 'guvenli-ileti-yerel.jar'
$installedJava = Join-Path $env:ProgramFiles 'Java/jdk-23/bin/java.exe'
$java = if ($env:JAVA_HOME) {
    Join-Path $env:JAVA_HOME 'bin/java.exe'
} elseif (Test-Path -LiteralPath $installedJava -PathType Leaf) {
    $installedJava
} else {
    'java.exe'
}
if (!(Get-Command $java -ErrorAction SilentlyContinue)) {
    throw 'Java 17 veya daha yeni bir JDK kurun ve JAVA_HOME degerini ayarlayin.'
}

function Install-PendingJar([string]$Path) {
    $pending = "$Path.pending"
    if (Test-Path -LiteralPath $pending -PathType Leaf) {
        Move-Item -LiteralPath $pending -Destination $Path -Force
    }
}

$cluster = Join-Path $pgData 'pgdata'
if (Test-Path (Join-Path $cluster 'PG_VERSION')) {
    & (Join-Path $db 'runtime/bin/pg_ctl.exe') status -D $cluster | Out-Null
    if ($LASTEXITCODE -ne 3) {
        throw 'Yerel veritabani zaten acik veya durumu kontrol edilemedi.'
    }
}
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, $BackendPort)
try {
    $listener.Start()
} catch [Net.Sockets.SocketException] {
    if ($BackendPort -ne 16060) { throw }
    $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
    $listener.Start()
    $BackendPort = $listener.LocalEndpoint.Port
} finally { $listener.Stop() }
$base = "http://127.0.0.1:$BackendPort"

Install-PendingJar $backendJar
Install-PendingJar (Join-Path $PSScriptRoot 'Windows-Istemci/app/kripto_frontend-1.0-SNAPSHOT.jar')

New-Item -ItemType Directory -Path $inbox -Force | Out-Null
foreach ($file in @('Ayse.txt', 'Deniz.txt', 'Admin1.txt')) {
    $path = Join-Path $inbox $file
    if (!(Test-Path -LiteralPath $path)) { New-Item -ItemType File -Path $path | Out-Null }
}

$server = $null
$dbStarted = $false
try {
    Write-Host 'Yerel PostgreSQL baslatiliyor. Ilk acilis biraz surebilir.'
    & (Join-Path $db 'db.ps1') start -DataDirectory $pgData -Port 56432 -Java $java
    $dbStarted = $true
    $passwordFile = Join-Path $pgData 'db-password.txt'
    $driver = Join-Path $db 'lib/postgresql.jar'
    $tool = Join-Path $db 'DbTool.java'
    & $java -cp $driver $tool 56432 $passwordFile init (Join-Path $db 'accounts.sql')
    if ($LASTEXITCODE -ne 0) { throw 'Yerel hesap semasi hazirlanamadi.' }

    $env:LOCAL_DB_PASSWORD = (Get-Content -LiteralPath $passwordFile -Raw).Trim()
    $demoSheet = Join-Path $DataDirectory 'Demo-Hesaplari.txt'
    & $java '-Dloader.main=com.guvenliileti.kripto.service.impl.LocalDemoSetup' -cp $backendJar org.springframework.boot.loader.launch.PropertiesLauncher $demoSheet
    if ($LASTEXITCODE -ne 0) { throw 'Yerel demo hesaplari hazirlanamadi.' }
    $env:SPRING_PROFILES_ACTIVE = 'LOCAL'
    $env:LOCAL_DB_PORT = '56432'
    $env:LOCAL_BACKEND_PORT = [string]$BackendPort
    $env:APP_SMS_MODE = 'local'
    $env:DEMO_INBOX_DIRECTORY = $inbox
    $sha256 = [Security.Cryptography.SHA256]::Create()
    try {
        $bytes = [Text.Encoding]::UTF8.GetBytes("guvenli-ileti-yerel:$env:LOCAL_DB_PASSWORD")
        $env:LOCAL_AUTH_SECRET = [Convert]::ToBase64String($sha256.ComputeHash($bytes))
    } finally { $sha256.Dispose() }
    $server = Start-Process -FilePath $java -ArgumentList ('-jar "{0}"' -f $backendJar) -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $DataDirectory 'backend.log') `
        -RedirectStandardError (Join-Path $DataDirectory 'backend-error.log')

    $ready = $false
    $deadline = (Get-Date).AddSeconds(60)
    while ((Get-Date) -lt $deadline -and !$server.HasExited) {
        try {
            $status = Invoke-RestMethod -Uri "$base/actuator/health" -TimeoutSec 2
            if ($status.status -eq 'UP') { $ready = $true; break }
        } catch {
            Start-Sleep -Seconds 1
        }
    }
    if (!$ready) { throw "Arka uc acilamadi. Gunluk: $(Join-Path $DataDirectory 'backend.log')" }

    Write-Host "Yerel arka uc hazir: $base"
    Write-Host "Bu bilgisayarda uretilen demo parolalari: $demoSheet"
    Write-Host "Yerel test kutusu: $inbox"
    if ($SadeceSunucu) {
        Write-Host 'Durdurmak icin Ctrl+C.'
        while (!$server.HasExited) { Start-Sleep -Seconds 1 }
        throw 'Yerel arka uc beklenmedik sekilde durdu.'
    }

    $env:KRIPTO_BACKEND_URL = $base
    $desktop = Join-Path $PSScriptRoot 'Windows-Istemci/GuvenliIleti.exe'
    Start-Process -FilePath $desktop -Wait
} finally {
    if ($server -and !$server.HasExited) { Stop-Process -Id $server.Id -ErrorAction SilentlyContinue }
    if ($dbStarted) { & (Join-Path $db 'db.ps1') stop -DataDirectory $pgData -Port 56432 -Java $java }
}
