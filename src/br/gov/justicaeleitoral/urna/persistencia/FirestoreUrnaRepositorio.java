/*
 * Projeto: Urna Eletronica Simplificada com Firebase
 * Disciplina: Programacao Orientada a Objetos - AV3
 * Arquivo: FirestoreUrnaRepositorio.java
 */
package br.gov.justicaeleitoral.urna.persistencia;

import br.gov.justicaeleitoral.urna.modelo.Candidato;
import br.gov.justicaeleitoral.urna.modelo.CargoEleitoral;
import br.gov.justicaeleitoral.urna.modelo.Partido;
import br.gov.justicaeleitoral.urna.modelo.ResultadoCargo;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.SetOptions;
import com.google.cloud.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/**
 * Implementacao do repositorio da urna eletronica utilizando o banco NoSQL Firebase Cloud Firestore.
 */
public class FirestoreUrnaRepositorio implements UrnaRepositorio {
    /* Nomes das colecoes no Cloud Firestore */
    private static final String COLECAO_PARTIDOS = "partidos";
    private static final String COLECAO_CANDIDATOS = "candidatos";
    private static final String COLECAO_APURACAO = "apuracao";

    /* Referencia ao banco Firestore e cache em memoria para busca instantanea na digitacao */
    private final Firestore bancoDados;
    private final Map<String, Partido> mapaPartidos;
    private final Map<String, Candidato> mapaCandidatos;

    public FirestoreUrnaRepositorio(Firestore bancoDados) {
        this.bancoDados = bancoDados;
        this.mapaPartidos = new LinkedHashMap<>();
        this.mapaCandidatos = new LinkedHashMap<>();
    }

    // --- Funcionalidade: Carga inicial e reinicializacao (Zeresima) no Firebase ---

    @Override
    public void carregarCandidatosIniciais(List<Candidato> candidatosIniciais) {
        mapaPartidos.clear();
        mapaCandidatos.clear();

        WriteBatch lote = bancoDados.batch();

        for (int i = 0; i < candidatosIniciais.size(); i++) {
            Candidato candidato = candidatosIniciais.get(i);
            String identificador = candidato.gerarIdentificadorUnico();
            mapaCandidatos.put(identificador, candidato);

            Partido partido = candidato.obterPartido();
            if (partido != null && !mapaPartidos.containsKey(partido.obterNumeroLegenda())) {
                mapaPartidos.put(partido.obterNumeroLegenda(), partido);
                DocumentReference refPartido = bancoDados
                        .collection(COLECAO_PARTIDOS)
                        .document(partido.obterNumeroLegenda());
                lote.set(refPartido, converterPartidoParaMapa(partido), SetOptions.merge());
            }

            lote.set(
                    referenciarCandidato(identificador),
                    converterCandidatoParaMapa(candidato),
                    SetOptions.merge());
        }

        CargoEleitoral[] cargos = CargoEleitoral.values();
        for (int i = 0; i < cargos.length; i++) {
            CargoEleitoral cargo = cargos[i];
            Map<String, Object> dadosApuracao = new LinkedHashMap<>();
            dadosApuracao.put("cargo", cargo.name());
            dadosApuracao.put("votosBrancos", FieldValue.increment(0L));
            dadosApuracao.put("votosNulos", FieldValue.increment(0L));

            DocumentReference refApuracao = bancoDados
                    .collection(COLECAO_APURACAO)
                    .document(cargo.name());
            lote.set(refApuracao, dadosApuracao, SetOptions.merge());
        }

        aguardarResposta(lote.commit());
    }

    @Override
    public void zerarTodosOsVotos() {
        WriteBatch lote = bancoDados.batch();

        for (Candidato candidato : mapaCandidatos.values()) {
            candidato.zerarVotos();
            Map<String, Object> zerarVotoCandidato = Collections.singletonMap("votos", 0L);
            lote.set(
                    referenciarCandidato(candidato.gerarIdentificadorUnico()),
                    zerarVotoCandidato,
                    SetOptions.merge());
        }

        CargoEleitoral[] cargos = CargoEleitoral.values();
        for (int i = 0; i < cargos.length; i++) {
            CargoEleitoral cargo = cargos[i];
            Map<String, Object> zerarApuracao = new LinkedHashMap<>();
            zerarApuracao.put("cargo", cargo.name());
            zerarApuracao.put("votosBrancos", 0L);
            zerarApuracao.put("votosNulos", 0L);

            DocumentReference refApuracao = bancoDados
                    .collection(COLECAO_APURACAO)
                    .document(cargo.name());
            lote.set(refApuracao, zerarApuracao, SetOptions.merge());
        }

        aguardarResposta(lote.commit());
    }

    // --- Funcionalidade: Consulta rapida de partidos e candidatos ---

