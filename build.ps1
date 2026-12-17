# Dipnot masaüstü: derle, test et, JAR ve (isteğe bağlı) Windows uygulama klasörü üret.
#   .\build.ps1            -> out\ + dist\dipnot.jar, birim testleri
#   .\build.ps1 -App       -> ayrıca dist\app\Dipnot\Dipnot.exe (JDK 14+ ve jpackage gerekir)
param([switch]$App)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

# JDK: önce .jdk\ (taşınabilir), yoksa PATH'teki javac.
$local = Get-ChildItem .jdk -Directory -ErrorAction SilentlyContinue | Select-Object -First 1
$bin = if ($local) { Join-Path $local.FullName "bin" } else { Split-Path (Get-Command javac).Source }
$javac = Join-Path $bin "javac.exe"; $java = Join-Path $bin "java.exe"; $jar = Join-Path $bin "jar.exe"

if (Test-Path out) { Remove-Item -Recurse -Force out }
New-Item -ItemType Directory out | Out-Null
$src = Get-ChildItem src, test -Recurse -Filter *.java | ForEach-Object FullName
& $javac -encoding UTF-8 --release 8 -Xlint:-options -Xlint:-serial -d out @src
if ($LASTEXITCODE) { throw "Derleme başarısız" }

& $java "-Dfile.encoding=UTF-8" -cp out dipnot.Tests
if ($LASTEXITCODE) { throw "Testler başarısız" }

New-Item -ItemType Directory -Force dist | Out-Null
Set-Content -Encoding ascii dist\manifest.txt "Main-Class: dipnot.App"
Push-Location out
& $jar cfm ..\dist\dipnot.jar ..\dist\manifest.txt dipnot\App*.class dipnot\Answerer*.class dipnot\Insights*.class dipnot\Json*.class dipnot\Model*.class `
    dipnot\Retrieval*.class dipnot\Seed*.class dipnot\Store*.class dipnot\Text*.class dipnot\Theme*.class dipnot\MainFrame*.class `
    dipnot\TeacherPanel*.class dipnot\StudentPanel*.class dipnot\InsightsView*.class dipnot\NotesView*.class dipnot\ClassView*.class
Pop-Location
"dist\dipnot.jar hazır (Java 8+ ile çalışır): java -jar dist\dipnot.jar"

if ($App) {
    $jpackage = Join-Path $bin "jpackage.exe"
    if (Test-Path dist\app) { Remove-Item -Recurse -Force dist\app }
    New-Item -ItemType Directory -Force dist\input | Out-Null
    Copy-Item dist\dipnot.jar dist\input\dipnot.jar -Force
    & $jpackage --type app-image --name Dipnot --input dist\input --main-jar dipnot.jar --main-class dipnot.App --dest dist\app `
        --app-version 1.0 --add-modules java.base,java.desktop,java.logging,java.prefs --java-options "-Dfile.encoding=UTF-8"
    if ($LASTEXITCODE) { throw "jpackage başarısız" }
    "dist\app\Dipnot\Dipnot.exe hazır (Java kurulu olmadan çalışır)"
}
