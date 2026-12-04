/*
 * Projeto: Urna Eletronica Simplificada com Firebase
 * Disciplina: Programacao Orientada a Objetos - AV3
 * Arquivo: ConexaoFirebase.java
 */
package br.gov.justicaeleitoral.urna.persistencia;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Classe responsavel por abrir e manter uma unica conexao (Singleton) com o Cloud Firestore.
 */
public class ConexaoFirebase {
    /* Nome padrao do arquivo de credencial de servico do Firebase */
    private static final String NOME_ARQUIVO_CHAVE = "firebase-chave.json";

    /* Instancia unica compartilhada do banco Firestore */
    private static Firestore bancoDados;

    private ConexaoFirebase() {
    }

    // --- Funcionalidade: Inicializacao e fornecimento da conexao Firestore ---

    public static synchronized Firestore obterBancoDados() throws IOException {
        if (bancoDados == null) {
            File arquivoChave = localizarArquivoCredencial();
            try (FileInputStream chaveServico = new FileInputStream(arquivoChave)) {
                FirebaseOptions opcoes = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(chaveServico))
                        .build();
                if (FirebaseApp.getApps().isEmpty()) {
                    FirebaseApp.initializeApp(opcoes);
                }
                bancoDados = FirestoreClient.getFirestore();
            }
        }
        return bancoDados;
    }

    private static File localizarArquivoCredencial() throws FileNotFoundException {
        List<File> caminhosPossiveis = new ArrayList<>();
        caminhosPossiveis.add(new File(NOME_ARQUIVO_CHAVE));

        try {
            URI localCodigo = ConexaoFirebase.class
                    .getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI();
            File arquivoBase = new File(localCodigo);
            File diretorioBase = arquivoBase.isDirectory() ? arquivoBase : arquivoBase.getParentFile();
            if (diretorioBase != null) {
                caminhosPossiveis.add(new File(diretorioBase, NOME_ARQUIVO_CHAVE));
                if (diretorioBase.getParentFile() != null) {
                    caminhosPossiveis.add(new File(diretorioBase.getParentFile(), NOME_ARQUIVO_CHAVE));
                    if (diretorioBase.getParentFile().getParentFile() != null) {
                        caminhosPossiveis.add(new File(
                                diretorioBase.getParentFile().getParentFile(),
                                NOME_ARQUIVO_CHAVE));
                    }
                }
            }
        } catch (Exception ignored) {
        }

        for (int i = 0; i < caminhosPossiveis.size(); i++) {
            File candidatoArquivo = caminhosPossiveis.get(i);
            if (candidatoArquivo.exists() && candidatoArquivo.isFile()) {
                return candidatoArquivo;
            }
        }

        throw new FileNotFoundException(
                "Arquivo firebase-chave.json nao encontrado na pasta do projeto.");
    }
}
