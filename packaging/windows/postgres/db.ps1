param(
    [ValidateSet('start', 'test', 'stop')]
    [string]$Action = 'start',
    [ValidateRange(1024, 65535)]
    [int]$Port = 55432,
    [string]$DataDirectory = (Join-Path $PSScriptRoot 'data'),
    [string]$Java = $(if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { 'java.exe' })
)

$ErrorActionPreference = 'Stop'
$DataDirectory = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($DataDirectory)
$cluster = Join-Path $DataDirectory 'pgdata'
$passwordFile = Join-Path $DataDirectory 'db-password.txt'
$pgCtl = Join-Path $PSScriptRoot 'runtime/bin/pg_ctl.exe'
$initDb = Join-Path $PSScriptRoot 'runtime/bin/initdb.exe'
$driver = Join-Path $PSScriptRoot 'lib/postgresql.jar'

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program returned exit code $LASTEXITCODE." }
}

if ($Action -eq 'stop') {
    if (Test-Path (Join-Path $cluster 'PG_VERSION')) {
        & $pgCtl status -D $cluster | Out-Null
        if ($LASTEXITCODE -eq 0) { Invoke-Checked $pgCtl @('stop', '-D', $cluster, '-m', 'fast', '-w') }
        elseif ($LASTEXITCODE -ne 3) { throw 'Cannot check PostgreSQL status.' }
    }
    return
}

if ($Action -eq 'start') {
    New-Item -Path $DataDirectory -ItemType Directory -Force | Out-Null
    if (!(Test-Path (Join-Path $cluster 'PG_VERSION'))) {
        if (!(Test-Path $passwordFile)) {
            $random = [Security.Cryptography.RandomNumberGenerator]::Create()
            try {
                $bytes = New-Object byte[] 32
                $random.GetBytes($bytes)
                [IO.File]::WriteAllText($passwordFile, [Convert]::ToBase64String($bytes))
            } finally { $random.Dispose() }
        }
        Invoke-Checked $initDb @('-D', $cluster, '-U', 'guvenli_ileti', '--encoding=UTF8',
            '--locale=C', '--auth=scram-sha-256', "--pwfile=$passwordFile")
    }
    & $pgCtl status -D $cluster | Out-Null
    if ($LASTEXITCODE -eq 3) {
        Invoke-Checked $pgCtl @('start', '-D', $cluster, '-l', (Join-Path $DataDirectory 'postgres.log'),
            '-o', "-p $Port -h 127.0.0.1", '-w')
    } elseif ($LASTEXITCODE -ne 0) { throw 'Cannot check PostgreSQL status.' }
}

$mode = if ($Action -eq 'start') { 'init' } else { 'test' }
$sqlFile = if ($Action -eq 'start') { 'schema.sql' } else { 'smoke-test.sql' }
Invoke-Checked $Java @('-cp', $driver, (Join-Path $PSScriptRoot 'DbTool.java'),
    "$Port", $passwordFile, $mode, (Join-Path $PSScriptRoot $sqlFile))
if ($Action -eq 'start') {
    Write-Output "Ready: jdbc:postgresql://127.0.0.1:$Port/guvenli_ileti (user: guvenli_ileti)"
}
