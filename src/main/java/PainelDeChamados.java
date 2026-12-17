import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

final class PainelDeChamados extends JPanel {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
    private final AmbienteSosDesk ambiente;
    private final AutenticacaoSosDesk.Sessao sessao;
    private final AutenticacaoSosDesk.Usuario usuario;
    private final boolean suporte;
    private final JPanel conteudo = new JPanel(new BorderLayout());
    private final SosDeskInterface abertura;
    private ChamadosSosDesk.Filtro filtroAtual = ChamadosSosDesk.Filtro.TODOS;

    PainelDeChamados(AmbienteSosDesk ambiente, AutenticacaoSosDesk.Sessao sessao,
                    AutenticacaoSosDesk.Usuario usuario, Runnable sair) {
        super(new BorderLayout());
        this.ambiente = ambiente;
        this.sessao = sessao;
        this.usuario = usuario;
        suporte = usuario.perfil() == AutenticacaoSosDesk.Perfil.ATENDENTE;
        abertura = suporte ? null : new SosDeskInterface(usuario.setor(), chamado -> {
            var salvo = ambiente.chamados().abrir(sessao, chamado);
            detalhes(salvo.id(), "Chamado " + salvo.numero() + " registrado.");
        });
        setBackground(TemaSosDesk.FUNDO);
        add(menu(sair), BorderLayout.WEST);
        add(conteudo, BorderLayout.CENTER);
        visaoGeral();
    }

    private JPanel menu(Runnable sair) {
        JPanel menu = ComponentesSosDesk.coluna();
        menu.setOpaque(true);
        menu.setBackground(TemaSosDesk.LATERAL);
        menu.setPreferredSize(new Dimension(205, 0));
        menu.setBorder(BorderFactory.createEmptyBorder(24, 17, 24, 17));
        menu.add(SosDeskInterface.criarMarca(false));
        menu.add(Box.createVerticalStrut(25));
        menu.add(ComponentesSosDesk.texto(suporte ? "Painel do atendente" : "Painel do funcionário"));
        menu.add(Box.createVerticalStrut(12));
        menu.add(ComponentesSosDesk.botao("Visão geral", false, () -> executar(this::visaoGeral)));
        menu.add(Box.createVerticalStrut(6));
        if (!suporte) {
            menu.add(ComponentesSosDesk.botao("Novo chamado", false, () -> mostrar(abertura)));
            menu.add(Box.createVerticalStrut(6));
        }
        menu.add(ComponentesSosDesk.botao(suporte ? "Chamados" : "Meus chamados", false, this::listar));
        if (suporte) {
            menu.add(Box.createVerticalStrut(6));
            menu.add(ComponentesSosDesk.botao("Convidar atendente", false, this::convite));
        }
        menu.add(Box.createVerticalGlue());
        menu.add(ComponentesSosDesk.botao("Sair", false, sair));
        return menu;
    }

    private void visaoGeral() {
        var itens = ambiente.chamados().listar(sessao, ChamadosSosDesk.Filtro.TODOS);
        JPanel pagina = ComponentesSosDesk.pagina();
        JPanel corpo = ComponentesSosDesk.coluna();
        corpo.add(ComponentesSosDesk.titulo("Olá, " + usuario.nome()));
        corpo.add(Box.createVerticalStrut(6));
        corpo.add(ComponentesSosDesk.texto(suporte ? "Acompanhe a fila de suporte da empresa." : "Acompanhe seus chamados de suporte."));
        corpo.add(Box.createVerticalStrut(20));
        JPanel indicadores = new JPanel(new GridLayout(0, suporte ? 2 : 3, 12, 12));
        indicadores.setOpaque(false);
        indicadores.setAlignmentX(LEFT_ALIGNMENT);
        if (suporte) indicadores.add(indicador("Total de chamados", itens.size(), TemaSosDesk.VIOLETA));
        indicadores.add(indicador(suporte ? "Aguardando atendimento" : "Abertos", contar(itens, ChamadosSosDesk.Situacao.AGUARDANDO), TemaSosDesk.AVISO));
        indicadores.add(indicador("Em atendimento", contar(itens, ChamadosSosDesk.Situacao.EM_ATENDIMENTO), TemaSosDesk.AZUL_MARCA));
        if (suporte) indicadores.add(indicador("Urgentes", itens.stream().filter(t -> "URGENTE".equals(t.prioridade())).count(), TemaSosDesk.ERRO));
        indicadores.add(indicador("Resolvidos", contar(itens, ChamadosSosDesk.Situacao.RESOLVIDO), TemaSosDesk.SUCESSO));
        indicadores.setMaximumSize(new Dimension(Integer.MAX_VALUE, indicadores.getPreferredSize().height));
        corpo.add(indicadores);
        corpo.add(Box.createVerticalStrut(20));
        corpo.add(ComponentesSosDesk.botao(suporte ? "Ver chamados da empresa" : "Abrir chamado", true,
                suporte ? this::listar : () -> mostrar(abertura)));
        pagina.add(ComponentesSosDesk.rolar(corpo));
        mostrar(pagina);
    }

