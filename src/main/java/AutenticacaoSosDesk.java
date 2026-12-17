import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import at.favre.lib.crypto.bcrypt.BCrypt;

final class AutenticacaoSosDesk {
    private static final Pattern EMAIL = Pattern.compile("[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9-]+(?:\\.[a-z0-9-]+)+");
    private static final Duration JANELA_LOGIN = Duration.ofMinutes(10);
    private static final Duration VALIDADE_CONVITE = Duration.ofHours(24);
    private static final Duration VALIDADE_SESSAO = Duration.ofHours(8);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final BancoSosDesk banco;
    private final Clock relogio;
    private final int custoBcrypt;
    private final String dominioCorporativo;
    private final String hashInexistente;
    private final Map<UUID, SessaoAtiva> sessoes = new ConcurrentHashMap<>();

    AutenticacaoSosDesk(BancoSosDesk banco, String dominioCorporativo) {
        this(banco, dominioCorporativo, Clock.systemUTC(), 12);
    }

    AutenticacaoSosDesk(BancoSosDesk banco, String dominioCorporativo, Clock relogio, int custoBcrypt) {
        this.banco = banco;
        this.relogio = relogio;
        this.custoBcrypt = custoBcrypt;
        this.dominioCorporativo = normalizar(dominioCorporativo);
        hashInexistente = BCrypt.withDefaults().hashToString(custoBcrypt, gerarCodigo().toCharArray());
    }

    void cadastrarFuncionario(String nome, String email, String setor, char[] senha, char[] confirmacao) {
        if (setor == null || !Chamado.SETORES.contains(setor)) throw new FalhaSosDesk("Selecione seu setor.");
        Cadastro dados = prepararCadastro(nome, email, senha, confirmacao);
        banco.acessar(true, c -> {
            inserir(c, dados, setor, Perfil.FUNCIONARIO, relogio.millis());
            return null;
        });
    }

    void cadastrarAtendente(String nome, String email, char[] senha, char[] confirmacao, String codigo) {
        String convite = codigo == null ? "" : codigo.strip();
        if (!convite.matches("[A-Za-z0-9_-]{43}")) throw conviteInvalido();
        Cadastro dados = prepararCadastro(nome, email, senha, confirmacao);
        banco.acessar(true, c -> {
            long agora = relogio.millis();
            try (var usar = c.prepareStatement("""
                    UPDATE agent_invites SET used_at = ? WHERE email = ? AND token_hash = ?
                    AND used_at IS NULL AND expires_at > ?
                    AND created_by IN (SELECT id FROM users WHERE role = 'ATENDENTE' AND active = 1)
                    """)) {
                usar.setLong(1, agora);
                usar.setString(2, dados.email());
                usar.setString(3, resumirCodigo(convite));
                usar.setLong(4, agora);
                if (usar.executeUpdate() != 1) throw conviteInvalido();
            }
            inserir(c, dados, null, Perfil.ATENDENTE, agora);
            return null;
        });
    }

    Convite gerarConvite(Sessao sessao, String email) {
        String destinatario = validarEmail(email);
        String codigo = gerarCodigo();
        return banco.acessar(true, c -> {
            Usuario autor = exigir(c, sessao, Perfil.ATENDENTE);
            if (procurar(c, destinatario) != null) throw new FalhaSosDesk("Já existe uma conta com esse e-mail.");
            Instant agora = relogio.instant();
            Instant validade = agora.plus(VALIDADE_CONVITE);
            try (var comando = c.prepareStatement("""
                    INSERT INTO agent_invites(email, token_hash, created_by, created_at, expires_at) VALUES (?, ?, ?, ?, ?)
                    """)) {
                comando.setString(1, destinatario);
                comando.setString(2, resumirCodigo(codigo));
                comando.setLong(3, autor.id());
                comando.setLong(4, agora.toEpochMilli());
                comando.setLong(5, validade.toEpochMilli());
                comando.executeUpdate();
            }
            return new Convite(codigo, validade);
        });
    }

    Sessao entrar(String email, char[] senha) {
        String endereco = normalizar(email);
        String chave = endereco.length() <= 254 && EMAIL.matcher(endereco).matches() ? endereco : "";
        long agora = relogio.millis();
        Usuario usuario = banco.acessar(true, c -> {
            try (var limpar = c.prepareStatement("DELETE FROM login_failures WHERE failed_at <= ?")) {
                limpar.setLong(1, agora - JANELA_LOGIN.toMillis());
                limpar.executeUpdate();
            }
            try (var contar = c.prepareStatement("SELECT COUNT(*), COUNT(*) FILTER (WHERE email = ?) FROM login_failures")) {
                contar.setString(1, chave);
                try (var limite = contar.executeQuery()) {
                    if (limite.next() && (limite.getInt(1) >= 40 || limite.getInt(2) >= 5)) {
                        throw new FalhaSosDesk("Muitas tentativas de login. Aguarde alguns minutos e tente novamente.");
                    }
                }
            }
            Credencial credencial = procurar(c, chave);
            String hash = credencial == null ? hashInexistente : credencial.hash();
            boolean verificada = senhaPermitida(senha) && BCrypt.verifyer().verify(senha, hash).verified;
            if (verificada && credencial != null && credencial.ativa()) {
                try (var apagar = c.prepareStatement("DELETE FROM login_failures WHERE email = ?")) {
                    apagar.setString(1, chave);
                    apagar.executeUpdate();
                }
                return credencial.usuario();
            }
            try (var falha = c.prepareStatement("INSERT INTO login_failures(email, failed_at) VALUES (?, ?)")) {
                falha.setString(1, chave);
                falha.setLong(2, agora);
                falha.executeUpdate();
            }
            return null;
        });
        if (usuario == null) throw new FalhaSosDesk("E-mail ou senha inválidos.");
        Instant inicio = relogio.instant();
        sessoes.values().removeIf(sessao -> !inicio.isBefore(sessao.validade()));
        Sessao sessao = new Sessao(UUID.randomUUID());
        sessoes.put(sessao.chave(), new SessaoAtiva(usuario.id(), inicio.plus(VALIDADE_SESSAO)));
        return sessao;
    }

