/*
 * Projeto: Urna Eletronica Simplificada com Firebase
 * Disciplina: Programacao Orientada a Objetos - AV3
 * Arquivo: FalhaPersistenciaException.java
 */
package br.gov.justicaeleitoral.urna.persistencia;

/**
 * Excecao de tempo de execucao lancada quando ocorre falha na comunicacao com o banco de dados.
 */
public class FalhaPersistenciaException extends RuntimeException {
    /* Constante de serializacao */
    private static final long serialVersionUID = 1L;

    public FalhaPersistenciaException(String mensagem) {
        super(mensagem);
    }

    public FalhaPersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