    private static long contar(List<ChamadosSosDesk.ChamadoResumo> itens, ChamadosSosDesk.Situacao situacao) {
        return itens.stream().filter(t -> t.situacao() == situacao).count();
    }

    private static JPanel indicador(String titulo, long quantidade, java.awt.Color cor) {
        JPanel card = ComponentesSosDesk.cartao();
        card.add(ComponentesSosDesk.texto(titulo));
        card.add(Box.createVerticalStrut(8));
        card.add(TemaSosDesk.rotulo(Long.toString(quantidade), Font.BOLD, 28, cor));
        return card;
    }

    private void listar() {
        executar(() -> {
            var encontrados = ambiente.chamados().listar(sessao, filtroAtual);
            JPanel pagina = ComponentesSosDesk.pagina();
            JPanel topo = ComponentesSosDesk.coluna();
            topo.add(ComponentesSosDesk.titulo(suporte ? "Chamados da empresa" : "Meus chamados"));
            topo.add(Box.createVerticalStrut(12));
            if (suporte) topo.add(filtros());
            JLabel total = ComponentesSosDesk.texto(encontrados.size() + " chamado(s) encontrado(s)");
            topo.add(total);
            pagina.add(topo, BorderLayout.NORTH);
            JTable tabela = tabela(encontrados);
            var rolagem = ComponentesSosDesk.rolar(tabela);
            rolagem.setColumnHeaderView(tabela.getTableHeader());
            pagina.add(rolagem, BorderLayout.CENTER);

            JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            acoes.setOpaque(false);
            var ver = ComponentesSosDesk.botao("Ver detalhes", true, () -> executar(() -> {
                int linha = tabela.getSelectedRow();
                if (linha >= 0) detalhes(encontrados.get(tabela.convertRowIndexToModel(linha)).id(), null);
            }));
            ver.setEnabled(false);
            tabela.getSelectionModel().addListSelectionListener(evento -> ver.setEnabled(tabela.getSelectedRow() >= 0));
            acoes.add(ver);
            acoes.add(ComponentesSosDesk.botao("Atualizar", false, this::listar));
            pagina.add(acoes, BorderLayout.SOUTH);
            mostrar(pagina);
        });
    }

