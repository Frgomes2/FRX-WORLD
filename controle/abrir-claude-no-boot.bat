@echo off
chcp 65001 >nul
rem ===== FRX-WORLD: abrir o app do Claude junto com o Windows (rodar UMA vez) =====
set "ATALHO=%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\Claude (FRX).lnk"
powershell -NoProfile -Command "$a=(Get-StartApps | Where-Object { $_.Name -eq 'Claude' } | Select-Object -First 1).AppID; if(-not $a){ Write-Host '[ERRO] Nao achei o app Claude no menu Iniciar.'; exit 1 }; $s=(New-Object -ComObject WScript.Shell).CreateShortcut($env:ATALHO); $s.TargetPath='explorer.exe'; $s.Arguments='shell:AppsFolder\'+$a; $s.Save(); Write-Host ('Atalho criado para: '+$a)"
echo.
echo Pronto: o Claude abre sozinho quando o Windows entrar no seu usuario.
echo Para remover: apague o atalho "Claude (FRX)" da pasta Inicializar (Win+R, shell:startup).
pause
