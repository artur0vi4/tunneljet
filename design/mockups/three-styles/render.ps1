# Рендер мокапов экрана Tunneljet (USSR cyber) в PNG через Edge headless
$ErrorActionPreference = 'Stop'
$edge = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
$dir = $PSScriptRoot
$prof = Join-Path $env:TEMP 'opencode\edge-prof'
New-Item -ItemType Directory -Force -Path $prof | Out-Null

$jobs = @(
  @{ name = 'neon-screen';   w = 720;  h = 1608 },
  @{ name = 'agit-screen';   w = 720;  h = 1608 },
  @{ name = 'banner-screen'; w = 720;  h = 1608 },
  @{ name = 'compare';       w = 1600; h = 1120 }
)
foreach ($j in $jobs) {
  $html = Join-Path $dir (($j.name -replace '-screen$','') + '.html')
  if (-not (Test-Path $html)) { $html = Join-Path $dir ($j.name + '.html') }
  if (-not (Test-Path $html)) { Write-Output "SKIP $($j.name) (no html)"; continue }
  $url = ([uri]$html).AbsoluteUri
  $out = Join-Path $dir ($j.name + '.png')
  if (Test-Path $out) { Remove-Item $out -Force }
  $args_ = @('--headless=new','--disable-gpu','--hide-scrollbars','--no-first-run',"`"--user-data-dir=$prof`"","--window-size=$($j.w),$($j.h)",'--force-device-scale-factor=1',"`"--screenshot=$out`"","`"$url`"")
  $proc = Start-Process -FilePath $edge -ArgumentList $args_ -PassThru -Wait -WindowStyle Hidden
  if (Test-Path $out) { Write-Output "OK  $($j.name).png" } else { Write-Output "FAIL $($j.name).png (exit $($proc.ExitCode))" }
}
