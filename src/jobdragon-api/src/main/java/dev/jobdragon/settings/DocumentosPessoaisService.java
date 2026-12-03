package dev.jobdragon.settings;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.audit.AuditService;
import tools.jackson.databind.json.JsonMapper;

/**
 * Documentos pessoais da conta: CPF, RG, carteira de trabalho, passaporte e RNM. Ficam cifrados (AES-256-GCM) na tabela
 * de configurações da conta, numa linha só, e valem para todos os perfis. Não entram no currículo, na carta, nas
 * respostas sugeridas nem no MCP; quem lê ou muda fica na auditoria, sem os números.
 */
@Service
public class DocumentosPessoaisService {

    static final String KEY = "documentos_pessoais";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final AccountSettingRepository settings;
    private final DocumentosCipher cipher;
    private final AuditService audit;
    private final Clock clock;

    DocumentosPessoaisService(AccountSettingRepository settings, DocumentosCipher cipher, AuditService audit, Clock clock) {
        this.settings = settings;
        this.cipher = cipher;
        this.audit = audit;
        this.clock = clock;
    }

    /** Valores completos, decifrados. Uso: tela de edição (com login) e exportação LGPD. */
    @Transactional(readOnly = true)
    public DocumentosPessoais completos(UUID userId) {
        return settings.findById(new AccountSetting.Key(userId, KEY))
                .map(s -> JSON.readValue(cipher.decifrar(s.getValue(), userId.toString()), DocumentosPessoais.class))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public DocumentosPessoais mascarados(UUID userId) {
        DocumentosPessoais d = completos(userId);
        return d == null ? null : d.mascarado();
    }

    @Transactional
    public DocumentosPessoais lerParaEditar(UUID userId) {
        DocumentosPessoais d = completos(userId);
        if (d != null) {
            audit.record(userId, "documents.viewed", "account", userId, d.resumo());
        }
        return d;
    }

    @Transactional
    public DocumentosPessoais salvar(UUID userId, DocumentosPessoais recebidos) {
        DocumentosPessoais limpos = DocumentosPessoais.validar(recebidos, LocalDate.now(clock));
        AccountSetting.Key key = new AccountSetting.Key(userId, KEY);
        if (limpos == null) {
            apagar(userId);
            return null;
        }
        String valor = cipher.cifrar(JSON.writeValueAsString(limpos), userId.toString());
        settings.findById(key).ifPresentOrElse(s -> s.change(valor, clock.instant()),
                () -> settings.save(new AccountSetting(key, valor, clock.instant())));
        audit.record(userId, "documents.updated", "account", userId, limpos.resumo());
        return limpos.mascarado();
    }

    @Transactional
    public void apagar(UUID userId) {
        AccountSetting.Key key = new AccountSetting.Key(userId, KEY);
        if (settings.existsById(key)) {
            settings.deleteById(key);
            audit.record(userId, "documents.deleted", "account", userId, null);
        }
    }
}
