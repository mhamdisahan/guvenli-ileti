@echo off
setlocal
set "KRIPTO_DOWNLOADER_FILE=%~f0"
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -STA -Command "$p=$env:KRIPTO_DOWNLOADER_FILE; $s=[IO.File]::ReadAllText($p); $m=':__POWERSHELL__'; $i=$s.LastIndexOf($m); if($i -lt 0){throw 'Downloader payload is missing.'}; [ScriptBlock]::Create($s.Substring($i+$m.Length)).Invoke()"
set "EXIT_CODE=%ERRORLEVEL%"
endlocal & exit /b %EXIT_CODE%
:__POWERSHELL__
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.IO.Compression.FileSystem

$backendUrl = $env:KRIPTO_BACKEND_URL
if ([string]::IsNullOrWhiteSpace($backendUrl)) {
    $backendUrl = Read-Host 'Guvenli Ileti sunucu adresi (https://...)'
}
$address = [Uri]$backendUrl.Trim()
if (!$address.IsAbsoluteUri -or $address.UserInfo -or $address.Query -or $address.Fragment -or
    $address.AbsolutePath -ne '/' -or
    ($address.Scheme -ne 'https' -and !($address.Scheme -eq 'http' -and $address.IsLoopback))) {
    throw 'Gecerli bir HTTPS sunucu adresi girin.'
}
$backendUrl = $address.GetLeftPart([UriPartial]::Authority)
$downloadUri = $backendUrl + '/kripto/versiyon/download'

$dialog = New-Object System.Windows.Forms.SaveFileDialog
$dialog.Title = 'Guncel GuvenliIleti surumunu kaydet'
$dialog.FileName = 'GuvenliIleti.zip'
$dialog.DefaultExt = 'zip'
$dialog.AddExtension = $true
$dialog.Filter = 'ZIP arsivi (*.zip)|*.zip'
if ($dialog.ShowDialog() -ne [System.Windows.Forms.DialogResult]::OK) {
    exit 0
}

$tempFile = Join-Path ([IO.Path]::GetDirectoryName($dialog.FileName)) ('.GuvenliIleti-' + [Guid]::NewGuid().ToString('N') + '.part')
try {
    Write-Host 'Guncelleme dosyasi indiriliyor. Lutfen bu pencereyi kapatmayin...'
    $ProgressPreference = 'Continue'
    Invoke-WebRequest -Uri $downloadUri -OutFile $tempFile -UseBasicParsing -ErrorAction Stop

    $archive = [System.IO.Compression.ZipFile]::OpenRead($tempFile)
    try {
        $hasAppFolder = $false
        foreach ($entry in $archive.Entries) {
            if ($entry.FullName -eq 'GuvenliIleti/' -or $entry.FullName.StartsWith('GuvenliIleti/')) {
                $hasAppFolder = $true
                break
            }
        }
        if (-not $hasAppFolder) {
            throw 'Indirilen arsivde GuvenliIleti klasoru bulunamadi.'
        }
    }
    finally {
        $archive.Dispose()
    }

    Move-Item -LiteralPath $tempFile -Destination $dialog.FileName -Force
    [System.Windows.Forms.MessageBox]::Show(('Indirme tamamlandi. Dosya kaydedildi:' + [Environment]::NewLine + $dialog.FileName + [Environment]::NewLine + [Environment]::NewLine + 'Kullanmak icin ZIP arsivini acin.'), 'Indirme tamamlandi', 'OK', 'Information') | Out-Null
    exit 0
}
catch {
    if (Test-Path -LiteralPath $tempFile) {
        Remove-Item -LiteralPath $tempFile -Force -ErrorAction SilentlyContinue
    }
    [System.Windows.Forms.MessageBox]::Show(('Indirme basarisiz:' + [Environment]::NewLine + $_.Exception.Message), 'Guncelleme indirilemedi', 'OK', 'Error') | Out-Null
    exit 1
}
