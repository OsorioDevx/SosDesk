import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

final class ChamadosSosDesk {
    private static final String CONSULTA = """
            SELECT t.*, u.name AS requester, u.department AS department,
                   a.name AS agent, r.name AS resolver
            FROM tickets t JOIN users u ON u.id = t.requester_id
            LEFT JOIN users a ON a.id = t.assigned_agent_id
            LEFT JOIN users r ON r.id = t.resolved_by
            """;
    static final List<String> CATEGORIAS = List.of(RegrasDoChamado.HARDWARE, RegrasDoChamado.SOFTWARE,
            RegrasDoChamado.INTERNET, RegrasDoChamado.ACESSO_E_PERMISSOES);

    private final BancoSosDesk banco;
    private final AutenticacaoSosDesk autenticacao;
    private final Clock relogio;

    ChamadosSosDesk(BancoSosDesk banco, AutenticacaoSosDesk autenticacao) {
        this(banco, autenticacao, Clock.systemUTC());
    }

    ChamadosSosDesk(BancoSosDesk banco, AutenticacaoSosDesk autenticacao, Clock relogio) {
        this.banco = banco;
        this.autenticacao = autenticacao;
        this.relogio = relogio;
    }

    ChamadoResumo abrir(AutenticacaoSosDesk.Sessao sessao, Chamado chamado) {
        if (autenticacao.usuario(sessao).perfil() != AutenticacaoSosDesk.Perfil.FUNCIONARIO) {
            throw new FalhaSosDesk("Acesso não autorizado.");
        }
        if (chamado == null || chamado.categoria() == null || !CATEGORIAS.contains(chamado.categoria())
                || chamado.descricao().indexOf(0) >= 0) {
            throw new FalhaSosDesk("Informe uma categoria e uma descrição válidas.");
        }
        AnexoImagem imagem = validarAnexo(chamado.anexo());
        return banco.acessar(true, c -> {
            var usuario = autenticacao.exigir(c, sessao, AutenticacaoSosDesk.Perfil.FUNCIONARIO);
            long agora = relogio.millis();
            long id;
            try (var comando = c.prepareStatement("""
                    INSERT INTO tickets(requester_id, category, description, affected_employees, priority, status, created_at)
                    VALUES (?, ?, ?, ?, ?, 'AGUARDANDO', ?) RETURNING id
                    """)) {
                comando.setLong(1, usuario.id());
                comando.setString(2, chamado.categoria());
                comando.setString(3, chamado.descricao());
                comando.setInt(4, chamado.funcionariosAfetados());
                comando.setString(5, chamado.prioridade());
                comando.setLong(6, agora);
                try (var r = comando.executeQuery()) {
                    if (!r.next()) throw new SQLException("Registro de ticket sem ID");
                    id = r.getLong(1);
                }
            }
            registrarAnexo(c, id, usuario.id(), imagem, TipoAnexo.PROBLEMA, agora);
            registrarAlteracao(c, id, usuario.id(), null, Situacao.AGUARDANDO, agora);
            return buscar(c, id, usuario);
        });
    }

    List<ChamadoResumo> listar(AutenticacaoSosDesk.Sessao sessao, Filtro filtro) {
        return banco.acessar(false, c -> {
            var usuario = autenticacao.exigir(c, sessao, null);
            StringBuilder sql = new StringBuilder(CONSULTA);
            sql.append(" WHERE (? = 1 OR t.requester_id = ?)");
            List<Object> parametros = new ArrayList<>(List.of(usuario.perfil() == AutenticacaoSosDesk.Perfil.ATENDENTE ? 1 : 0,
                    usuario.id()));
            filtrar(sql, parametros, " AND t.status = ?", filtro.situacao() == null ? null : filtro.situacao().name());
            filtrar(sql, parametros, " AND t.category = ?", filtro.categoria());
            filtrar(sql, parametros, " AND t.priority = ?", filtro.prioridade());
            filtrar(sql, parametros, " AND u.department = ?", filtro.setor());
            if (filtro.data() != null) {
                ZoneId fuso = ZoneId.systemDefault();
                filtrar(sql, parametros, " AND t.created_at >= ?", filtro.data().atStartOfDay(fuso).toInstant().toEpochMilli());
                filtrar(sql, parametros, " AND t.created_at < ?", filtro.data().plusDays(1).atStartOfDay(fuso).toInstant().toEpochMilli());
            }
            sql.append(" ORDER BY t.created_at DESC, t.id DESC");
            try (var comando = c.prepareStatement(sql.toString())) {
                for (int i = 0; i < parametros.size(); i++) comando.setObject(i + 1, parametros.get(i));
                try (var r = comando.executeQuery()) {
                    List<ChamadoResumo> encontrados = new ArrayList<>();
                    String funcionario = termo(filtro.funcionario());
                    String busca = termo(filtro.busca());
                    while (r.next()) {
                        ChamadoResumo item = resumo(r);
                        String solicitante = termo(item.solicitante());
                        if (solicitante.contains(funcionario) && (solicitante.contains(busca)
                                || termo(item.numero()).contains(busca) || Long.toString(item.id()).equals(busca))) {
                            encontrados.add(item);
                        }
                    }
                    return List.copyOf(encontrados);
                }
            }
        });
    }

