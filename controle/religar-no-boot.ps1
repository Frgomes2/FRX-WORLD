# FRX-WORLD - religa o servidor depois que o PC reinicia sozinho (ex.: atualizacao do Windows)
# Lancado pelo atalho "FRX-WORLD religar" da pasta Inicializar (instalar-religar.bat), junto com o agente.
# O agente, ao arrancar, nao sobe o servidor: se o servidor estava ligado antes do reinicio, ele grava
# "vigia: servidor fora do ar no arranque do agente - aguardando um ligar" e fica esperando.
# Este script espera essa linha aparecer (depois do ultimo boot do Windows), da 1 minuto para o PC assentar
# e escreve "ligar" no pedido.txt. Se o servidor tinha sido desligado de proposito, o agente nao grava a linha
# e nada acontece. Nao mexe no agente-frx.ps1.
$ErrorActionPreference = 'SilentlyContinue'
$controle = $PSScriptRoot
$raiz = Split-Path -Parent $controle
$eventos = Join-Path $raiz 'logs\agente-eventos.log'
$pedido = Join-Path $controle 'pedido.txt'
$estadoArq = Join-Path $controle 'estado.txt'
function Ev([string]$t) { try { Add-Content -Path $eventos -Value ("{0} {1}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $t) -Encoding UTF8 } catch {} }

$boot = (Get-CimInstance Win32_OperatingSystem).LastBootUpTime
$limite = (Get-Date).AddMinutes(10)
$achou = $false
while (-not $achou -and (Get-Date) -lt $limite) {
  Start-Sleep -Seconds 15
  foreach ($l in (Get-Content $eventos -Tail 40 -Encoding UTF8)) {
    if ($l -match '^\W*(\d{4}-\d\d-\d\d \d\d:\d\d:\d\d) vigia: servidor fora do ar no arranque do agente') {
      $t = [datetime]::ParseExact($Matches[1], 'yyyy-MM-dd HH:mm:ss', $null)
      if ($t -ge $boot.AddSeconds(-5)) { $achou = $true }
    }
  }
}
if (-not $achou) { exit }

Start-Sleep -Seconds 60
$estado = ''
try { $estado = (Get-Content $estadoArq -Raw -Encoding UTF8).Trim() } catch {}
if ($estado -notmatch 'agente pronto') { exit }       # alguem ja mandou ligar (ou outra coisa) nesse meio-tempo
if (Test-Path $pedido) { exit }                         # ja tem pedido na fila
Ev 'religar-no-boot: o PC reiniciou com o servidor ligado - pedindo ligar'
Set-Content -Path $pedido -Value 'ligar' -Encoding ASCII -NoNewline
