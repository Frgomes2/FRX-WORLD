@echo off
rem FRX-WORLD: roda o painel (next start) escondido, sem janela. Chamado pelo iniciar-frx.bat e pelo reiniciar-painel.bat.
rem Se o painel morrer sozinho (quedas sem erro de 28 e 29/11), sobe de novo em 3 s, sem esperar a sentinela.
rem Para parar de verdade: desligar-frx.bat ou reiniciar-painel.bat (os dois fecham este arquivo antes do painel).
cd /d "%~dp0"
set "NODE_OPTIONS=--report-on-fatalerror --report-uncaught-exception --report-directory=%~dp0..\logs\node"
rem outro painel ja no ar (a sentinela tambem pediu para ligar): este sai
netstat -ano | findstr /r /c:":3000 .*LISTENING" >nul && exit /b 0
:roda
npm run start > "%~dp0..\logs\painel.log" 2>&1
findstr /i "parada" "%~dp0..\controle\sentinela.txt" >nul 2>&1 && exit /b 0
>>"%~dp0..\logs\agente-eventos.log" echo %date% %time% rodar-painel: o painel caiu - subindo de novo em 3 s
if exist "%~dp0..\logs\painel.log" copy /y "%~dp0..\logs\painel.log" "%~dp0..\logs\painel-anterior.log" >nul
timeout /t 3 /nobreak >nul
netstat -ano | findstr /r /c:":3000 .*LISTENING" >nul && exit /b 0
goto :roda
