package dev.jobdragon.jobs.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.URI;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.jobdragon.common.error.DomainException;

/** Proteção contra SSRF ao abrir links colados pela pessoa (issue #114). */
class SafeWebFetcherTest {

    @ParameterizedTest
    @ValueSource(strings = {"http://127.0.0.1/vaga", "http://localhost:80/", "http://10.0.0.5/", "http://192.168.0.1/",
            "http://172.16.3.4/", "http://169.254.169.254/latest/meta-data/", "http://[::1]/", "http://0.0.0.0/",
            "http://100.64.0.1/", "http://[fd00::1]/", "http://[::ffff:127.0.0.1]/", "ftp://example.com/vaga",
            "file:///etc/passwd", "https://example.com:8443/vaga", "http://usuario:senha@example.com/", "javascript:alert(1)"})
    void blocksInternalOrUnsafeDestinations(String url) {
        assertThatThrownBy(() -> SafeWebFetcher.checkDestination(URI.create(url)))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).code()).isEqualTo("link_blocked"));
    }

    /**
     * DNS rebinding: a conexão usa o resolvedor que confere, então mesmo que o DNS mude depois da checagem de
     * {@code checkDestination}, o cliente HTTP nunca recebe um endereço interno para conectar.
     */
    @ParameterizedTest
    @ValueSource(strings = {"localhost", "127.0.0.1", "169.254.169.254", "10.1.2.3", "::1", "fd00::1"})
    void resolverOfTheConnectionRefusesInternalAddresses(String host) {
        assertThatThrownBy(() -> SafeWebFetcher.PUBLIC_DNS.resolve(host)).isInstanceOf(java.net.UnknownHostException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"64:ff9b::a9fe:a9fe", "64:ff9b::7f00:1", "2002:a9fe:a9fe::1", "2002:c0a8:0001::1", "::7f00:1"})
    void ipv4InsideIpv6TranslationPrefixesIsCheckedToo(String host) throws Exception {
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName(host))).as(host).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"64:ff9b::5db8:d822", "2002:5db8:d822::1", "2606:4700::1111"})
    void publicIpv6StaysAllowed(String host) throws Exception {
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName(host))).as(host).isFalse();
    }

    @Test
    void resolverOfTheConnectionKeepsPublicAddresses() throws Exception {
        assertThat(SafeWebFetcher.PUBLIC_DNS.resolve("93.184.216.34")).extracting(InetAddress::getHostAddress).containsExactly("93.184.216.34");
    }

    @Test
    void classifiesAddresses() throws Exception {
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName("8.8.8.8"))).isFalse();
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName("2001:4860:4860::8888"))).isFalse();
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName("100.127.255.255"))).isTrue();
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName("224.0.0.1"))).isTrue();
        assertThat(SafeWebFetcher.isInternal(InetAddress.getByName("::ffff:10.1.2.3"))).isTrue();
    }

    @Test
    void publicAddressWithDefaultPortPasses() {
        // Literal de IP público: não depende de DNS.
        SafeWebFetcher.checkDestination(URI.create("https://8.8.8.8/vaga"));
        SafeWebFetcher.checkDestination(URI.create("http://8.8.8.8:80/vaga"));
    }
}
