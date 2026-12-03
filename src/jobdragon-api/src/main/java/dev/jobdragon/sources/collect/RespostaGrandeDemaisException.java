package dev.jobdragon.sources.collect;

/**
 * A resposta do ATS passou do tamanho máximo que a coleta lê de uma vez. Não é erro do board: o adaptador pode pedir a
 * lista leve (sem descrições) e buscar a descrição só das vagas que interessam.
 */
public class RespostaGrandeDemaisException extends CollectionException {

    public RespostaGrandeDemaisException() {
        super("Resposta do ATS acima de 8 MiB");
    }
}
