<#
  MSIX prototipi (loose-file registratsiya, imzosiz) - dizayn: windows/docs/design/msix-prototype.md
  Windows PowerShell 5.1, admin shart emas:
    powershell -ExecutionPolicy Bypass -File E:\Yangi-Alifbo\windows\packaging\msix\msix-dev.ps1 -Action Stage|Register|Status|Unregister
  Skript faqat o'qiydi va Add-AppxPackage/Remove-AppxPackage qiladi: Developer Mode'ni yoqmaydi, registrga yozmaydi,
  sertifikat va .msix yaratmaydi. Staging papkadagi exe'ni to'g'ridan-to'g'ri ishga tushirmang (paketsiz bo'ladi).
#>
param(
  [Parameter(Mandatory = $true)]
  [ValidateSet('Stage', 'Register', 'Status', 'Unregister')]
  [string]$Action
)
$ErrorActionPreference = 'Stop'

$PkgName  = 'YangiAlifbo.Prototype'
$MsixDir  = $PSScriptRoot                                     # windows\packaging\msix
$WinRoot  = (Resolve-Path (Join-Path $MsixDir '..\..')).Path   # windows\
$StageDir = Join-Path $WinRoot 'build\msix'
$DistExe  = Join-Path $WinRoot 'dist\YangiAlifbo.exe'
$RunKey   = 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Run'
$DevKey   = 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\AppModelUnlock'

function Get-Pkg { Get-AppxPackage -Name $PkgName }

function Fail([string]$msg) {
  Write-Host "XATO: $msg" -ForegroundColor Red
  exit 1
}

function Invoke-Stage {
  if (Get-Pkg) { Fail "paket ro'yxatdan o'tgan - staging papkani o'zgartirib bo'lmaydi. Avval: -Action Unregister" }
  if (-not (Test-Path $DistExe)) { Fail "$DistExe yo'q - avval Docker'da sh build.sh" }
  foreach ($f in 'StoreLogo.png', 'Square44x44Logo.png', 'Square150x150Logo.png') {
    if (-not (Test-Path (Join-Path $MsixDir "Assets\$f"))) { Fail "Assets\$f yo'q - avval make-assets.sh (Docker)" }
  }
  if (Test-Path $StageDir) { Remove-Item -LiteralPath $StageDir -Recurse -Force }
  New-Item -ItemType Directory -Path (Join-Path $StageDir 'Assets') -Force | Out-Null
  Copy-Item (Join-Path $MsixDir 'AppxManifest.xml') $StageDir        # manifest papka ildizida bo'lishi shart
  Copy-Item $DistExe $StageDir
  Copy-Item (Join-Path $MsixDir 'Assets\*.png') (Join-Path $StageDir 'Assets')
  Write-Host "Staging tayyor: $StageDir"
  Get-ChildItem -LiteralPath $StageDir -Recurse -File |
    Select-Object @{n = 'Fayl'; e = { $_.FullName.Substring($StageDir.Length + 1) } }, Length |
    Format-Table -AutoSize | Out-String | Write-Host
}

