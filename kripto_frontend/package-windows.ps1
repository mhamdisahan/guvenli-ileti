$ErrorActionPreference = "Stop"

if ($env:OS -ne "Windows_NT") {
    throw "Build this Windows package on Windows with JDK 17 or newer."
}

if (-not $env:JAVA_HOME) {
    throw "JAVA_HOME must point to a JDK 17 or newer installation."
}

$jpackage = Join-Path $env:JAVA_HOME "bin\jpackage.exe"

if (-not (Test-Path -LiteralPath $jpackage)) {
    throw "jpackage was not found: $jpackage"
}

$project = $PSScriptRoot
$target = Join-Path $project "target"
$inputDir = Join-Path $target "dist-input"
$dependenciesDir = Join-Path $target "dist-libs"
$distDir = Join-Path $project "dist"
$packageDir = Join-Path $distDir "portable-x64"
$appImage = Join-Path $packageDir "GuvenliIleti"

# Application icon
$iconFile = Join-Path $project "assets\GuvenliIleti.ico"

if (-not (Test-Path -LiteralPath $iconFile)) {
    throw "Application icon not found: $iconFile"
}

Push-Location $project

try {
    # Maven packaging
    & .\mvnw.cmd -DskipTests clean package dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=$dependenciesDir"

    if ($LASTEXITCODE -ne 0) {
        throw "Maven packaging failed."
    }

    # Prepare input directory
    New-Item -ItemType Directory -Path $inputDir -Force | Out-Null

    $appJar = Join-Path $inputDir "kripto_frontend-1.0-SNAPSHOT.jar"

    Copy-Item -LiteralPath (Join-Path $target "kripto_frontend-1.0-SNAPSHOT.jar") -Destination $appJar -Force

    # Remove module-info.class if present
    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem

    $archive = [System.IO.Compression.ZipFile]::Open(
        $appJar,
        [System.IO.Compression.ZipArchiveMode]::Update
    )

    try {
        $moduleDescriptor = $archive.GetEntry("module-info.class")

        if ($moduleDescriptor) {
            $moduleDescriptor.Delete()
        }
    }
    finally {
        $archive.Dispose()
    }

    # Copy runtime dependencies
    Get-ChildItem -LiteralPath $dependenciesDir -Filter "*.jar" -File |
        Copy-Item -Destination $inputDir -Force

    # Prepare package directory
    New-Item -ItemType Directory -Path $packageDir -Force | Out-Null

    if (Test-Path -LiteralPath $appImage) {
        throw "Package output already exists; move or rename it before building again: $appImage"
    }

    # Create Windows application image
    & $jpackage `
        --type app-image `
        --dest $packageDir `
        --name GuvenliIleti `
        --app-version 1.1.0 `
        --vendor "Guvenli Ileti" `
        --input $inputDir `
        --main-jar "kripto_frontend-1.0-SNAPSHOT.jar" `
        --main-class "com.guvenliileti.kripto_frontend.HelloApplication" `
        --module-path $dependenciesDir `
        --add-modules "java.net.http,javafx.controls" `
        --java-options "--add-modules=javafx.controls" `
        --icon $iconFile

    if ($LASTEXITCODE -ne 0) {
        throw "Windows app image could not be created."
    }

    # Create README
    @'
Güvenli İleti - Windows x64

GuvenliIleti.exe uygulamasını başlatmak için bu klasörün tamamını bilgisayara kopyalayın.
Java veya JavaFX kurmanız gerekmez; çalışma zamanı runtime klasörüne dahildir.

'@ | Set-Content -LiteralPath (Join-Path $appImage "README.txt") -Encoding UTF8

    Write-Host "Package ready: $appImage"
    Write-Host "Application: $(Join-Path $appImage 'GuvenliIleti.exe')"

    # Create portable ZIP
    $archive = Join-Path $distDir "GuvenliIleti-Windows-x64.zip"

    if (Test-Path -LiteralPath $archive) {
        Remove-Item -LiteralPath $archive -Force
    }

    & tar.exe -a -c -f $archive -C $packageDir "GuvenliIleti"

    if ($LASTEXITCODE -ne 0) {
        throw "Portable ZIP could not be created."
    }

    Write-Host "Portable package: $archive"
}
finally {
    Pop-Location
}
