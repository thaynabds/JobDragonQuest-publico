package dev.jobdragon.jobs.link;

import java.io.IOException;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;

import dev.jobdragon.common.error.DomainException;

/**
 * Busca uma página pública a partir de um link que a pessoa colou, com proteção contra SSRF.
 *
 * <ul>
 *   <li>Só http e https, nas portas padrão (80 e 443), sem usuário e senha no link.</li>
 *   <li>Todos os endereços do host são resolvidos; qualquer um interno (loopback, rede local, link-local, CGNAT,
 *       multicast, IPv6 privado, "qualquer endereço") faz recusar.</li>
 *   <li>A conexão usa exatamente os IPs que passaram na checagem: o resolvedor de DNS do cliente é o mesmo que
 *       confere. Um domínio que responde IP público na checagem e IP interno na conexão (DNS rebinding) não passa.</li>
 *   <li>Redirecionamento não é seguido automaticamente: cada salto passa pela mesma checagem, até 3.</li>
 *   <li>Até 2 MiB e 15 segundos sem dados por página; sem cookies, sem proxy do ambiente, sem novas tentativas.</li>
 * </ul>
 */
@Component
public class SafeWebFetcher {

    static final int MAX_BYTES = 2 * 1024 * 1024;
    static final int MAX_REDIRECTS = 3;

    /** Resolve e recusa na mesma chamada: o que o cliente HTTP recebe é só endereço público. */
    static final DnsResolver PUBLIC_DNS = new DnsResolver() {
        @Override
        public InetAddress[] resolve(String host) throws UnknownHostException {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress address : addresses) {
                if (isInternal(address)) {
                    throw new UnknownHostException("endereço interno recusado");
                }
            }
            return addresses;
        }

