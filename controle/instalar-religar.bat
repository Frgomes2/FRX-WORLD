@echo off
chcp 65001 >nul
cd /d "%~dp0"
rem ===== FRX-WORLD: religar o servidor sozinho quando o PC reiniciar (rodar UMA vez) =====
set "ATALHO=%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\FRX-WORLD religar.lnk"
powershell -NoProfile -Command "$s=(New-Object -ComObject WScript.Shell).CreateShortcut($env:ATALHO); $s.TargetPath='powershell.exe'; $s.Arguments='-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File ""%~dp0religar-no-boot.ps1""'; $s.WindowStyle=7; $s.Save()"
echo.
echo Pronto: quando o PC reiniciar com o servidor ligado, ele religa sozinho.
echo Para remover: apague o atalho "FRX-WORLD religar" da pasta Inicializar (Win+R, shell:startup).
pause