    @Override
    public Optional<Partido> buscarPartidoPorNumero(String numeroLegenda) {
        if (numeroLegenda == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(mapaPartidos.get(numeroLegenda.trim()));
    }

    @Override
    public Optional<Candidato> buscarCandidatoPorCargoENumero(CargoEleitoral cargo, String numero) {
        String chave = cargo.name() + "_" + numero;
        return Optional.ofNullable(mapaCandidatos.get(chave));
    }

    @Override
    public List<Candidato> listarCandidatosPorCargo(CargoEleitoral cargo) {
        List<Candidato> resultado = new ArrayList<>();
        for (Candidato candidato : mapaCandidatos.values()) {
            if (candidato.obterCargo() == cargo) {
                resultado.add(candidato);
            }
        }
        resultado.sort(Comparator.comparing(Candidato::obterNumero));
        return resultado;
    }

    // --- Funcionalidade: Registro atomico de votos e apuracao no Firestore ---

    @Override
    public void registrarVotoEleitor(
            CargoEleitoral primeiroCargo,
            String numeroPrimeiroCandidato,
            boolean primeiroVotoBranco,
            CargoEleitoral segundoCargo,
            String numeroSegundoCandidato,
            boolean segundoVotoBranco) {
        WriteBatch lote = bancoDados.batch();
        adicionarVotoAoLote(lote, primeiroCargo, numeroPrimeiroCandidato, primeiroVotoBranco);
        adicionarVotoAoLote(lote, segundoCargo, numeroSegundoCandidato, segundoVotoBranco);
        aguardarResposta(lote.commit());
    }

    private void adicionarVotoAoLote(
            WriteBatch lote,
            CargoEleitoral cargo,
            String numeroCandidato,
            boolean votoBranco) {
        if (votoBranco) {
            DocumentReference refApuracao = bancoDados
                    .collection(COLECAO_APURACAO)
                    .document(cargo.name());
            lote.set(
                    refApuracao,
                    Collections.singletonMap("votosBrancos", FieldValue.increment(1L)),
                    SetOptions.merge());
            return;
        }

        Optional<Candidato> candidatoEncontrado = buscarCandidatoPorCargoENumero(cargo, numeroCandidato);
        if (candidatoEncontrado.isPresent()) {
            String identificador = candidatoEncontrado.get().gerarIdentificadorUnico();
            lote.set(
                    referenciarCandidato(identificador),
                    Collections.singletonMap("votos", FieldValue.increment(1L)),
                    SetOptions.merge());
        } else {
            DocumentReference refApuracao = bancoDados
                    .collection(COLECAO_APURACAO)
                    .document(cargo.name());
            lote.set(
                    refApuracao,
                    Collections.singletonMap("votosNulos", FieldValue.increment(1L)),
                    SetOptions.merge());
        }
    }

    @Override
    public ResultadoCargo consultarResultadoPorCargo(CargoEleitoral cargo, boolean ordenarPorVotos) {
        QuerySnapshot consultaCandidatos = aguardarResposta(
                bancoDados.collection(COLECAO_CANDIDATOS)
                        .whereEqualTo("cargo", cargo.name())
                        .get());

        List<Candidato> candidatosApurados = new ArrayList<>();
        List<QueryDocumentSnapshot> documentos = consultaCandidatos.getDocuments();

        for (int i = 0; i < documentos.size(); i++) {
            DocumentSnapshot documento = documentos.get(i);
            String numero = documento.getString("numero");
            String nome = documento.getString("nome");
            String numeroPartido = documento.getString("numeroPartido");
            String siglaPartido = documento.getString("siglaPartido");
            String nomePartido = documento.getString("nomePartido");
            String corAvatar = documento.getString("corAvatar");
            Long votosLong = documento.getLong("votos");
            int votos = votosLong != null ? votosLong.intValue() : 0;

            Partido partido = mapaPartidos.getOrDefault(
                    numeroPartido,
                    new Partido(numeroPartido, siglaPartido, nomePartido));

            Candidato candidato = new Candidato(
                    numero,
                    nome,
                    cargo,
                    partido,
                    corAvatar != null ? corAvatar : "#1E3A8A",
                    votos);
            candidatosApurados.add(candidato);
        }

        if (ordenarPorVotos) {
            candidatosApurados.sort((primeiro, segundo) ->
                    Integer.compare(segundo.obterQuantidadeVotos(), primeiro.obterQuantidadeVotos()));
        } else {
            candidatosApurados.sort(Comparator.comparing(Candidato::obterNumero));
        }

        DocumentSnapshot documentoApuracao = aguardarResposta(
                bancoDados.collection(COLECAO_APURACAO)
                        .document(cargo.name())
                        .get());

        int votosBrancos = 0;
        int votosNulos = 0;
        if (documentoApuracao.exists()) {
            Long brancosLong = documentoApuracao.getLong("votosBrancos");
            Long nulosLong = documentoApuracao.getLong("votosNulos");
            votosBrancos = brancosLong != null ? brancosLong.intValue() : 0;
            votosNulos = nulosLong != null ? nulosLong.intValue() : 0;
        }

        return new ResultadoCargo(cargo, candidatosApurados, votosBrancos, votosNulos);
    }

    // --- Funcionalidade: Conversao de documentos e sincronizacao assincrona ---

    private DocumentReference referenciarCandidato(String identificador) {
        return bancoDados.collection(COLECAO_CANDIDATOS).document(identificador);
    }

    private Map<String, Object> converterPartidoParaMapa(Partido partido) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("numeroLegenda", partido.obterNumeroLegenda());
        dados.put("sigla", partido.obterSigla());
        dados.put("nomeCompleto", partido.obterNomeCompleto());
        return dados;
    }

    private Map<String, Object> converterCandidatoParaMapa(Candidato candidato) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("numero", candidato.obterNumero());
        dados.put("nome", candidato.obterNome());
        dados.put("cargo", candidato.obterCargo().name());
        dados.put("numeroPartido", candidato.obterPartido().obterNumeroLegenda());
        dados.put("siglaPartido", candidato.obterPartido().obterSigla());
        dados.put("nomePartido", candidato.obterPartido().obterNomeCompleto());
        dados.put("corAvatar", candidato.obterCorAvatarHexadecimal());
        dados.put("votos", FieldValue.increment(0L));
        return dados;
    }

    private <T> T aguardarResposta(ApiFuture<T> futuro) {
        try {
            return futuro.get();
        } catch (InterruptedException excecao) {
            Thread.currentThread().interrupt();
            throw new FalhaPersistenciaException("Operacao interrompida.", excecao);
        } catch (ExecutionException excecao) {
            throw new FalhaPersistenciaException("Falha ao acessar o Firebase.", excecao);
        }
    }
}