    private JPanel filtros() {
        JPanel grupo = ComponentesSosDesk.coluna();
        JPanel controles = new JPanel(new GridLayout(0, 3, 8, 0));
        controles.setOpaque(false);
        controles.setAlignmentX(LEFT_ALIGNMENT);
        var busca = textoFiltro(filtroAtual.busca());
        var funcionario = textoFiltro(filtroAtual.funcionario());
        var data = textoFiltro(filtroAtual.data() == null ? null : filtroAtual.data().toString());
        var estado = combo(List.of("Aguardando atendimento", "Em atendimento", "Resolvido"),
                filtroAtual.situacao() == null ? null : filtroAtual.situacao().toString());
        var categoria = combo(ChamadosSosDesk.CATEGORIAS, filtroAtual.categoria());
        var prioridade = combo(List.of("NORMAL", "URGENTE"), filtroAtual.prioridade());
        var setor = combo(Chamado.SETORES, filtroAtual.setor());
        adicionarFiltro(controles, "Número ou solicitante", busca);
        adicionarFiltro(controles, "Funcionário", funcionario);
        adicionarFiltro(controles, "Data (AAAA-MM-DD)", data);
        adicionarFiltro(controles, "Status", estado);
        adicionarFiltro(controles, "Categoria", categoria);
        adicionarFiltro(controles, "Prioridade", prioridade);
        adicionarFiltro(controles, "Setor", setor);
        grupo.add(controles);
        JLabel erro = ComponentesSosDesk.texto(" ");
        erro.setForeground(TemaSosDesk.ERRO);
        grupo.add(ComponentesSosDesk.botao("Aplicar filtros", false, () -> {
            LocalDate abertura;
            try {
                String valor = data.getText().strip();
                abertura = valor.isBlank() ? null : LocalDate.parse(valor);
                if (abertura != null && (abertura.getYear() < 1 || abertura.getYear() > 9999)) {
                    erro.setText("Use uma data válida no formato AAAA-MM-DD.");
                    return;
                }
            } catch (DateTimeParseException e) {
                erro.setText("Use uma data válida no formato AAAA-MM-DD.");
                return;
            }
            ChamadosSosDesk.Situacao situacao = estado.getSelectedIndex() > 0
                    ? ChamadosSosDesk.Situacao.values()[estado.getSelectedIndex() - 1] : null;
            filtroAtual = new ChamadosSosDesk.Filtro(situacao, selecionado(categoria), selecionado(prioridade),
                    selecionado(setor), funcionario.getText(), abertura, busca.getText());
            listar();
        }));
        grupo.add(erro);
        grupo.add(Box.createVerticalStrut(5));
        return grupo;
    }

    private static JTextField textoFiltro(String valor) {
        var campo = ComponentesSosDesk.entrada(14);
        campo.setText(valor);
        return campo;
    }

    private static JComboBox<String> combo(List<String> opcoes, String valor) {
        var combo = new JComboBox<String>();
        combo.addItem("Todos");
        opcoes.forEach(combo::addItem);
        if (valor != null) combo.setSelectedItem(valor);
        TemaSosDesk.estilizarCombo(combo);
        return combo;
    }

    private static String selecionado(JComboBox<String> combo) {
        return combo.getSelectedIndex() > 0 ? (String) combo.getSelectedItem() : null;
    }

    private static void adicionarFiltro(JPanel painel, String titulo, JComponent campo) {
        JPanel coluna = ComponentesSosDesk.coluna();
        ComponentesSosDesk.campo(coluna, titulo, campo);
        painel.add(coluna);
    }