        @Override
        public String resolveCanonicalHostname(String host) {
            return host;
        }
    };

    private final CloseableHttpClient client = HttpClients.custom()
            .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                    .setDnsResolver(PUBLIC_DNS)
                    .setDefaultConnectionConfig(ConnectionConfig.custom()
                            .setConnectTimeout(Timeout.ofSeconds(10))
                            .setSocketTimeout(Timeout.ofSeconds(15))
                            .build())
                    .build())
            .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(Timeout.ofSeconds(15)).build())
            .disableRedirectHandling()
            .disableAutomaticRetries()
            .disableCookieManagement()
            .disableAuthCaching()
            .build();

    public String fetchHtml(URI start) {
        return new String(fetch(start, MAX_BYTES, "text/html,application/xhtml+xml"), StandardCharsets.UTF_8);
    }

    /** Baixa um documento público (HTML ou PDF) com as mesmas proteções e o limite informado. */
    public byte[] fetchBytes(URI start, int maxBytes) {
        return fetch(start, maxBytes, "text/html,application/pdf,text/plain");
    }

    private record Resposta(int status, String location, byte[] body) {
    }

    private byte[] fetch(URI start, int maxBytes, String accept) {
        URI current = start;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            checkDestination(current);
            HttpGet get = new HttpGet(current);
            get.setHeader("Accept", accept);
            get.setHeader("User-Agent", "Job Dragon (leitura de vaga a pedido da pessoa)");
            Resposta resposta;
            try {
                resposta = client.execute(get, response -> {
                    int status = response.getCode();
                    if (status >= 300 && status < 400) {
                        Header location = response.getFirstHeader("Location");
                        return new Resposta(status, location == null ? null : location.getValue(), null);
                    }
                    if (status < 200 || status >= 300) {
                        return new Resposta(status, null, null);
                    }
                    HttpEntity entity = response.getEntity();
                    if (entity == null) {
                        return new Resposta(status, null, new byte[0]);
                    }
                    try (InputStream body = entity.getContent()) {
                        return new Resposta(status, null, body.readNBytes(maxBytes + 1));
                    }
                });
            } catch (IOException ex) {
                // Inclui o endereço interno recusado pelo resolvedor: a mesma mensagem, sem dizer o que foi bloqueado.
                throw DomainException.badRequest("link_unreadable", "Não foi possível abrir a página.");
            }
            if (resposta.status() >= 300 && resposta.status() < 400) {
                if (resposta.location() == null) {
                    throw DomainException.badRequest("link_unreadable", "A página redirecionou sem destino.");
                }
                current = current.resolve(resposta.location());
                continue;
            }
            if (resposta.body() == null) {
                throw DomainException.badRequest("link_unreadable", "A página respondeu com status " + resposta.status() + ".");
            }
            if (resposta.body().length > maxBytes) {
                throw DomainException.badRequest("link_too_large", "O conteúdo é grande demais.");
            }
            return resposta.body();
        }
        throw DomainException.badRequest("link_unreadable", "Redirecionamentos demais.");
    }

    public static void checkDestination(URI uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        boolean defaultPort = uri.getPort() == -1 || (uri.getPort() == 443 && scheme.equals("https"))
                || (uri.getPort() == 80 && scheme.equals("http"));
        if (!(scheme.equals("https") || scheme.equals("http")) || uri.getHost() == null || uri.getRawUserInfo() != null || !defaultPort) {
            throw blocked();
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(uri.getHost());
        } catch (UnknownHostException ex) {
            throw DomainException.badRequest("link_unreadable", "Endereço do link não encontrado.");
        }
        for (InetAddress address : addresses) {
            if (isInternal(address)) {
                throw blocked();
            }
        }
    }

    private static boolean embeddedInternal(byte a, byte b, byte c, byte d) {
        try {
            return isInternal(InetAddress.getByAddress(new byte[] {a, b, c, d}));
        } catch (UnknownHostException ex) {
            return true;
        }
    }

    /** Endereço que não é da internet pública. */
    static boolean isInternal(InetAddress address) {
        if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = b[0] & 0xff;
            int second = b[1] & 0xff;
            return first == 0 || first >= 224 // 0.0.0.0/8, multicast e reservados
                    || (first == 100 && second >= 64 && second <= 127) // CGNAT 100.64.0.0/10
                    || (first == 192 && second == 0 && (b[2] & 0xff) == 0) // 192.0.0.0/24
                    || (first == 198 && (second == 18 || second == 19)); // testes de desempenho
        }
        if (address instanceof Inet6Address) {
            int first = b[0] & 0xff;
            if ((first & 0xfe) == 0xfc) { // fc00::/7, IPv6 privado
                return true;
            }
            // IPv4 embutido em IPv6: ::ffff:a.b.c.d (mapeado), ::a.b.c.d (compatível), 64:ff9b::a.b.c.d (NAT64) e
            // 2002:aabb:ccdd:: (6to4). Em todos, quem decide é o IPv4 de dentro (ex.: 64:ff9b::a9fe:a9fe = metadados).
            boolean zeros10 = true;
            for (int i = 0; i < 10; i++) {
                zeros10 &= b[i] == 0;
            }
            boolean mapped = zeros10 && (b[10] & 0xff) == 0xff && (b[11] & 0xff) == 0xff;
            boolean compatible = zeros10 && b[10] == 0 && b[11] == 0;
            boolean nat64 = (b[0] & 0xff) == 0x00 && (b[1] & 0xff) == 0x64 && (b[2] & 0xff) == 0xff && (b[3] & 0xff) == 0x9b;
            if (mapped || compatible || nat64) {
                return embeddedInternal(b[12], b[13], b[14], b[15]);
            }
            if ((b[0] & 0xff) == 0x20 && (b[1] & 0xff) == 0x02) {
                return embeddedInternal(b[2], b[3], b[4], b[5]);
            }
        }
        return false;
    }

    private static DomainException blocked() {
        return DomainException.badRequest("link_blocked", "Esse link não pode ser aberto: use um endereço público http ou https.");
    }
}