    Detalhes detalhes(AutenticacaoSosDesk.Sessao sessao, long id) {
        return banco.acessar(false, c -> {
            ChamadoResumo chamado = buscar(c, id, autenticacao.exigir(c, sessao, null));
            List<Anexo> anexos = new ArrayList<>();
            try (var comando = c.prepareStatement("SELECT id, original_filename, attachment_type FROM attachments WHERE ticket_id = ?")) {
                comando.setLong(1, id);
                try (var r = comando.executeQuery()) {
                    while (r.next()) anexos.add(new Anexo(r.getLong(1), r.getString(2), TipoAnexo.valueOf(r.getString(3))));
                }
            }
            List<Alteracao> historico = new ArrayList<>();
            try (var comando = c.prepareStatement("""
                    SELECT h.previous_status, h.new_status, h.created_at, u.name
                    FROM ticket_history h JOIN users u ON h.changed_by = u.id WHERE h.ticket_id = ? ORDER BY h.id
                    """)) {
                comando.setLong(1, id);
                try (var r = comando.executeQuery()) {
                    while (r.next()) historico.add(new Alteracao(situacao(r.getString(1)), situacao(r.getString(2)),
                            Instant.ofEpochMilli(r.getLong(3)), r.getString(4)));
                }
            }
            return new Detalhes(chamado, List.copyOf(anexos), List.copyOf(historico));
        });
    }

    AnexoImagem anexo(AutenticacaoSosDesk.Sessao sessao, long anexoId) {
        return lerAnexo(sessao, anexoId, false);
    }

    AnexoImagem imagemAmpliada(AutenticacaoSosDesk.Sessao sessao, long anexoId) {
        return lerAnexo(sessao, anexoId, true);
    }

    private AnexoImagem lerAnexo(AutenticacaoSosDesk.Sessao sessao, long anexoId, boolean ampliada) {
        var original = banco.acessar(false, c -> {
            var usuario = autenticacao.exigir(c, sessao, null);
            try (var comando = c.prepareStatement("""
                    SELECT a.original_filename, a.content FROM attachments a JOIN tickets t ON t.id = a.ticket_id
                    WHERE a.id = ? AND (? = 1 OR t.requester_id = ?)
                    """)) {
                comando.setLong(1, anexoId);
                limitarUsuario(comando, 2, usuario);
                try (var r = comando.executeQuery()) {
                    if (!r.next()) throw new FalhaSosDesk("Anexo indisponível.");
                    return new AnexoOriginal(r.getString(1), r.getBytes(2));
                }
            }
        });
        try {
            return ampliada ? AnexoImagem.validar(original.nome(), original.bytes(), 760, 530)
                    : AnexoImagem.validar(original.nome(), original.bytes());
        } catch (IOException e) {
            throw new FalhaSosDesk("Não foi possível abrir a imagem armazenada.", e);
        }
    }

