import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtendimentoAutenticadoTest {
    static final char[] SENHA = "senha-sintetica-de-teste".toCharArray();
    static final String ANA = "ana@empresa.example";
    static final String BRUNO = "bruno@empresa.example";
    static final String LUNA = "luna@empresa.example";
    static final String CAIO = "caio@empresa.example";

    @TempDir Path pasta;
    private final Relogio relogio = new Relogio();
    private AmbienteSosDesk ambiente;
    private AutenticacaoSosDesk auth;
    private ChamadosSosDesk chamados;

    @BeforeEach
    void preparar() {
        ambiente = ambiente();
        auth = ambiente.autenticacao();
        chamados = ambiente.chamados();
    }

    @Test
    void cadastraValidaEImpedeDuplicidadeMesmoComMaiusculas() {
        auth.cadastrarFuncionario("Ana Exemplo", " ANA@EMPRESA.EXAMPLE ", "RH", SENHA, SENHA);
        assertThrows(FalhaSosDesk.class, () -> funcionario(BRUNO, null));
        assertThrows(FalhaSosDesk.class, () -> funcionario("ana@outro.example", "RH"));
        assertThrows(FalhaSosDesk.class, () -> funcionario(ANA, "Marketing"));
        assertThrows(FalhaSosDesk.class, () -> auth.cadastrarFuncionario("Bruno Exemplo", BRUNO,
                "RH", SENHA, "confirmacao diferente".toCharArray()));
        assertThrows(FalhaSosDesk.class, () -> auth.cadastrarFuncionario("Bruno Exemplo", BRUNO,
                "RH", "🖥".repeat(19).toCharArray(), "🖥".repeat(19).toCharArray()));
        assertEquals(AutenticacaoSosDesk.Perfil.FUNCIONARIO, auth.usuario(entrar(ANA)).perfil());
        assertEquals("RH", auth.usuario(entrar(ANA)).setor());
        String hash = ambiente.banco().acessar(false, c -> {
            try (var consulta = c.prepareStatement("SELECT password_hash FROM users WHERE email = ?")) {
                consulta.setString(1, ANA);
                try (var r = consulta.executeQuery()) {
                    assertTrue(r.next());
                    return r.getString(1);
                }
            }
        });
        assertTrue(hash.startsWith("$2"));
        assertNotEquals(new String(SENHA), hash);
    }

    @Test
    void protegeBootstrapEGaranteConviteIndividualDeUsoUnico() {
        var atendente = criarPrimeiro();
        assertThrows(FalhaSosDesk.class, this::criarPrimeiro);
        funcionario(ANA, "RH");
        assertThrows(FalhaSosDesk.class, () -> auth.gerarConvite(entrar(ANA), CAIO));
        assertThrows(FalhaSosDesk.class, () -> auth.cadastrarAtendente("Caio Exemplo", CAIO, SENHA, SENHA, "incorreto"));
        var convite = auth.gerarConvite(atendente, CAIO);
        assertThrows(FalhaSosDesk.class, () -> auth.cadastrarAtendente("Bruno Exemplo", BRUNO, SENHA, SENHA, convite.codigo()));
        auth.cadastrarAtendente("Caio Exemplo", CAIO, SENHA, SENHA, convite.codigo());
        assertThrows(FalhaSosDesk.class, () -> auth.cadastrarAtendente("Caio Exemplo", CAIO, SENHA, SENHA, convite.codigo()));
        assertEquals(AutenticacaoSosDesk.Perfil.ATENDENTE, auth.usuario(entrar(CAIO)).perfil());
    }

    @Test
    void rejeitaConviteExpirado() {
        var convite = auth.gerarConvite(criarPrimeiro(), CAIO);
        relogio.avancar(Duration.ofHours(24));
        assertThrows(FalhaSosDesk.class, () -> auth.cadastrarAtendente("Caio Exemplo", CAIO, SENHA, SENHA, convite.codigo()));
    }

    @Test
    void limitaLoginMesmoDepoisDeReabrirOBancoERevogaSessao() {
        funcionario(ANA, "RH");
        var sessao = entrar(ANA);
        auth.sair(sessao);
        assertThrows(FalhaSosDesk.class, () -> chamados.listar(sessao, ChamadosSosDesk.Filtro.TODOS));
        for (int i = 0; i < 5; i++) {
            assertEquals("E-mail ou senha inválidos.", assertThrows(FalhaSosDesk.class,
                    () -> auth.entrar(ANA, "senha-incorreta".toCharArray())).getMessage());
        }
        var reaberto = ambiente();
        assertTrue(assertThrows(FalhaSosDesk.class, () -> reaberto.autenticacao().entrar(ANA, SENHA))
                .getMessage().startsWith("Muitas tentativas"));
        relogio.avancar(Duration.ofMinutes(10));
        var valida = reaberto.autenticacao().entrar(ANA, SENHA);
        assertEquals(ANA, reaberto.autenticacao().usuario(valida).email());
        relogio.avancar(Duration.ofHours(8));
        assertThrows(FalhaSosDesk.class, () -> reaberto.autenticacao().usuario(valida));
    }

    @Test
    void isolaChamadosEAnexosMesmoPorIdENegaMudancasAUmFuncionario() throws Exception {
        funcionario(ANA, "RH");
        funcionario(BRUNO, "Financeiro");
        var titular = entrar(ANA);
        var outro = entrar(BRUNO);
        var chamado = chamados.abrir(titular, chamado(12, imagem()));
        var dados = chamados.detalhes(titular, chamado.id());
        long anexo = dados.anexos().getFirst().id();
        assertEquals("RH", dados.chamado().setor());
        assertEquals("URGENTE", dados.chamado().prioridade());
        assertEquals(1, dados.historico().size());
        assertEquals(1, chamados.listar(titular, ChamadosSosDesk.Filtro.TODOS).size());
        assertTrue(chamados.listar(outro, ChamadosSosDesk.Filtro.TODOS).isEmpty());
        assertThrows(FalhaSosDesk.class, () -> chamados.detalhes(outro, chamado.id()));
        assertThrows(FalhaSosDesk.class, () -> chamados.anexo(outro, anexo));
        assertThrows(FalhaSosDesk.class, () -> chamados.anexo(new AutenticacaoSosDesk.Sessao(UUID.randomUUID()), anexo));
        assertThrows(FalhaSosDesk.class, () -> chamados.assumir(titular, chamado.id()));
        assertThrows(FalhaSosDesk.class, () -> chamados.resolver(titular, chamado.id(), "Ajuste.", null));
        assertThrows(FalhaSosDesk.class, () -> chamados.abrir(criarPrimeiro(), chamado(1, null)));
        assertArrayEquals(imagem().conteudo(), chamados.anexo(titular, anexo).conteudo());
    }

    @Test
    void reabreChamadosEEvidenciasERegistraAtendimentoComESemImagem() throws Exception {
        funcionario(ANA, "RH");
        var empregado = entrar(ANA);
        var agente = criarPrimeiro();
        var comImagem = chamados.abrir(empregado, chamado(10, imagem()));
        var semImagem = chamados.abrir(empregado, chamado(9, null));
        assertNotEquals(comImagem.numero(), semImagem.numero());
        assertEquals("NORMAL", semImagem.prioridade());
        assertThrows(FalhaSosDesk.class, () -> chamados.resolver(agente, comImagem.id(), "Resolvido.", null));
        chamados.assumir(agente, comImagem.id());
        assertThrows(FalhaSosDesk.class, () -> chamados.resolver(agente, comImagem.id(), " \n ", null));
        assertEquals(ChamadosSosDesk.Situacao.EM_ATENDIMENTO, chamados.detalhes(empregado, comImagem.id()).chamado().situacao());
        relogio.avancar(Duration.ofMinutes(5));
        chamados.resolver(agente, comImagem.id(), "Restabeleci a conexão.", imagem());
        chamados.assumir(agente, semImagem.id());
        chamados.resolver(agente, semImagem.id(), "Ajustei a configuração.", null);

        var reaberto = ambiente();
        assertThrows(FalhaSosDesk.class, () -> reaberto.chamados().detalhes(empregado, comImagem.id()));
        var novaSessao = reaberto.autenticacao().entrar(ANA, SENHA);
        var persistido = reaberto.chamados().detalhes(novaSessao, comImagem.id());
        assertEquals(ChamadosSosDesk.Situacao.RESOLVIDO, persistido.chamado().situacao());
        assertEquals("Restabeleci a conexão.", persistido.chamado().solucao());
        assertEquals("Luna Exemplo", persistido.chamado().resolvidoPor());
        assertEquals(Duration.ofMinutes(5), persistido.chamado().duracao());
        assertEquals(3, persistido.historico().size());
        assertEquals(2, persistido.anexos().size());
        var evidencia = persistido.anexos().stream().filter(a -> a.tipo() == ChamadosSosDesk.TipoAnexo.RESOLUCAO).findFirst().orElseThrow();
        assertArrayEquals(imagem().conteudo(), reaberto.chamados().anexo(novaSessao, evidencia.id()).conteudo());
        assertTrue(reaberto.chamados().detalhes(novaSessao, semImagem.id()).anexos().isEmpty());
    }

    @Test
    @Timeout(15)
    void apenasUmAtendenteAssumeOChamadoConcorrentemente() throws Exception {
        funcionario(ANA, "RH");
        var agente = criarPrimeiro();
        var segundo = criarSegundo(agente);
        long id = chamados.abrir(entrar(ANA), chamado(1, null)).id();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var largada = new CountDownLatch(1);
            var primeiro = executor.submit(() -> tentarAssumir(agente, id, largada));
            var outro = executor.submit(() -> tentarAssumir(segundo, id, largada));
            largada.countDown();
            boolean a = primeiro.get(8, TimeUnit.SECONDS);
            boolean b = outro.get(8, TimeUnit.SECONDS);
            assertNotEquals(a, b);
            var perdedor = a ? segundo : agente;
            assertThrows(FalhaSosDesk.class, () -> chamados.resolver(perdedor, id, "Sem autorização.", null));
            assertEquals(2, chamados.detalhes(agente, id).historico().size());
        }
    }

    @Test
    void filtraEPesquisaChamadosERejeitaAnexoForjadoSemGravar() {
        funcionario(ANA, "RH");
        var pessoa = entrar(ANA);
        var agente = criarPrimeiro();
        var forjado = new AnexoImagem("problema.png", new byte[]{1, 2, 3}, null);
        assertThrows(FalhaSosDesk.class, () -> chamados.abrir(pessoa, chamado(1, forjado)));
        assertTrue(chamados.listar(agente, ChamadosSosDesk.Filtro.TODOS).isEmpty());
        var aberto = chamados.abrir(pessoa, chamado(10, null));
        LocalDate data = aberto.abertura().atZone(ZoneId.systemDefault()).toLocalDate();
        assertEquals(1, chamados.listar(agente, new ChamadosSosDesk.Filtro(ChamadosSosDesk.Situacao.AGUARDANDO,
                RegrasDoChamado.INTERNET, "URGENTE", "RH", "pessoa", data, aberto.numero())).size());
        assertTrue(chamados.listar(agente, new ChamadosSosDesk.Filtro(null, null, null, "Diretoria", null, null, null)).isEmpty());
        assertTrue(chamados.listar(agente, new ChamadosSosDesk.Filtro(null, null, null, null, null, null, "' OR 1=1")).isEmpty());
        chamados.assumir(agente, aberto.id());
        assertThrows(FalhaSosDesk.class, () -> chamados.resolver(agente, aberto.id(), "Solução válida.", forjado));
        assertNull(chamados.detalhes(pessoa, aberto.id()).chamado().conclusao());
    }

    @Test
    void direcionaSessaoAoPainelDoSeuPerfil() throws Exception {
        funcionario(ANA, "RH");
        var pessoa = entrar(ANA);
        var agente = criarPrimeiro();
        SwingUtilities.invokeAndWait(() -> {
            var painelFuncionario = DesktopSosDesk.painelDoPerfil(ambiente, pessoa, () -> { });
            var painelAtendente = DesktopSosDesk.painelDoPerfil(ambiente, agente, () -> { });
            assertTrue(temBotao(painelFuncionario, "Meus chamados"));
            assertTrue(temBotao(painelFuncionario, "Abrir chamado"));
            assertFalse(temBotao(painelFuncionario, "Convidar atendente"));
            assertTrue(temBotao(painelAtendente, "Chamados"));
            assertTrue(temBotao(painelAtendente, "Convidar atendente"));
            assertFalse(temBotao(painelAtendente, "Abrir chamado"));
        });
    }

    @Test
    void populaDemoComUsuariosEEstadosDistintos() {
        var contas = ComandosLocais.popular(ambiente);
        assertEquals(6, contas.size());
        assertEquals(3, contas.stream().filter(linha -> linha.startsWith("FUNCIONARIO ")).count());
        assertEquals(2, contas.stream().filter(linha -> linha.startsWith("ATENDENTE ")).count());
        assertThrows(FalhaSosDesk.class, () -> ComandosLocais.popular(ambiente));
        var partes = contas.get(1).split("\\s+");
        var agente = auth.entrar(partes[1], partes[2].toCharArray());
        var amostra = chamados.listar(agente, ChamadosSosDesk.Filtro.TODOS);
        assertEquals(3, amostra.size());
        assertEquals(Set.of(ChamadosSosDesk.Situacao.values()), Set.copyOf(amostra.stream().map(ChamadosSosDesk.ChamadoResumo::situacao).toList()));
    }

    private AmbienteSosDesk ambiente() {
        var banco = new BancoSosDesk(pasta.resolve("sosdesk.db"));
        var seguranca = new AutenticacaoSosDesk(banco, "empresa.example", relogio, 10);
        return new AmbienteSosDesk(banco, seguranca, new ChamadosSosDesk(banco, seguranca, relogio));
    }

    private void funcionario(String email, String setor) {
        auth.cadastrarFuncionario("Pessoa Exemplo", email, setor, SENHA, SENHA);
    }

    private AutenticacaoSosDesk.Sessao entrar(String email) { return auth.entrar(email, SENHA); }

    private AutenticacaoSosDesk.Sessao criarPrimeiro() {
        ComandosLocais.criarPrimeiro(ambiente, "Luna Exemplo", LUNA, SENHA, SENHA, relogio);
        return entrar(LUNA);
    }

    private AutenticacaoSosDesk.Sessao criarSegundo(AutenticacaoSosDesk.Sessao primeiro) {
        auth.cadastrarAtendente("Caio Exemplo", CAIO, SENHA, SENHA, auth.gerarConvite(primeiro, CAIO).codigo());
        return entrar(CAIO);
    }

    private boolean tentarAssumir(AutenticacaoSosDesk.Sessao sessao, long id, CountDownLatch largada) throws Exception {
        largada.await();
        try {
            chamados.assumir(sessao, id);
            return true;
        } catch (FalhaSosDesk e) {
            assertTrue(e.getMessage().contains("já foi assumido"));
            return false;
        }
    }

    private static Chamado chamado(int quantidade, AnexoImagem imagem) {
        return new Chamado(RegrasDoChamado.INTERNET, "Comercial", quantidade, "Conexão indisponível.", imagem);
    }

    private static AnexoImagem imagem() throws Exception {
        var bytes = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(12, 8, BufferedImage.TYPE_INT_RGB), "png", bytes));
        return AnexoImagem.validar("captura.png", bytes.toByteArray());
    }

    private static boolean temBotao(Component componente, String texto) {
        if (componente instanceof JButton botao) return botao.getText().equals(texto);
        return componente instanceof Container pai && Stream.of(pai.getComponents()).anyMatch(c -> temBotao(c, texto));
    }

    private static final class Relogio extends Clock {
        private Instant agora = Instant.parse("2025-01-02T12:00:00Z");

        void avancar(Duration intervalo) { agora = agora.plus(intervalo); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return Clock.fixed(agora, zona); }
        @Override public Instant instant() { return agora; }
    }
}
