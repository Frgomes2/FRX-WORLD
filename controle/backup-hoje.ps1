# Diz "sim" se ja existe zip do mundo feito hoje em backups\ (usado pelo desligar-frx.bat para pular o zip nos reinicios do mesmo dia).
$pasta = Join-Path (Split-Path $PSScriptRoot -Parent) 'backups'
$z = Get-ChildItem $pasta -Filter 'mundo-*.zip' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($z -and $z.LastWriteTime.Date -eq (Get-Date).Date) { 'sim' } else { 'nao' }
