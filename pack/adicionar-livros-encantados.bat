@echo off
chcp 65001 >nul
cd /d "%~dp0"

rem ===== FRX-WORLD: Beautiful Enchanted Books [MOD EDITION] (so visual, lado do cliente) =====
rem A versao de pacote de texturas (que exige CIT Resewn) entrou por engano em 29/11: sai, e entra a versao mod (Modrinth pcqEicMM).
packwiz remove beautiful-enchanted-books
packwiz -y mr add pcqEicMM
packwiz refresh
echo.
echo Pronto. Se apareceu [ERRO] acima, me manda o print.
pause
