$ErrorActionPreference = 'Stop'
$target = Join-Path $PSScriptRoot 'gradle/wrapper/gradle-wrapper.jar'
$tmp = "$target.download"
Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar' -OutFile $tmp
if ((Get-FileHash $tmp -Algorithm SHA256).Hash.ToLowerInvariant() -ne '498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17') { Remove-Item $tmp; throw 'SHA-256 mismatch' }
Move-Item -Force $tmp $target
Write-Host 'Official Gradle wrapper installed.'
