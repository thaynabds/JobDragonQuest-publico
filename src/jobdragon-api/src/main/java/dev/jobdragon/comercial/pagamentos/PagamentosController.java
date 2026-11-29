package dev.jobdragon.comercial.pagamentos;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragon.audit.AuditService;
import dev.jobdragon.comercial.planos.Assinatura;
import dev.jobdragon.comercial.planos.Plano;
import dev.jobdragon.comercial.planos.PlanosService;
import dev.jobdragon.comercial.planos.Provedor;
import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.security.CurrentUser;
import dev.jobdragon.identity.UserAccountRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Plano e pagamento. Comprar e cancelar exigem a sessão do painel (um token pessoal de integração ou uma IA ligada por
 * MCP não compram nada). As rotas /publico só recebem os avisos das provedoras, conferidos pela assinatura HMAC.
 */
@RestController
class PagamentosController {

    /** Avisos são pequenos; um corpo enorme é recusado antes de qualquer processamento. */
    static final int MAX_AVISO = 64 * 1024;

    private final MercadoPagoService mercadoPago;
    private final PaddleService paddle;
    private final TermosService termos;
    private final PlanosService planos;
    private final PagamentosProperties props;
    private final UserAccountRepository users;
    private final CurrentUser currentUser;
    private final AuditService audit;
    private final dev.jobdragon.email.EmailService emailService;
    private final MotivoCancelamento motivos;
    private final dev.jobdragon.comercial.lembretes.LembretesService lembretes;

    PagamentosController(MercadoPagoService mercadoPago, PaddleService paddle, TermosService termos, PlanosService planos, PagamentosProperties props,
            UserAccountRepository users, CurrentUser currentUser, AuditService audit, dev.jobdragon.email.EmailService emailService,
            MotivoCancelamento motivos, dev.jobdragon.comercial.lembretes.LembretesService lembretes) {
        this.emailService = emailService;
        this.motivos = motivos;
        this.lembretes = lembretes;
        this.mercadoPago = mercadoPago;
        this.paddle = paddle;
        this.termos = termos;
        this.planos = planos;
        this.props = props;
        this.users = users;
        this.currentUser = currentUser;
        this.audit = audit;
    }

    record Opcoes(boolean brasil, boolean exterior, Map<Plano, Map<Integer, BigDecimal>> precosBrasil, String versaoTermos, boolean termosAceitos,
            boolean recorrente, String provedor) {
    }

    record Escolha(@NotNull Plano plano, Integer meses) {
    }

    record Link(String url) {
    }

    record Transacao(String transacao) {
    }

    record Aceite(@NotNull @Size(max = 20) String versao) {
    }

    record Legal(String nome, String documento, String email, String cidade, String versao) {
    }

    record PaddlePublico(boolean ativo, String ambiente, String clientToken) {
    }

    @GetMapping("/api/v1/pagamentos/opcoes")
    Opcoes opcoes() {
        UUID userId = currentUser.id();
        var recorrente = planos.recorrente(userId);
        return new Opcoes(mercadoPago.ativo(), paddle.ativo(), PrecosBrasil.POR_MES, termos.versaoAtual(), termos.aceitou(userId),
                recorrente.isPresent(), recorrente.map(Assinatura::getProvedor).map(Enum::name).orElse(null));
    }

    @PostMapping("/api/v1/pagamentos/termos")
    void aceitarTermos(@Valid @RequestBody Aceite aceite) {
        termos.aceitar(currentUser.requireSession(), aceite.versao());
    }

    @PostMapping("/api/v1/pagamentos/mercadopago/periodo")
    Link pagarPeriodo(@Valid @RequestBody Escolha escolha) {
        UUID userId = comprador();
        return new Link(mercadoPago.pagarPeriodo(userId, email(userId), escolha.plano(), escolha.meses() == null ? 1 : escolha.meses()));
    }

    @PostMapping("/api/v1/pagamentos/mercadopago/assinatura")
    Link assinarCartao(@Valid @RequestBody Escolha escolha) {
        UUID userId = comprador();
        return new Link(mercadoPago.assinarCartao(userId, email(userId), escolha.plano()));
    }

