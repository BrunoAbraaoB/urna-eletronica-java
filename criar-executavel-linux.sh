#!/usr/bin/env bash
set -e

echo "============================================================"
echo "  GERANDO EXECUTAVEL - URNA ELETRONICA TSE (MAVEN + FIREBASE)"
echo "============================================================"

if [ ! -f "firebase-chave.json" ]; then
    echo "[AVISO] Arquivo firebase-chave.json nao encontrado na raiz do projeto!"
    echo "        Renomeie sua chave do Firebase para firebase-chave.json antes de executar."
    exit 1
fi

rm -rf dist

echo "[1/3] Compilando projeto e baixando dependencias com Maven..."
mvn clean package

echo "[2/3] Gerando executavel nativo com jpackage..."
jpackage \
  --type app-image \
  --input dist \
  --dest dist \
  --name UrnaEletronicaTSE \
  --main-jar UrnaEletronicaTSE.jar \
  --main-class br.gov.justicaeleitoral.urna.AplicacaoUrnaEletronica \
  --icon recursos/icone-urna.png \
  --app-version 2.0.0 \
  --vendor "Justica Eleitoral Simulador"

echo "[3/3] Copiando credencial Firebase e pasta de fotos..."
cp firebase-chave.json dist/firebase-chave.json
if [ -d "dist/UrnaEletronicaTSE" ]; then
    cp firebase-chave.json dist/UrnaEletronicaTSE/firebase-chave.json
fi
if [ -d "fotos-candidatos" ]; then
    cp -r fotos-candidatos dist/fotos-candidatos
    if [ -d "dist/UrnaEletronicaTSE" ]; then
        cp -r fotos-candidatos dist/UrnaEletronicaTSE/fotos-candidatos
    fi
fi

echo "============================================================"
echo "  PRONTO! EXECUTAVEIS GERADOS COM SUCESSO:"
echo "  1) Executavel Nativo: dist/UrnaEletronicaTSE/bin/UrnaEletronicaTSE"
echo "  2) JAR Executavel:    dist/UrnaEletronicaTSE.jar"
echo "============================================================"