    private JTable tabela(List<ChamadosSosDesk.ChamadoResumo> chamados) {
        String[] colunas = {"Número", "Solicitante", "Categoria", "Descrição", "Abertura", "Prioridade", "Status", "Atendente"};
        JTable tabela = new JTable(new AbstractTableModel() {
            @Override public int getRowCount() { return chamados.size(); }
            @Override public int getColumnCount() { return colunas.length; }
            @Override public String getColumnName(int coluna) { return colunas[coluna]; }
            @Override public Object getValueAt(int linha, int coluna) {
                var t = chamados.get(linha);
                return switch (coluna) {
                    case 0 -> t.numero();
                    case 1 -> t.solicitante();
                    case 2 -> t.categoria();
                    case 3 -> t.descricao().strip().lines().findFirst().orElse("");
                    case 4 -> formatar(t.abertura());
                    case 5 -> t.prioridade();
                    case 6 -> t.situacao();
                    case 7 -> disponivel(t.atendente());
                    default -> throw new IndexOutOfBoundsException(coluna);
                };
            }
        });
        if (!suporte) tabela.removeColumn(tabela.getColumnModel().getColumn(1));
        tabela.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] larguras = {84, 110, 110, 137, 125, 72, 142, 100};
        for (var enumColunas = tabela.getColumnModel().getColumns(); enumColunas.hasMoreElements();) {
            var coluna = enumColunas.nextElement();
            coluna.setPreferredWidth(larguras[coluna.getModelIndex()]);
        }
        tabela.setRowHeight(36);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setFillsViewportHeight(true);
        tabela.setBackground(TemaSosDesk.CAMPO);
        tabela.setForeground(TemaSosDesk.TEXTO);
        tabela.setSelectionBackground(TemaSosDesk.SELECAO);
        tabela.setSelectionForeground(TemaSosDesk.TEXTO);
        tabela.setGridColor(TemaSosDesk.BORDA);
        tabela.setFont(TemaSosDesk.fonte(Font.PLAIN, 13));
        tabela.getTableHeader().setBackground(TemaSosDesk.CARTAO);
        tabela.getTableHeader().setForeground(TemaSosDesk.TEXTO);
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getTableHeader().setDefaultRenderer((t, valor, selecionado, foco, linha, coluna) -> {
            JLabel item = TemaSosDesk.rotulo(valor.toString(), Font.BOLD, 13, TemaSosDesk.TEXTO);
            item.setOpaque(true);
            item.setBackground(TemaSosDesk.CARTAO);
            item.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
            return item;
        });
        tabela.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionado, boolean foco, int linha, int coluna) {
                putClientProperty("html.disable", true);
                super.getTableCellRendererComponent(t, valor, selecionado, foco, linha, coluna);
                boolean urgente = t.convertColumnIndexToModel(coluna) == 5 && "URGENTE".equals(valor);
                setForeground(urgente ? TemaSosDesk.ERRO : TemaSosDesk.TEXTO);
                setBackground(selecionado ? TemaSosDesk.SELECAO : TemaSosDesk.CAMPO);
                setFont(TemaSosDesk.fonte(urgente ? Font.BOLD : Font.PLAIN, 13));
                return this;
            }
        });
        return tabela;
    }

    private void detalhes(long id, String aviso) {
        var dados = ambiente.chamados().detalhes(sessao, id);
        var t = dados.chamado();
        JPanel pagina = ComponentesSosDesk.pagina();
        JPanel corpo = ComponentesSosDesk.cartao();
        corpo.add(ComponentesSosDesk.titulo("Chamado " + t.numero()));
        if (aviso != null) corpo.add(TemaSosDesk.rotulo(aviso, Font.BOLD, 13, TemaSosDesk.SUCESSO));
        corpo.add(Box.createVerticalStrut(12));
        JPanel informacoes = gradeDeDetalhes();
        dado(informacoes, "Status", t.situacao().toString());
        dado(informacoes, "Prioridade", t.prioridade());
        dado(informacoes, "Solicitante", t.solicitante());
        dado(informacoes, "Setor", disponivel(t.setor()));
        dado(informacoes, "Atendente", t.atendente() == null ? "Sem responsável" : t.atendente());
        dado(informacoes, "Categoria", t.categoria());
        dado(informacoes, "Funcionários afetados", Integer.toString(t.funcionariosAfetados()));
        dado(informacoes, "Abertura", formatar(t.abertura()));
        if (t.inicio() != null) dado(informacoes, "Início do atendimento", formatar(t.inicio()));
        corpo.add(informacoes);
        textoLongo(corpo, "Descrição do problema", t.descricao());
        mostrarAnexo(corpo, dados.anexos(), ChamadosSosDesk.TipoAnexo.PROBLEMA);
        if (t.conclusao() != null) {
            JPanel resolucao = gradeDeDetalhes();
            dado(resolucao, "Resolvido por", t.resolvidoPor());
            dado(resolucao, "Conclusão", formatar(t.conclusao()));
            dado(resolucao, "Tempo decorrido", formatar(t.duracao()));
            corpo.add(resolucao);
            textoLongo(corpo, "Solução aplicada", t.solucao());
            mostrarAnexo(corpo, dados.anexos(), ChamadosSosDesk.TipoAnexo.RESOLUCAO);
        }
        corpo.add(ComponentesSosDesk.titulo("Histórico de status"));
        String[] eventos = dados.historico().stream().map(h -> formatar(h.data()) + " · " + h.autor() + " · "
                + (h.anterior() == null ? "" : h.anterior() + " → ") + h.nova()).toArray(String[]::new);
        JList<String> historico = new JList<>(eventos);
        historico.putClientProperty("html.disable", true);
        historico.setCellRenderer((lista, linha, indice, selecionado, foco) -> {
            JLabel item = ComponentesSosDesk.texto(linha);
            item.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
            item.setOpaque(true);
            item.setBackground(selecionado ? TemaSosDesk.SELECAO : TemaSosDesk.CAMPO);
            return item;
        });
        historico.setVisibleRowCount(Math.min(5, eventos.length));
        var rolagemEventos = ComponentesSosDesk.rolar(historico);
        rolagemEventos.setMaximumSize(new Dimension(Integer.MAX_VALUE, rolagemEventos.getPreferredSize().height));
        rolagemEventos.setAlignmentX(LEFT_ALIGNMENT);
        corpo.add(rolagemEventos);
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acoes.setOpaque(false);
        acoes.add(ComponentesSosDesk.botao("Voltar para a lista", false, this::listar));
        if (suporte && t.situacao() == ChamadosSosDesk.Situacao.AGUARDANDO) {
            acoes.add(ComponentesSosDesk.botao("Assumir chamado", true, () -> executar(() -> {
                ambiente.chamados().assumir(sessao, id);
                detalhes(id, "Chamado assumido com sucesso.");
            })));
        } else if (suporte && t.situacao() == ChamadosSosDesk.Situacao.EM_ATENDIMENTO && t.atendenteId() != null
                && t.atendenteId() == usuario.id()) {
            acoes.add(ComponentesSosDesk.botao("Registrar resolução", true, () -> mostrar(new ResolucaoSosDesk(
                    t.numero(), () -> executar(() -> detalhes(id, null)), (solucao, imagem) -> {
                        ambiente.chamados().resolver(sessao, id, solucao, imagem);
                        detalhes(id, "Chamado concluído.");
                    }))));
        }
        pagina.add(ComponentesSosDesk.rolar(corpo));
        pagina.add(acoes, BorderLayout.SOUTH);
        mostrar(pagina);
    }

    private void mostrarAnexo(JPanel painel, List<ChamadosSosDesk.Anexo> anexos, ChamadosSosDesk.TipoAnexo tipo) {
        String rotulo = tipo == ChamadosSosDesk.TipoAnexo.PROBLEMA ? "Imagem do problema" : "Evidência da resolução";
        painel.add(ComponentesSosDesk.texto(rotulo));
        var entrada = anexos.stream().filter(imagem -> imagem.tipo() == tipo).findFirst();
        if (entrada.isEmpty()) {
            painel.add(ComponentesSosDesk.texto("Sem anexo"));
        } else {
            try {
                AnexoImagem imagem = ambiente.chamados().anexo(sessao, entrada.get().id());
                JLabel previa = ComponentesSosDesk.texto(imagem.nome());
                previa.setIcon(new ImageIcon(imagem.previa()));
                previa.setVerticalTextPosition(JLabel.BOTTOM);
                previa.setHorizontalTextPosition(JLabel.CENTER);
                painel.add(previa);
                painel.add(ComponentesSosDesk.botao("Ampliar imagem", false,
                        () -> executar(() -> ampliarImagem(entrada.get().id()))));
            } catch (FalhaSosDesk e) {
                painel.add(ComponentesSosDesk.texto(e.getMessage()));
            }
        }
        painel.add(Box.createVerticalStrut(12));
    }

    private void ampliarImagem(long id) {
        AnexoImagem imagem = ambiente.chamados().imagemAmpliada(sessao, id);
        var janela = new JDialog(SwingUtilities.getWindowAncestor(this), "Imagem do chamado",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel pagina = ComponentesSosDesk.pagina();
        JLabel previa = ComponentesSosDesk.texto(imagem.nome());
        previa.setIcon(new ImageIcon(imagem.previa()));
        previa.setHorizontalAlignment(JLabel.CENTER);
        previa.setHorizontalTextPosition(JLabel.CENTER);
        previa.setVerticalTextPosition(JLabel.BOTTOM);
        pagina.add(ComponentesSosDesk.rolar(previa));
        pagina.add(ComponentesSosDesk.botao("Fechar", false, janela::dispose), BorderLayout.SOUTH);
        janela.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        janela.setContentPane(pagina);
        janela.pack();
        janela.setLocationRelativeTo(this);
        janela.setVisible(true);
    }

    private void convite() {
        JPanel pagina = ComponentesSosDesk.pagina();
        JPanel convite = ComponentesSosDesk.cartao();
        convite.add(ComponentesSosDesk.titulo("Convidar atendente"));
        convite.add(Box.createVerticalStrut(12));
        var email = ComponentesSosDesk.entrada(25);
        var codigo = ComponentesSosDesk.entrada(30);
        codigo.setEditable(false);
        JLabel validade = ComponentesSosDesk.texto("O convite vale para um único e-mail por 24 horas.");
        ComponentesSosDesk.campo(convite, "E-mail corporativo do convidado", email);
        ComponentesSosDesk.campo(convite, "Código de convite", codigo);
        convite.add(validade);
        convite.add(Box.createVerticalStrut(12));
        convite.add(ComponentesSosDesk.botao("Gerar convite", true, () -> {
            codigo.setText("");
            try {
                var conviteCriado = ambiente.autenticacao().gerarConvite(sessao, email.getText());
                codigo.setText(conviteCriado.codigo());
                validade.setForeground(TemaSosDesk.SUCESSO);
                validade.setText("Válido até " + formatar(conviteCriado.validade()) + ". Compartilhe somente com o destinatário.");
            } catch (FalhaSosDesk e) {
                validade.setForeground(TemaSosDesk.ERRO);
                validade.setText(e.getMessage());
            }
        }));
        pagina.add(convite, BorderLayout.NORTH);
        mostrar(pagina);
    }

    private static void dado(JPanel painel, String rotulo, String valor) {
        JPanel campo = ComponentesSosDesk.coluna();
        campo.add(ComponentesSosDesk.texto(rotulo));
        JLabel parte = TemaSosDesk.rotulo(valor, Font.BOLD, 14, TemaSosDesk.TEXTO);
        parte.putClientProperty("html.disable", true);
        parte.setToolTipText(rotulo + " — " + valor);
        campo.add(parte);
        campo.add(Box.createVerticalStrut(10));
        painel.add(campo);
    }

    private static JPanel gradeDeDetalhes() {
        JPanel painel = new JPanel(new GridLayout(0, 2, 12, 0));
        painel.setOpaque(false);
        painel.setAlignmentX(LEFT_ALIGNMENT);
        return painel;
    }

    private static void textoLongo(JPanel painel, String titulo, String conteudo) {
        painel.add(ComponentesSosDesk.texto(titulo));
        var campo = ComponentesSosDesk.rolar(ComponentesSosDesk.area(conteudo, 4, false));
        campo.setAlignmentX(LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        painel.add(campo);
        painel.add(Box.createVerticalStrut(10));
    }

    private static String disponivel(String texto) {
        return texto == null ? "Não informado" : texto;
    }

    private static String formatar(Instant data) { return DATA.format(data); }

    private static String formatar(Duration duracao) {
        return "%d d, %02d h, %02d min, %02d s".formatted(duracao.toDays(), duracao.toHoursPart(), duracao.toMinutesPart(),
                duracao.toSecondsPart());
    }

    private void mostrar(JComponent pagina) {
        conteudo.removeAll();
        conteudo.add(pagina, BorderLayout.CENTER);
        conteudo.revalidate();
        conteudo.repaint();
    }

    private void executar(Runnable acao) {
        try {
            acao.run();
        } catch (FalhaSosDesk e) {
            JPanel erro = ComponentesSosDesk.pagina();
            erro.add(TemaSosDesk.rotulo(e.getMessage(), Font.PLAIN, 14, TemaSosDesk.ERRO), BorderLayout.NORTH);
            erro.add(ComponentesSosDesk.botao("Voltar aos chamados", false, this::listar), BorderLayout.SOUTH);
            mostrar(erro);
        }
    }
}
