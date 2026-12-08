# compare_apks.ps1 — prüft, ob zwei APKs inhaltlich identisch (reproduzierbar) sind.
# Vergleich pro ZIP-Eintrag (Name + SHA-256 des Inhalts). Der APK-Signing-Block
# ist kein ZIP-Eintrag und wird damit bewusst nicht verglichen.
#
# Nutzung:
#   pwsh scripts/compare_apks.ps1 <apkA> <apkB>
#   # z. B. lokal gebaut vs. Release-Asset von GitHub:
#   gh release download v1.1 --dir /tmp/ci --repo susertux/fernweh
#   pwsh scripts/compare_apks.ps1 app/build/outputs/apk/release/app-release.apk /tmp/ci/app-release.apk
#
# Exit-Code 0 = inhalte identisch (reproduzierbar), 1 = Unterschiede.

param(
    [Parameter(Mandatory = $true)][string]$ApkA,
    [Parameter(Mandatory = $true)][string]$ApkB
)

Add-Type -AssemblyName System.IO.Compression.FileSystem

function Get-EntryHashes([string]$path) {
    $z = [System.IO.Compression.ZipFile]::OpenRead($path)
    $h = @{}
    foreach ($e in $z.Entries) {
        $s = $e.Open()
        $ms = New-Object System.IO.MemoryStream
        $s.CopyTo($ms)
        $sha = [System.Security.Cryptography.SHA256]::Create()
        $b = $sha.ComputeHash($ms.ToArray())
        $h[$e.FullName] = [BitConverter]::ToString($b).Replace('-', '')
        $s.Close()
    }
    $z.Dispose()
    return $h
}

$a = Get-EntryHashes $ApkA
$b = Get-EntryHashes $ApkB

$diff = @()
foreach ($k in $a.Keys) {
    if (-not $b.ContainsKey($k)) { $diff += "nur in A: $k" }
    elseif ($a[$k] -ne $b[$k]) { $diff += "Inhalt differs: $k" }
}
foreach ($k in $b.Keys) {
    if (-not $a.ContainsKey($k)) { $diff += "nur in B: $k" }
}

Write-Output "A: $ApkA ($($a.Count) Eintraege)"
Write-Output "B: $ApkB ($($b.Count) Eintraege)"
if ($diff.Count -eq 0) {
    Write-Output "ERGEBNIS: inhalte bit-identical -> REPRODUZIERBAR"
    exit 0
} else {
    Write-Output "ERGEBNIS: $($diff.Count) Unterschiede:"
    $diff | ForEach-Object { Write-Output "  $_" }
    exit 1
}