    void assumir(AutenticacaoSosDesk.Sessao sessao, long id) {
        banco.acessar(true, c -> {
            var agente = autenticacao.exigir(c, sessao, AutenticacaoSosDesk.Perfil.ATENDENTE);
            try (var comando = c.prepareStatement("""
                    UPDATE tickets SET assigned_agent_id = ?, started_at = max(created_at, ?), status = 'EM_ATENDIMENTO'
                    WHERE id = ? AND status = 'AGUARDANDO' AND assigned_agent_id IS NULL RETURNING started_at
                    """)) {
                comando.setLong(1, agente.id());
                comando.setLong(2, relogio.millis());
                comando.setLong(3, id);
                long inicio;
                try (var r = comando.executeQuery()) {
                    if (!r.next()) throw new FalhaSosDesk("O chamado já foi assumido ou está indisponível. Atualize a lista.");
                    inicio = r.getLong(1);
                }
                registrarAlteracao(c, id, agente.id(), Situacao.AGUARDANDO, Situacao.EM_ATENDIMENTO, inicio);
            }
            return null;
        });
    }

    void resolver(AutenticacaoSosDesk.Sessao sessao, long id, String descricao, AnexoImagem anexo) {
        if (autenticacao.usuario(sessao).perfil() != AutenticacaoSosDesk.Perfil.ATENDENTE) {
            throw new FalhaSosDesk("Acesso não autorizado.");
        }
        String solucao = descricao == null ? "" : descricao.strip();
        if (solucao.codePoints().allMatch(cp -> Character.isWhitespace(cp) || Character.isSpaceChar(cp))
                || Chamado.contarCaracteres(solucao) > 2000 || solucao.indexOf(0) >= 0) {
            throw new FalhaSosDesk("Descreva a solução em até 2.000 caracteres.");
        }
        AnexoImagem imagem = validarAnexo(anexo);
        banco.acessar(true, c -> {
            var agente = autenticacao.exigir(c, sessao, AutenticacaoSosDesk.Perfil.ATENDENTE);
            long conclusao;
            try (var comando = c.prepareStatement("""
                    UPDATE tickets SET status = 'RESOLVIDO', resolved_at = max(started_at, ?),
                        resolution_description = ?, resolved_by = ?
                    WHERE id = ? AND assigned_agent_id = ? AND status = 'EM_ATENDIMENTO' RETURNING resolved_at
                    """)) {
                comando.setLong(1, relogio.millis());
                comando.setString(2, solucao);
                comando.setLong(3, agente.id());
                comando.setLong(4, id);
                comando.setLong(5, agente.id());
                try (var r = comando.executeQuery()) {
                    if (!r.next()) throw new FalhaSosDesk("Apenas o responsável pode concluir um chamado em atendimento.");
                    conclusao = r.getLong(1);
                }
            }
            registrarAnexo(c, id, agente.id(), imagem, TipoAnexo.RESOLUCAO, conclusao);
            registrarAlteracao(c, id, agente.id(), Situacao.EM_ATENDIMENTO, Situacao.RESOLVIDO, conclusao);
            return null;
        });
    }

    private static ChamadoResumo buscar(Connection c, long id, AutenticacaoSosDesk.Usuario usuario) throws SQLException {
        try (var comando = c.prepareStatement(CONSULTA + " WHERE t.id = ? AND (? = 1 OR t.requester_id = ?)")) {
            comando.setLong(1, id);
            limitarUsuario(comando, 2, usuario);
            try (var r = comando.executeQuery()) {
                if (!r.next()) throw new FalhaSosDesk("Chamado indisponível.");
                return resumo(r);
            }
        }
    }

    private static void limitarUsuario(java.sql.PreparedStatement comando, int indice, AutenticacaoSosDesk.Usuario usuario)
            throws SQLException {
        comando.setInt(indice, usuario.perfil() == AutenticacaoSosDesk.Perfil.ATENDENTE ? 1 : 0);
        comando.setLong(indice + 1, usuario.id());
    }

    private static void filtrar(StringBuilder sql, List<Object> parametros, String trecho, Object valor) {
        if (valor != null) {
            sql.append(trecho);
            parametros.add(valor);
        }
    }

    private static ChamadoResumo resumo(ResultSet r) throws SQLException {
        long responsavel = r.getLong("assigned_agent_id");
        Long atendenteId = r.wasNull() ? null : responsavel;
        return new ChamadoResumo(r.getLong("id"), r.getString("ticket_number"), r.getLong("requester_id"),
                r.getString("requester"), r.getString("department"), atendenteId,
                r.getString("agent"), r.getString("category"), r.getString("description"), r.getInt("affected_employees"),
                r.getString("priority"), situacao(r.getString("status")), data(r, "created_at"), data(r, "started_at"),
                data(r, "resolved_at"), r.getString("resolution_description"), r.getString("resolver"));
    }

