package dev.jobdragon.comercial.planos;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import dev.jobdragon.comercial.pagamentos.TermosService;
import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.identity.AuthService.UserRegistered;

/**
 * Cadastro na versão hospedada (#275): exige o aceite da versão atual dos Termos e da Política e começa o teste
 * grátis. Roda na transação do cadastro: recusar aqui desfaz a conta inteira.
 */
@Component
class CadastroComercial {

    private final TermosService termos;
    private final PlanosService planos;
    private final boolean exigirAceite;

    CadastroComercial(TermosService termos, PlanosService planos, @Value("${jobdragon.termos.exigir-no-cadastro:true}") boolean exigirAceite) {
        this.termos = termos;
        this.planos = planos;
        this.exigirAceite = exigirAceite;
    }

    @EventListener
    void cadastrou(UserRegistered evento) {
        if (evento.termsVersion() != null && !evento.termsVersion().isBlank()) {
            termos.aceitar(evento.userId(), evento.termsVersion().strip());
        } else if (exigirAceite) {
            throw DomainException.conflict("terms_required", "Para criar a conta, leia e aceite os Termos de Uso e a Política de Privacidade.");
        }
        planos.iniciarTeste(evento.userId());
    }
}
