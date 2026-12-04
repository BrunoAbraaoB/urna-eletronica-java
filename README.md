# Urna Eletrônica Simplificada — Java Swing & Firebase Cloud Firestore

Simulador de Urna Eletrônica desenvolvido em **Java 17 (Swing)** com persistência NoSQL em nuvem via **Firebase Cloud Firestore**, seguindo arquitetura **MVC + Camada de Negócio + Padrão Repository** para a avaliação AV3 da disciplina de **Programação Orientada a Objetos**.

---

## Arquitetura do Projeto

```text
├── pom.xml                        # Configuração Maven (Java 17, Firebase Admin SDK e Shade Plugin)
├── .gitignore                     # Bloqueia firebase-chave.json e pastas de build no Git
├── firebase-chave.exemplo.json    # Modelo estrutural da credencial do Firebase
├── criar-executavel-windows.bat   # Script de build Maven + empacotamento .EXE (jpackage)
├── criar-executavel-linux.sh      # Script de build Maven + binário nativo Linux
├── fotos-candidatos/              # Retratos externos dos 12 candidatos (4 Prefeitos e 8 Vereadores)
├── recursos/                      # Ícones, fotos embutidas e áudio oficial de confirmação (.wav)
└── src/br/gov/justicaeleitoral/urna/
    ├── AplicacaoUrnaEletronica.java
    ├── controle/
    │   └── UrnaControle.java
    ├── modelo/
    │   ├── Candidato.java
    │   ├── CargoEleitoral.java
    │   ├── EstadoUrna.java
    │   ├── Partido.java
    │   └── ResultadoCargo.java
    ├── negocio/
    │   ├── ServicoEleitoral.java
    │   └── ServicoEleitoralImplementacao.java
    ├── persistencia/
    │   ├── ConexaoFirebase.java
    │   ├── FalhaPersistenciaException.java
    │   ├── FirestoreUrnaRepositorio.java
    │   ├── MemoriaUrnaRepositorio.java
    │   └── UrnaRepositorio.java
    └── visao/
        ├── BotaoTeclaUrna.java
        ├── GeradorAvatarCandidato.java
        ├── PainelBrasaoEleitoral.java
        ├── RelatorioEleicaoJanela.java
        ├── SintetizadorSomUrna.java
        └── UrnaJanelaPrincipal.java
```

---

## Como Configurar e Executar

### 1. Credencial do Firebase (`firebase-chave.json`)
1. Acesse o [Console do Firebase](https://console.firebase.google.com/) e ative o **Cloud Firestore**.
2. Vá em **Configurações do Projeto → Contas de Serviço** e clique em **Gerar nova chave privada**.
3. Renomeie o arquivo JSON baixado para **`firebase-chave.json`** e salve-o **na raiz do projeto** (ao lado do `pom.xml`), tomando como referência o arquivo `firebase-chave.exemplo.json`.

> **Atenção de Segurança:** O arquivo `firebase-chave.json` está listado no `.gitignore` para nunca ser enviado publicamente ao GitHub.

### 2. Executando pela IDE (IntelliJ IDEA / Eclipse / VS Code)
1. Abra a pasta raiz do projeto (`File → Open` no IntelliJ IDEA) e aguarde o Maven baixar automaticamente as dependências (`firebase-admin`).
2. Localize a classe `AplicacaoUrnaEletronica` e execute o método `main`.

### 3. Gerando Executável Nativo e JAR Autocontido
* **Windows:** Execute `criar-executavel-windows.bat` (gera `dist/UrnaEletronicaTSE/UrnaEletronicaTSE.exe` e `dist/UrnaEletronicaTSE.jar`).
* **Linux:** Execute `chmod +x criar-executavel-linux.sh && ./criar-executavel-linux.sh`.

---

## Operação da Urna Eletrônica

* **Senha do Mesário (Iniciar e Encerrar Votação):** `99999`
  * Na tela inicial, digite `99999` e pressione **CONFIRMA** para gerar o **Relatório Inicial (Zerésima)** no Firestore e liberar o primeiro eleitor.
  * Para encerrar a eleição e gerar o **Relatório Final Apurado**, digite `99999` na tela de Vereador (entre um eleitor e outro) e pressione **CONFIRMA**.
* **Ordem de Votação por Eleitor:**
  1. **Vereador** (5 dígitos) → `CONFIRMA`
  2. **Prefeito** (2 dígitos) → `CONFIRMA` (grava ambos os votos de forma atômica no Firebase via `WriteBatch`).
* **Teclas Especiais:** **BRANCO** (voto em branco), **CORRIGE** (reinicia o voto atual) e **CONFIRMA** (valida a entrada).

---

## Candidatos Cadastrados

| Partido | Legenda | Prefeito (2 dígitos) | Vereadores (5 dígitos) |
| :--- | :---: | :--- | :--- |
| **Partido Basquetudo (PBT)** | `11` | `11` — Bruno Abraão | `11001` — Lebron James / `11002` — Michael Jordan |
| **Libertadores do Verdão (LV)** | `26` | `26` — Renato Suniga | `26126` — Carlos Miguel / `26191` — Ramón Sosa |
| **Partido dos Rápidos e Calmos (PRC)** | `29` | `29` — José Ricardo | `29347` — Gabriel Bortoleto / `29387` — Ayrton Senna |
| **Partido dos Estudiosos (PE)** | `35` | `35` — Gabriel Victor | `35001` — Nikolas Tesla / `35003` — Albert Einstein |
