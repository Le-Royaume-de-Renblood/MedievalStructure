# Une copie de recette hors ligne. N'installe et ne lance aucun serveur.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Monde,
    [Parameter(Mandatory)][string]$Destination
)
$ErrorActionPreference = 'Stop'
$source = (Resolve-Path -LiteralPath $Monde).ProviderPath.TrimEnd('\','/')
$target = [System.IO.Path]::GetFullPath($Destination).TrimEnd('\','/')
if (-not (Test-Path -LiteralPath (Join-Path $source 'level.dat') -PathType Leaf)) {
    throw 'Indiquer le dossier du monde contenant level.dat.'
}
if ((Test-Path -LiteralPath $target) -or $target.StartsWith($source + '\',[StringComparison]::OrdinalIgnoreCase)) {
    throw 'La destination doit etre neuve et hors du monde source.'
}
$parent = Get-Item -LiteralPath (Split-Path -Parent $target) -Force
while ($null -ne $parent) {
    if ($parent.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'Chemin de destination redirige.' }
    $parent = $parent.Parent
}
$lock = Join-Path $source 'session.lock'
if (-not (Test-Path -LiteralPath $lock -PathType Leaf)) { throw 'Verrou du monde introuvable.' }
$handle = [IO.File]::Open($lock,'Open','Read','None')
try {
    # Liste fermée : aucune configuration serveur, aucun compte ni jeton.
    $files = @('level.dat','region','entities','poi','data','DIM-1','DIM1','dimensions','datapacks')
    function Copy-AdventureWorldEntry([string]$Path,[string]$Out) {
        $entry = Get-Item -LiteralPath $Path -Force
        if ($entry.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw "Lien refuse : $Path" }
        if ($entry.PSIsContainer) {
            [IO.Directory]::CreateDirectory($Out) | Out-Null
            foreach ($child in (Get-ChildItem -LiteralPath $Path -Force)) {
                Copy-AdventureWorldEntry $child.FullName (Join-Path $Out $child.Name)
            }
        } else {
            [IO.File]::Copy($Path,$Out,$false)
        }
    }
    New-Item -ItemType Directory -Path $target -ErrorAction Stop | Out-Null
    foreach ($name in $files) {
        $path = Join-Path $source $name
        if (Test-Path -LiteralPath $path) { Copy-AdventureWorldEntry $path (Join-Path $target $name) }
    }
    Set-Content -LiteralPath (Join-Path $target 'RECETTE.txt') -Value 'Copie privee. Utiliser uniquement avec un profil et un backend de test isoles.'
    Write-Output "Copie hors ligne terminee : $target"
} finally {
    $handle.Dispose()
}
