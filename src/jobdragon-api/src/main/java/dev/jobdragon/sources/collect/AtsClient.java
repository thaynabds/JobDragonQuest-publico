package dev.jobdragon.sources.collect;

import java.util.List;

import dev.jobdragon.sources.SourceKind;

/** Adaptador de um ATS com API pública de vagas. Cada implementação fala com um único host fixo. */
public interface AtsClient {

    SourceKind kind();

    /**
     * @param identifier board já validado (já codificado com {@code AtsPaths} ao montar a URL)
     * @throws CollectionException quando o ATS recusa, não responde ou devolve algo inesperado
     */
    List<CollectedJob> fetch(String identifier);

    /**
     * Completa a descrição de uma vaga que veio sem ela (lista leve de um board grande). Só é chamado para vagas que já
     * passaram no filtro por título. Sem como completar, devolve a vaga como está.
     */
    default CollectedJob describe(String identifier, CollectedJob job) {
        return job;
    }
}