function Invoke-Status {
  Write-Host "== Paket (Get-AppxPackage $PkgName)"
  $p = Get-Pkg
  if ($p) {
    $p | Select-Object Name, Version, PackageFullName, PackageFamilyName, InstallLocation, SignatureKind, IsDevelopmentMode |
      Format-List | Out-String | Write-Host
  } else { Write-Host "  (yo'q)" }

  Write-Host "== Start menyu (Get-StartApps 'Yangi*')"
  $s = Get-StartApps 'Yangi*'
  if ($s) { $s | Format-Table -AutoSize | Out-String | Write-Host } else { Write-Host "  (yo'q)" }

  Write-Host "== Jarayon (Get-Process YangiAlifbo)"
  $pr = Get-Process -Name YangiAlifbo -ErrorAction SilentlyContinue
  if ($pr) { $pr | Select-Object Id, Path | Format-Table -AutoSize | Out-String | Write-Host } else { Write-Host "  (yo'q)" }

  Write-Host "== tasklist /apps (YangiAlifbo.exe)"
  & tasklist.exe /apps /fi "imagename eq YangiAlifbo.exe" | Out-String | Write-Host

  Write-Host "== settings.ini"
  $real = Join-Path $env:APPDATA 'YangiAlifbo\settings.ini'
  Write-Host ("  real {0}: {1}" -f $real, (Test-Path $real))
  if ($p) {
    $pkgData = Join-Path $env:LOCALAPPDATA "Packages\$($p.PackageFamilyName)"
    if (Test-Path $pkgData) {
      $found = Get-ChildItem -LiteralPath $pkgData -Recurse -Filter settings.ini -Force -ErrorAction SilentlyContinue
      if ($found) { $found | ForEach-Object { Write-Host "  paket: $($_.FullName)" } } else { Write-Host "  paket: $pkgData ichida yo'q" }
    } else { Write-Host "  paket papkasi yo'q: $pkgData" }
  } else {
    # Unregister'dan keyin (M9): paket papkasi qolmaganini ko'rsatish
    Get-ChildItem -LiteralPath (Join-Path $env:LOCALAPPDATA 'Packages') -Directory -Filter "$PkgName*" -ErrorAction SilentlyContinue |
      ForEach-Object { Write-Host "  qolgan paket papkasi: $($_.FullName)" }
  }

  Write-Host "== Real HKCU\Run\YangiAlifbo"
  $run = Get-ItemProperty -Path $RunKey -Name YangiAlifbo -ErrorAction SilentlyContinue
  if ($run) { Write-Host "  BOR: $($run.YangiAlifbo)" } else { Write-Host "  (yo'q)" }

  Write-Host "== Developer Mode (AllowDevelopmentWithoutDevLicense)"
  $dm = Get-ItemProperty -Path $DevKey -Name AllowDevelopmentWithoutDevLicense -ErrorAction SilentlyContinue
  if ($dm) { Write-Host "  $($dm.AllowDevelopmentWithoutDevLicense)" } else { Write-Host "  (yo'q - o'chiq)" }
}

function Invoke-Register {
  # 1) Developer Mode - skript o'zi yoqmaydi (admin, foydalanuvchi qadami)
  $dm = Get-ItemProperty -Path $DevKey -Name AllowDevelopmentWithoutDevLicense -ErrorAction SilentlyContinue
  if (-not $dm -or $dm.AllowDevelopmentWithoutDevLicense -ne 1) {
    Fail "Developer Mode o'chiq (AppModelUnlock\AllowDevelopmentWithoutDevLicense != 1). Sozlamalar -> Tizim -> Kengaytirilgan (Advanced) -> For developers -> Developer Mode yoqing, keyin qayta ishga tushiring."
  }
  # 2) NSIS nusxasi ishlab tursa - mutex tufayli soxta natija
  $nsis = Get-Process -Name YangiAlifbo -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -and $_.Path -like '*\AppData\Local\Programs\*' }
  if ($nsis) {
    Fail "NSIS versiyasi ishlab turibdi ($($nsis[0].Path)). Avval uni o'chiring: Sozlamalar -> Ilovalar -> O'rnatilgan ilovalar -> Yangi Alifbo -> O'chirish."
  }
  if (Get-Pkg) { Fail "paket allaqachon ro'yxatdan o'tgan. Qayta registratsiya uchun: -Action Unregister, -Action Stage, -Action Register" }
  $manifest = Join-Path $StageDir 'AppxManifest.xml'
  if (-not (Test-Path $manifest)) { Fail "$manifest yo'q - avval -Action Stage" }
  Write-Host "Add-AppxPackage -Register `"$manifest`""
  Add-AppxPackage -Register $manifest
  Invoke-Status
  $p = Get-Pkg
  if ($p) { Write-Host "Ishga tushirish (paket identifikatori bilan): Start -> 'Yangi Alifbo (prototip)' yoki Start-Process `"shell:AppsFolder\$($p.PackageFamilyName)!App`"" }
}

function Invoke-Unregister {
  $p = Get-Pkg
  if (-not $p) { Write-Host "Paket ro'yxatda yo'q."; Invoke-Status; return }
  # Faqat paket yo'lidagi jarayon to'xtatiladi (NSIS nusxasiga tegilmaydi)
  $loc = $p.InstallLocation.TrimEnd('\') + '\'
  Get-Process -Name YangiAlifbo -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -and $_.Path.StartsWith($loc, [StringComparison]::OrdinalIgnoreCase) } |
    ForEach-Object { Write-Host "Stop-Process $($_.Id) ($($_.Path))"; Stop-Process -Id $_.Id -Force }
  Write-Host "Remove-AppxPackage $($p.PackageFullName)"
  Remove-AppxPackage -Package $p.PackageFullName
  Invoke-Status
}

switch ($Action) {
  'Stage'      { Invoke-Stage }
  'Register'   { Invoke-Register }
  'Status'     { Invoke-Status }
  'Unregister' { Invoke-Unregister }
}
