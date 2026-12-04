@echo off
setlocal

echo ============================================================
echo   GERANDO EXECUTAVEL - URNA ELETRONICA TSE (MAVEN + FIREBASE)
echo ============================================================

if not exist "firebase-chave.json" (
    echo [AVISO] Arquivo firebase-chave.json nao encontrado na raiz do projeto!
    echo         Renomeie sua chave do Firebase para firebase-chave.json antes de executar.
    pause
    exit /b 1
)

if exist "dist" rmdir /s /q "dist"

echo [1/3] Compilando projeto e baixando dependencias com Maven...
call mvn clean package
if errorlevel 1 (
    echo [ERRO] Falha na compilacao Maven. Verifique se o JDK 17+ e o Maven estao instalados.
    pause
    exit /b 1
)

echo [2/3] Gerando executavel nativo .EXE com icone via jpackage...
jpackage ^
  --type app-image ^
  --input dist ^
  --dest dist ^
  --name UrnaEletronicaTSE ^
  --main-jar UrnaEletronicaTSE.jar ^
  --main-class br.gov.justicaeleitoral.urna.AplicacaoUrnaEletronica ^
  --icon recursos\icone-urna.ico ^
  --app-version 2.0.0 ^
  --vendor "Justica Eleitoral Simulador"

echo [3/3] Copiando credencial Firebase e pasta de fotos...
copy /Y firebase-chave.json dist\firebase-chave.json >nul
if exist "dist\UrnaEletronicaTSE" (
    copy /Y firebase-chave.json dist\UrnaEletronicaTSE\firebase-chave.json >nul
)
if exist "fotos-candidatos" (
    xcopy /E /I /Y fotos-candidatos dist\fotos-candidatos >nul
    if exist "dist\UrnaEletronicaTSE" (
        xcopy /E /I /Y fotos-candidatos dist\UrnaEletronicaTSE\fotos-candidatos >nul
    )
)

echo ============================================================
echo   PRONTO! EXECUTAVEIS GERADOS COM SUCESSO:
echo   1) Executavel .EXE:  dist\UrnaEletronicaTSE\UrnaEletronicaTSE.exe
echo   2) JAR Executavel:   dist\UrnaEletronicaTSE.jar
echo ============================================================
pause
