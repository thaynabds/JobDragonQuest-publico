package dev.jobdragon.settings;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;

import dev.jobdragon.common.error.DomainException;

/**
 * Documentos de identificação da pessoa, iguais para todos os perfis. Tudo é opcional. A validação nunca repete o valor
 * recebido na mensagem de erro, para o número não aparecer em log nem em tela de erro.
 */
public record DocumentosPessoais(
        String cpf,
        String rgNumero, String rgOrgaoEmissor, String rgUf, LocalDate rgDataEmissao,
        String ctpsNumero, String ctpsSerie, String ctpsUf, Boolean ctpsDigital,
        String passaporteNumero, String passaportePais, LocalDate passaporteValidade,
        String rnmNumero, LocalDate rnmValidade,
        String cnhNumero, String cnhCategoria, LocalDate cnhValidade,
        String tituloEleitorNumero, String tituloEleitorZona, String tituloEleitorSecao,
        String pisNumero,
        String reservistaNumero,
        String cnsNumero,
        List<RegistroConselho> conselhos) {

    /** Registro em conselho de classe (CRM, CRMV, CREA, OAB, COREN etc.). */
    public record RegistroConselho(String conselho, String numero, String uf, LocalDate validade) {
    }

    static final Set<String> UFS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG", "PA", "PB",
            "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");
    static final Set<String> CATEGORIAS_CNH = Set.of("A", "B", "AB", "C", "D", "E", "AC", "AD", "AE", "ACC");
    static final int MAX_CONSELHOS = 5;
    private static final Pattern RG = Pattern.compile("[0-9A-Za-z]{4,14}");
    private static final Pattern ORGAO = Pattern.compile("[A-Za-zÀ-ÿ/ -]{2,20}");
    private static final Pattern CTPS = Pattern.compile("[0-9]{1,11}");
    private static final Pattern SERIE = Pattern.compile("[0-9A-Za-z]{1,6}");
    private static final Pattern PASSAPORTE = Pattern.compile("[A-Z0-9]{5,15}");
    private static final Pattern PAIS = Pattern.compile("[A-Z]{2}");
    private static final Pattern RNM = Pattern.compile("[A-Z0-9]{5,15}");
    private static final Pattern CNH = Pattern.compile("[0-9]{9,11}");
    private static final Pattern TITULO = Pattern.compile("[0-9]{10,12}");
    private static final Pattern ZONA_SECAO = Pattern.compile("[0-9]{1,4}");
    private static final Pattern RESERVISTA = Pattern.compile("[0-9A-Z]{5,15}");
    private static final Pattern CNS = Pattern.compile("[0-9]{15}");
    private static final Pattern SIGLA_CONSELHO = Pattern.compile("[A-Z][A-Z0-9/ -]{1,14}");
    private static final Pattern NUMERO_CONSELHO = Pattern.compile("[0-9A-Z]{1,15}");

    /** Normaliza (tira pontos, traços e espaços dos números; maiúsculas onde cabe) e valida. Devolve null se tudo estiver vazio. */
    static DocumentosPessoais validar(DocumentosPessoais d, LocalDate hoje) {
        if (d == null) {
            return null;
        }
        String cpf = digitos(d.cpf());
        if (cpf != null && !cpfValido(cpf)) {
            throw invalido("cpf", "CPF inválido: confira os 11 números.");
        }
        String rg = formato(alfanum(d.rgNumero()), RG, "rgNumero", "Número do RG inválido.");
        String orgao = formato(maiusculo(texto(d.rgOrgaoEmissor())), ORGAO, "rgOrgaoEmissor", "Órgão emissor do RG inválido.");
        String rgUf = uf(d.rgUf(), "rgUf");
        LocalDate rgEmissao = passado(d.rgDataEmissao(), hoje, "rgDataEmissao");
        String ctps = formato(digitos(d.ctpsNumero()), CTPS, "ctpsNumero", "Número da carteira de trabalho inválido.");
        String serie = formato(alfanum(d.ctpsSerie()), SERIE, "ctpsSerie", "Série da carteira de trabalho inválida.");
        String ctpsUf = uf(d.ctpsUf(), "ctpsUf");
        String passaporte = formato(maiusculo(alfanum(d.passaporteNumero())), PASSAPORTE, "passaporteNumero", "Número do passaporte inválido.");
        String pais = formato(maiusculo(texto(d.passaportePais())), PAIS, "passaportePais", "País do passaporte inválido.");
        String rnm = formato(maiusculo(alfanum(d.rnmNumero())), RNM, "rnmNumero", "Número do RNM inválido.");
        String cnh = formato(digitos(d.cnhNumero()), CNH, "cnhNumero", "Número da CNH inválido.");
        String categoria = maiusculo(texto(d.cnhCategoria()));
        if (categoria != null && !CATEGORIAS_CNH.contains(categoria)) {
            throw invalido("cnhCategoria", "Categoria da CNH inválida.");
        }
        String titulo = formato(digitos(d.tituloEleitorNumero()), TITULO, "tituloEleitorNumero", "Número do título de eleitor inválido.");
        String zona = formato(digitos(d.tituloEleitorZona()), ZONA_SECAO, "tituloEleitorZona", "Zona eleitoral inválida.");
        String secao = formato(digitos(d.tituloEleitorSecao()), ZONA_SECAO, "tituloEleitorSecao", "Seção eleitoral inválida.");
        String pis = digitos(d.pisNumero());
        if (pis != null && !pisValido(pis)) {
            throw invalido("pisNumero", "PIS/PASEP/NIT inválido: confira os 11 números.");
        }
        String reservista = formato(maiusculo(alfanum(d.reservistaNumero())), RESERVISTA, "reservistaNumero", "Número do certificado de reservista inválido.");
        String cns = formato(digitos(d.cnsNumero()), CNS, "cnsNumero", "Número do Cartão SUS inválido: são 15 números.");
        List<RegistroConselho> conselhos = conselhos(d.conselhos());
        Boolean digital = Boolean.TRUE.equals(d.ctpsDigital()) ? Boolean.TRUE : null;
        DocumentosPessoais limpo = new DocumentosPessoais(cpf, rg, orgao, rgUf, rgEmissao, ctps, serie, ctpsUf, digital, passaporte, pais,
                d.passaporteValidade(), rnm, d.rnmValidade(), cnh, categoria, d.cnhValidade(), titulo, zona, secao, pis, reservista, cns,
                conselhos);
        return limpo.vazio() ? null : limpo;
    }

    private static List<RegistroConselho> conselhos(List<RegistroConselho> recebidos) {
        if (recebidos == null) {
            return null;
        }
        if (recebidos.size() > MAX_CONSELHOS) {
            throw invalido("conselhos", "No máximo " + MAX_CONSELHOS + " registros em conselho.");
        }
        List<RegistroConselho> limpos = new ArrayList<>();
        for (RegistroConselho r : recebidos) {
            if (r == null) {
                continue;
            }
            String sigla = maiusculo(texto(r.conselho()));
            String numero = maiusculo(alfanum(r.numero()));
            String uf = uf(r.uf(), "conselhos.uf");
            if (sigla == null && numero == null) {
                continue;
            }
            if (sigla == null || !SIGLA_CONSELHO.matcher(sigla).matches()) {
                throw invalido("conselhos.conselho", "Informe a sigla do conselho (ex.: CRM, CRMV, CREA, OAB).");
            }
            if (numero == null || !NUMERO_CONSELHO.matcher(numero).matches()) {
                throw invalido("conselhos.numero", "Número do registro no conselho inválido.");
            }
            limpos.add(new RegistroConselho(sigla, numero, uf, r.validade()));
        }
        return limpos.isEmpty() ? null : List.copyOf(limpos);
    }

    boolean vazio() {
        return cpf == null && rgNumero == null && rgOrgaoEmissor == null && rgUf == null && rgDataEmissao == null && ctpsNumero == null
                && ctpsSerie == null && ctpsUf == null && ctpsDigital == null && passaporteNumero == null && passaportePais == null
                && passaporteValidade == null && rnmNumero == null && rnmValidade == null && cnhNumero == null && cnhCategoria == null
                && cnhValidade == null && tituloEleitorNumero == null && tituloEleitorZona == null && tituloEleitorSecao == null
                && pisNumero == null && reservistaNumero == null && cnsNumero == null && (conselhos == null || conselhos.isEmpty());
    }

    /** Versão para mostrar na tela: os números ficam só com os 2 últimos caracteres. */
    DocumentosPessoais mascarado() {
        List<RegistroConselho> c = conselhos == null ? null
                : conselhos.stream().map(r -> new RegistroConselho(r.conselho(), mascara(r.numero()), r.uf(), r.validade())).toList();
        return new DocumentosPessoais(mascara(cpf), mascara(rgNumero), rgOrgaoEmissor, rgUf, rgDataEmissao, mascara(ctpsNumero),
                mascara(ctpsSerie), ctpsUf, ctpsDigital, mascara(passaporteNumero), passaportePais, passaporteValidade, mascara(rnmNumero),
                rnmValidade, mascara(cnhNumero), cnhCategoria, cnhValidade, mascara(tituloEleitorNumero), tituloEleitorZona,
                tituloEleitorSecao, mascara(pisNumero), mascara(reservistaNumero), mascara(cnsNumero), c);
    }

    /** Quais documentos existem, sem nenhum valor: vai para a auditoria. */
    String resumo() {
        List<String> s = new ArrayList<>();
        if (cpf != null) s.add("cpf");
        if (rgNumero != null) s.add("rg");
        if (ctpsNumero != null || Boolean.TRUE.equals(ctpsDigital)) s.add("ctps");
        if (passaporteNumero != null) s.add("passaporte");
        if (rnmNumero != null) s.add("rnm");
        if (cnhNumero != null) s.add("cnh");
        if (tituloEleitorNumero != null) s.add("titulo");
        if (pisNumero != null) s.add("pis");
        if (reservistaNumero != null) s.add("reservista");
        if (cnsNumero != null) s.add("cns");
        if (conselhos != null && !conselhos.isEmpty()) s.add("conselhos:" + conselhos.size());
        return String.join(" ", s);
    }

    static boolean cpfValido(String cpf) {
        if (cpf.length() != 11 || cpf.chars().distinct().count() == 1) {
            return false;
        }
        for (int t = 9; t < 11; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++) {
                soma += (cpf.charAt(i) - '0') * (t + 1 - i);
            }
            int dv = (soma * 10) % 11 % 10;
            if (dv != cpf.charAt(t) - '0') {
                return false;
            }
        }
        return true;
    }

    /** PIS/PASEP/NIT: 11 dígitos, o último confere com os pesos 3 2 9 8 7 6 5 4 3 2. */
    static boolean pisValido(String pis) {
        if (pis.length() != 11 || pis.chars().distinct().count() == 1) {
            return false;
        }
        int[] pesos = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int soma = 0;
        for (int i = 0; i < 10; i++) {
            soma += (pis.charAt(i) - '0') * pesos[i];
        }
        int resto = 11 - soma % 11;
        int dv = resto == 10 || resto == 11 ? 0 : resto;
        return dv == pis.charAt(10) - '0';
    }

    private static String mascara(String v) {
        if (v == null) {
            return null;
        }
        return v.length() <= 2 ? "••" : "•".repeat(v.length() - 2) + v.substring(v.length() - 2);
    }

    private static String formato(String v, Pattern p, String campo, String mensagem) {
        if (v != null && !p.matcher(v).matches()) {
            throw invalido(campo, mensagem);
        }
        return v;
    }

    private static String texto(String v) {
        return v == null || v.isBlank() ? null : v.strip();
    }

    private static String digitos(String v) {
        String t = texto(v);
        if (t == null) {
            return null;
        }
        if (t.length() > 30 || !t.matches("[0-9.\\-/ ]+")) {
            throw invalido("documento", "Use só números (pontos e traços são aceitos).");
        }
        return t.replaceAll("[^0-9]", "");
    }

    private static String alfanum(String v) {
        String t = texto(v);
        if (t == null) {
            return null;
        }
        if (t.length() > 30) {
            throw invalido("documento", "Número muito longo.");
        }
        return t.replaceAll("[.\\-/ ]", "");
    }

    private static String maiusculo(String v) {
        return v == null ? null : v.toUpperCase(Locale.ROOT);
    }

    private static String uf(String v, String campo) {
        String t = maiusculo(texto(v));
        if (t != null && !UFS.contains(t)) {
            throw invalido(campo, "UF inválida.");
        }
        return t;
    }

    private static LocalDate passado(LocalDate d, LocalDate hoje, String campo) {
        if (d != null && d.isAfter(hoje)) {
            throw invalido(campo, "A data de emissão não pode ser no futuro.");
        }
        return d;
    }

    private static DomainException invalido(String campo, String mensagem) {
        return new DomainException(HttpStatus.BAD_REQUEST, "documento_invalido", mensagem + " (" + campo + ")");
    }
}