    private static Instant data(ResultSet r, String campo) throws SQLException {
        long millis = r.getLong(campo);
        return r.wasNull() ? null : Instant.ofEpochMilli(millis);
    }

    private static Situacao situacao(String valor) {
        return valor == null ? null : Situacao.valueOf(valor);
    }

    private static String termo(String valor) {
        return valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
    }

    private static AnexoImagem validarAnexo(AnexoImagem imagem) {
        if (imagem == null) return null;
        String nome = imagem.nome();
        if (nome == null || nome.length() > 255 || nome.contains("/") || nome.contains("\\")
                || nome.codePoints().anyMatch(Character::isISOControl) || imagem.conteudo() == null
                || imagem.conteudo().length > AnexoImagem.LIMITE_BYTES) {
            throw new FalhaSosDesk("Selecione uma imagem PNG, JPG ou JPEG de até 5 MB.");
        }
        try {
            return AnexoImagem.validar(nome, imagem.conteudo().clone());
        } catch (IOException e) {
            throw new FalhaSosDesk(e.getMessage(), e);
        }
    }

    private static void registrarAnexo(Connection c, long chamado, long usuario, AnexoImagem imagem, TipoAnexo tipo, long agora)
            throws SQLException {
        if (imagem == null) return;
        try (var comando = c.prepareStatement("""
                INSERT INTO attachments(ticket_id, uploaded_by, original_filename, storage_key, mime_type, file_size,
                    attachment_type, created_at, content) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            comando.setLong(1, chamado);
            comando.setLong(2, usuario);
            comando.setString(3, imagem.nome());
            comando.setString(4, UUID.randomUUID().toString());
            comando.setString(5, termo(imagem.nome()).endsWith(".png") ? "image/png" : "image/jpeg");
            comando.setInt(6, imagem.conteudo().length);
            comando.setString(7, tipo.name());
            comando.setLong(8, agora);
            comando.setBytes(9, imagem.conteudo());
            comando.executeUpdate();
        }
    }

    private static void registrarAlteracao(Connection c, long chamado, long autor, Situacao anterior, Situacao nova, long agora)
            throws SQLException {
        try (var comando = c.prepareStatement("""
                INSERT INTO ticket_history(ticket_id, changed_by, previous_status, new_status, created_at) VALUES (?, ?, ?, ?, ?)
                """)) {
            comando.setLong(1, chamado);
            comando.setLong(2, autor);
            comando.setString(3, anterior == null ? null : anterior.name());
            comando.setString(4, nova.name());
            comando.setLong(5, agora);
            comando.executeUpdate();
        }
    }

    enum Situacao {
        AGUARDANDO(RegrasDoChamado.STATUS_INICIAL), EM_ATENDIMENTO("Em atendimento"), RESOLVIDO("Resolvido");

        private final String nome;

        Situacao(String nome) { this.nome = nome; }

        @Override public String toString() { return nome; }
    }

    enum TipoAnexo { PROBLEMA, RESOLUCAO }

    record Filtro(Situacao situacao, String categoria, String prioridade, String setor, String funcionario,
                  LocalDate data, String busca) {
        static final Filtro TODOS = new Filtro(null, null, null, null, null, null, null);
    }

    record ChamadoResumo(long id, String numero, long solicitanteId, String solicitante, String setor, Long atendenteId,
                         String atendente, String categoria, String descricao, int funcionariosAfetados, String prioridade,
                         Situacao situacao, Instant abertura, Instant inicio, Instant conclusao, String solucao, String resolvidoPor) {
        Duration duracao() { return conclusao == null ? null : Duration.between(abertura, conclusao); }
    }

    record Anexo(long id, String nome, TipoAnexo tipo) { }
    private record AnexoOriginal(String nome, byte[] bytes) { }
    record Alteracao(Situacao anterior, Situacao nova, Instant data, String autor) { }
    record Detalhes(ChamadoResumo chamado, List<Anexo> anexos, List<Alteracao> historico) { }
}