    void sair(Sessao sessao) {
        if (sessao != null && sessao.chave() != null) sessoes.remove(sessao.chave());
    }

    Usuario usuario(Sessao sessao) {
        return banco.acessar(false, c -> exigir(c, sessao, null));
    }

    Usuario exigir(Connection c, Sessao sessao, Perfil permissao) throws SQLException {
        SessaoAtiva ativa = sessao == null || sessao.chave() == null ? null : sessoes.get(sessao.chave());
        if (ativa == null || !relogio.instant().isBefore(ativa.validade())) {
            throw new FalhaSosDesk("Sua sessão terminou. Entre novamente.");
        }
        try (var comando = c.prepareStatement("SELECT id, name, email, department, role FROM users WHERE id = ? AND active = 1")) {
            comando.setLong(1, ativa.usuario());
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) throw new FalhaSosDesk("Sua sessão terminou. Entre novamente.");
                Usuario usuario = lerUsuario(resultado);
                if (permissao != null && usuario.perfil() != permissao) throw new FalhaSosDesk("Acesso não autorizado.");
                return usuario;
            }
        }
    }

    Cadastro prepararCadastro(String nome, String email, char[] senha, char[] confirmacao) {
        String nomeCompleto = nome == null ? "" : nome.strip();
        if (nomeCompleto.length() < 3 || nomeCompleto.length() > 120
                || nomeCompleto.split("\\s+").length < 2 || nomeCompleto.codePoints().anyMatch(Character::isISOControl)) {
            throw new FalhaSosDesk("Informe seu nome completo.");
        }
        String endereco = validarEmail(email);
        if (!senhaPermitida(senha) || Character.codePointCount(senha, 0, senha.length) < 12) {
            throw new FalhaSosDesk("Use uma senha de pelo menos 12 caracteres e até 72 bytes.");
        }
        if (!Arrays.equals(senha, confirmacao)) throw new FalhaSosDesk("A confirmação deve ser igual à senha.");
        return new Cadastro(nomeCompleto, endereco, BCrypt.withDefaults().hashToString(custoBcrypt, senha));
    }

    static void inserir(Connection c, Cadastro dados, String setor, Perfil perfil, long agora) throws SQLException {
        try (var comando = c.prepareStatement("""
                INSERT INTO users(name, email, password_hash, department, role, created_at)
                VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(email) DO NOTHING
                """)) {
            comando.setString(1, dados.nome());
            comando.setString(2, dados.email());
            comando.setString(3, dados.hash());
            comando.setString(4, setor);
            comando.setString(5, perfil.name());
            comando.setLong(6, agora);
            if (comando.executeUpdate() != 1) throw new FalhaSosDesk("Já existe uma conta com esse e-mail.");
        }
    }

    private String validarEmail(String texto) {
        String email = normalizar(texto);
        if (email.length() > 254 || !EMAIL.matcher(email).matches() || email.startsWith(".") || email.contains("..")
                || email.contains(".@") || email.substring(0, email.indexOf('@')).length() > 64) {
            throw new FalhaSosDesk("Informe um e-mail corporativo válido.");
        }
        if (!dominioCorporativo.isEmpty() && !email.endsWith("@" + dominioCorporativo)) {
            throw new FalhaSosDesk("Use um e-mail do domínio corporativo configurado.");
        }
        return email;
    }

    private static boolean senhaPermitida(char[] senha) {
        if (senha == null || senha.length == 0 || senha.length > 72 || CharBuffer.wrap(senha).chars().allMatch(Character::isWhitespace)) {
            return false;
        }
        var bytes = StandardCharsets.UTF_8.encode(CharBuffer.wrap(senha));
        boolean permitido = bytes.remaining() <= 72;
        Arrays.fill(bytes.array(), (byte) 0);
        return permitido;
    }

    private static Credencial procurar(Connection c, String email) throws SQLException {
        try (var comando = c.prepareStatement("SELECT * FROM users WHERE email = ?")) {
            comando.setString(1, email);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? new Credencial(lerUsuario(resultado), resultado.getString("password_hash"),
                        resultado.getBoolean("active")) : null;
            }
        }
    }

    private static Usuario lerUsuario(ResultSet r) throws SQLException {
        return new Usuario(r.getLong("id"), r.getString("name"), r.getString("email"), r.getString("department"),
                Perfil.valueOf(r.getString("role")));
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.strip().toLowerCase(Locale.ROOT);
    }

    static String gerarCodigo() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String resumirCodigo(String codigo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static FalhaSosDesk conviteInvalido() {
        return new FalhaSosDesk("Convite inválido, expirado ou já usado para este e-mail.");
    }

    enum Perfil { FUNCIONARIO, ATENDENTE }
    record Sessao(UUID chave) { }
    record Usuario(long id, String nome, String email, String setor, Perfil perfil) { }
    record Convite(String codigo, Instant validade) { }
    record Cadastro(String nome, String email, String hash) { }
    private record Credencial(Usuario usuario, String hash, boolean ativa) { }
    private record SessaoAtiva(long usuario, Instant validade) { }
}
