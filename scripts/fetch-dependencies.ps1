# Fetches the two compile-only mod artifacts at the versions used by the pack.
# They are written to libs/ (git-ignored) and are not redistributed by this repo.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$libs = Join-Path $root 'libs'
New-Item -ItemType Directory -Force $libs | Out-Null

$dependencies = @(
    @{
        File = 'createbigcannons-5.11.7+mc.1.21.1.jar'
        Url = 'https://cdn.modrinth.com/data/GWp4jCJj/versions/bOiDu0LS/createbigcannons-5.11.7%2Bmc.1.21.1.jar'
        Sha1 = 'c90ee0b2142e2c58d233e150cb3a24c7cb07eb2d'
    },
    @{
        File = 'create-1.21.1-6.0.10.jar'
        Url = 'https://cdn.modrinth.com/data/LNytGWDc/versions/UjX6dr61/create-1.21.1-6.0.10.jar'
        Sha1 = '0e97e49837bed766e6f28a4c95b04885d6acc353'
    }
)

foreach ($dep in $dependencies) {
    $dest = Join-Path $libs $dep.File
    if (Test-Path -LiteralPath $dest) {
        $hash = (Get-FileHash -LiteralPath $dest -Algorithm SHA1).Hash.ToLowerInvariant()
        if ($hash -eq $dep.Sha1) {
            Write-Host "OK (cached) $($dep.File)"
            continue
        }
    }
    Write-Host "Downloading $($dep.File)"
    Invoke-WebRequest -Uri $dep.Url -OutFile $dest -UseBasicParsing
    $hash = (Get-FileHash -LiteralPath $dest -Algorithm SHA1).Hash.ToLowerInvariant()
    if ($hash -ne $dep.Sha1) {
        Remove-Item -LiteralPath $dest -Force
        throw "SHA-1 mismatch for $($dep.File): got $hash"
    }
    Write-Host "OK $($dep.File)"
}