    @PostMapping("/api/v1/pagamentos/paddle/checkout")
    Transacao paddleCheckout(@Valid @RequestBody Escolha escolha) {
        return new Transacao(paddle.checkout(comprador(), escolha.plano()));
    }

    record Cancelado(java.time.Instant validoAte) {
    }

    /**
     * Cancela a renovação. O plano continua até o fim do período já pago: a resposta diz até quando, e a pessoa recebe o
     * mesmo aviso por e-mail e no painel. O motivo é opcional.
     */
    @PostMapping("/api/v1/pagamentos/cancelar")
    Cancelado cancelar(@Valid @RequestBody(required = false) MotivoCancelamento.Resposta resposta) {
        UUID userId = currentUser.requireSession();
        Assinatura assinatura = planos.recorrente(userId)
                .orElseThrow(() -> DomainException.conflict("no_subscription", "Você não tem assinatura com renovação automática."));
        if (assinatura.getProvedor() == Provedor.PADDLE) {
            paddle.cancelar(assinatura.getAssinaturaExterna());
        } else {
            mercadoPago.cancelar(assinatura.getAssinaturaExterna());
        }
        java.time.Instant validoAte = planos.cancelarRenovacao(userId);
        motivos.registrar(userId, resposta);
        audit.recordIndependently(userId, "pagamento.cancelamento_pedido", String.valueOf(assinatura.getProvedor())
                + (resposta == null || resposta.motivo() == null ? "" : ":" + resposta.motivo()));
        lembretes.avisarCancelamento(userId, validoAte);
        return new Cancelado(validoAte);
    }

    // ---- Rotas públicas ----

    @GetMapping("/api/v1/publico/legal")
    Legal legal() {
        PagamentosProperties.Legal l = props.legal();
        return new Legal(l.nome(), l.documento(), l.email(), l.cidade(), l.versao());
    }

    /** O client token do Paddle é público por natureza: o Paddle.js precisa dele para abrir o checkout. */
    @GetMapping("/api/v1/publico/pagamentos/paddle")
    PaddlePublico paddlePublico() {
        return paddle.ativo() ? new PaddlePublico(true, props.paddle().ambiente(), props.paddle().clientToken()) : new PaddlePublico(false, null, null);
    }

    @PostMapping("/api/v1/publico/pagamentos/mercadopago")
    ResponseEntity<Void> avisoMercadoPago(@RequestHeader(value = "x-signature", required = false) String assinatura,
            @RequestHeader(value = "x-request-id", required = false) String requestId,
            @RequestParam(value = "type", required = false) String tipo,
            @RequestParam(value = "data.id", required = false) String dataId,
            @RequestHeader(value = HttpHeaders.CONTENT_LENGTH, required = false) Long tamanho, @RequestBody(required = false) String corpo) {
        if ((tamanho != null && tamanho > MAX_AVISO) || (corpo != null && corpo.length() > MAX_AVISO)) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
        }
        return mercadoPago.aviso(assinatura, requestId, tipo, dataId) ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @PostMapping("/api/v1/publico/pagamentos/paddle")
    ResponseEntity<Void> avisoPaddle(@RequestHeader(value = "Paddle-Signature", required = false) String assinatura,
            @RequestHeader(value = HttpHeaders.CONTENT_LENGTH, required = false) Long tamanho, @RequestBody(required = false) String corpo) {
        if ((tamanho != null && tamanho > MAX_AVISO) || (corpo != null && corpo.length() > MAX_AVISO)) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
        }
        return paddle.aviso(assinatura, corpo) ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    private UUID comprador() {
        UUID userId = currentUser.requireSession();
        termos.exigirAceite(userId);
        // O e-mail vai para a provedora de pagamento e recebe o recibo: precisa ser da pessoa (#286).
        if (emailService.ativo() && !users.findById(userId).orElseThrow().isEmailVerified()) {
            throw DomainException.conflict("email_not_verified", "Confirme seu e-mail antes de pagar. Reenvie o link pelo aviso no topo do painel.");
        }
        return userId;
    }

    private String email(UUID userId) {
        return users.findById(userId).orElseThrow().getEmail();
    }
}
