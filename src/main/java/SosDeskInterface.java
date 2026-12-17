import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.text.AttributedString;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.TransferHandler;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

public final class SosDeskInterface extends JPanel {
    private static final String TEXTO_DE_AJUDA = "Descreva brevemente o problema encontrado...";
    private static final String LIMITE_ATINGIDO = "A descrição deve ter até 500 caracteres.";
    private static final DateTimeFormatter DATA_DO_CHAMADO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private static final String NOVO = "Novo chamado";
    private static final String HISTORICO = "Histórico de chamados";
    private static final String ANEXO_VAZIO = "Arraste uma imagem aqui";

    private final ButtonGroup categorias = new ButtonGroup();
    private JToggleButton primeiraCategoria;
    private final JComboBox<String> setor = new JComboBox<>();
    private final JTextField quantidade = new JTextField(18);
    private final JTextArea descricao = new JTextArea(4, 24) {
        @Override
        protected void paintComponent(Graphics graficos) {
            super.paintComponent(graficos);
            if (getText().isEmpty()) {
                Graphics2D texto = (Graphics2D) graficos.create();
                try {
                    texto.setColor(TemaSosDesk.SECUNDARIO);
                    var ajuda = new AttributedString(TEXTO_DE_AJUDA);
                    ajuda.addAttribute(TextAttribute.FONT, getFont());
                    var linhas = new LineBreakMeasurer(ajuda.getIterator(), texto.getFontRenderContext());
                    var margem = getInsets();
                    int largura = Math.max(1, getWidth() - margem.left - margem.right);
                    float y = margem.top;
                    while (linhas.getPosition() < TEXTO_DE_AJUDA.length()) {
                        var linha = linhas.nextLayout(largura);
                        y += linha.getAscent();
                        linha.draw(texto, margem.left, y);
                        y += linha.getDescent() + linha.getLeading();
                    }
                } finally {
                    texto.dispose();
                }
            }
        }
    };
    private final JLabel contador = rotulo("0 / 500", Font.PLAIN, 13, TemaSosDesk.SECUNDARIO);
    private final JLabel previa = rotulo(ANEXO_VAZIO, Font.PLAIN, 13, TemaSosDesk.SECUNDARIO);
    private final JButton selecionar = new JButton("Selecionar imagem");
    private final JButton remover = new JButton("Remover");
    private final JButton registrar = new JButton("Registrar chamado");
    private final JTextArea mensagem = new JTextArea(" ", 2, 24);
    private final JLabel confirmacao = rotulo("Chamado registrado", Font.BOLD, 13, TemaSosDesk.SUCESSO);
    private final JPanel paginas = new JPanel(new CardLayout());
    private final JToggleButton irParaNovo = new JToggleButton(NOVO);
    private final JToggleButton irParaHistorico = new JToggleButton("Histórico");
    private final DefaultListModel<HistoricoDeChamados.Registro> registros = new DefaultListModel<>();
    private final JList<HistoricoDeChamados.Registro> historico = new JList<>(registros);
    private final JLabel mensagemHistorico = rotulo("Nenhum chamado registrado.", Font.PLAIN, 13, TemaSosDesk.SECUNDARIO);
    private final JLabel categoriaRegistrada = rotulo("—", Font.BOLD, 16, TemaSosDesk.TEXTO);
    private final JLabel setorRegistrado = rotulo("—", Font.BOLD, 16, TemaSosDesk.TEXTO);
    private final JLabel quantidadeRegistrada = rotulo("—", Font.BOLD, 16, TemaSosDesk.TEXTO);
    private final JLabel prioridadeRegistrada = indicador();
    private final JLabel statusRegistrado = indicador();
    private final JTextArea descricaoRegistrada = new JTextArea("—", 4, 24);
    private final JLabel anexoRegistrado = rotulo("—", Font.PLAIN, 13, TemaSosDesk.SECUNDARIO);
    private final HistoricoDeChamados arquivo;
    private final Consumer<Chamado> aberturaEmpresa;
    private AnexoImagem anexo;
    private boolean carregandoImagem;

    SosDeskInterface(HistoricoDeChamados arquivo) {
        super(new BorderLayout());
        this.arquivo = arquivo;
        aberturaEmpresa = null;
        inicializarCampos();

        paginas.setOpaque(false);
        paginas.add(criarPagina(NOVO, "Informe o problema e quem foi afetado.", IconeSosDesk.MAIS, criarFormulario()), NOVO);
        paginas.add(criarPagina(HISTORICO, "Consulte os registros e seus detalhes.", IconeSosDesk.HISTORICO, criarResumo()), HISTORICO);
        add(criarMenu(), BorderLayout.WEST);
        add(paginas, BorderLayout.CENTER);
        mostrarPagina(NOVO);

        atualizarCampos();
        try {
            registros.addAll(arquivo.listar());
            if (!registros.isEmpty()) {
                historico.setSelectedIndex(0);
            }
        } catch (IOException e) {
            mensagemHistorico.setText("Não foi possível abrir o histórico.");
        }
    }

    SosDeskInterface(String departamento, Consumer<Chamado> aberturaEmpresa) {
        super(new BorderLayout());
        arquivo = null;
        this.aberturaEmpresa = aberturaEmpresa;
        inicializarCampos();
        setor.setSelectedItem(departamento);
        setor.setEnabled(false);
        add(criarPagina(NOVO, "Informe o problema e quem foi afetado.", IconeSosDesk.MAIS, criarFormulario()));
        atualizarCampos();
    }

    private void inicializarCampos() {
        setor.addItem("Selecione seu setor");
        Chamado.SETORES.forEach(setor::addItem);
        setBackground(TemaSosDesk.FUNDO);
        registrar.addActionListener(evento -> registrarChamado());
        selecionar.addActionListener(evento -> selecionarImagem());
        remover.addActionListener(evento -> {
            anexo = null;
            exibirAnexo(previa, null, ANEXO_VAZIO);
            mensagem.setText(" ");
            atualizarCampos();
        });
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            DesktopSosDesk.iniciar();
            return;
        }
        if (!java.util.Arrays.equals(args, new String[]{"--legado"})) {
            System.err.println("Use SosDeskInterface ou SosDeskInterface --legado.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            Path caminho = Path.of(System.getProperty("user.home"), ".local", "share", "sosdesk", "ultimo-chamado");
            SosDeskInterface interfaceGrafica = new SosDeskInterface(new HistoricoDeChamados(caminho));
            JFrame janela = new JFrame("SosDesk");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(interfaceGrafica);
            janela.getRootPane().setDefaultButton(interfaceGrafica.registrar);
            janela.setMinimumSize(new Dimension(744, 460));
            janela.setSize(1136, 850);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }

    private JPanel criarMenu() {
        JPanel menu = coluna();
        menu.setOpaque(true);
        menu.setBackground(TemaSosDesk.LATERAL);
        menu.setPreferredSize(new Dimension(204, 0));
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, TemaSosDesk.BORDA),
                BorderFactory.createEmptyBorder(24, 17, 24, 17)));
        menu.add(criarMarca(false));
        menu.add(Box.createVerticalStrut(34));

        ButtonGroup navegacao = new ButtonGroup();
        navegacao.add(irParaNovo);
        navegacao.add(irParaHistorico);
        prepararBotao(irParaNovo, IconeSosDesk.MAIS, TemaSosDesk.EstiloBotao.NAVEGACAO);
        prepararBotao(irParaHistorico, IconeSosDesk.HISTORICO, TemaSosDesk.EstiloBotao.NAVEGACAO);
        irParaNovo.setHorizontalAlignment(JToggleButton.LEFT);
        irParaHistorico.setHorizontalAlignment(JToggleButton.LEFT);
        irParaNovo.addActionListener(evento -> mostrarPagina(NOVO));
        irParaHistorico.addActionListener(evento -> mostrarPagina(HISTORICO));
        menu.add(irParaNovo);
        menu.add(Box.createVerticalStrut(8));
        menu.add(irParaHistorico);
        return menu;
    }

    static JPanel criarMarca(boolean destaque) {
        JPanel marca = new JPanel(new BorderLayout(destaque ? 14 : 9, 0));
        marca.setOpaque(false);
        marca.setAlignmentX(LEFT_ALIGNMENT);
        JLabel headset = new JLabel(IconeSosDesk.HEADSET.criar(destaque ? 54 : 23, TemaSosDesk.VIOLETA, TemaSosDesk.ROXO));
        if (destaque) {
            marca.add(headset, BorderLayout.WEST);
        } else {
            JPanel simbolo = TemaSosDesk.painelArredondado(TemaSosDesk.SELECAO, 14, 0);
            simbolo.setLayout(new BorderLayout());
            simbolo.setPreferredSize(new Dimension(41, 41));
            simbolo.add(headset, BorderLayout.CENTER);
            marca.add(simbolo, BorderLayout.WEST);
        }

        JLabel nome = new JLabel() {
            @Override
            protected void paintComponent(Graphics graficos) {
                Graphics2D g = TemaSosDesk.suavizar(graficos);
                try {
                    g.setFont(getFont());
                    var medidas = g.getFontMetrics();
                    int base = (getHeight() - medidas.getHeight()) / 2 + medidas.getAscent();
                    int inicioDesk = medidas.stringWidth("Sos");
                    g.setColor(TemaSosDesk.TEXTO);
                    g.drawString("Sos", 0, base);
                    g.setPaint(new GradientPaint(inicioDesk, 0, TemaSosDesk.VIOLETA,
                            inicioDesk + medidas.stringWidth("Desk"), 0, TemaSosDesk.AZUL_MARCA));
                    g.drawString("Desk", inicioDesk, base);
                } finally {
                    g.dispose();
                }
            }
        };
        nome.setFont(TemaSosDesk.fonte(Font.BOLD, destaque ? 48 : 25));
        nome.setPreferredSize(new Dimension(nome.getFontMetrics(nome.getFont()).stringWidth("SosDesk") + 2,
                destaque ? 59 : 41));
        nome.getAccessibleContext().setAccessibleName("SosDesk");
        marca.add(nome, BorderLayout.CENTER);
        marca.setMaximumSize(marca.getPreferredSize());
        return marca;
    }

    private void mostrarPagina(String pagina) {
        boolean formularioVisivel = NOVO.equals(pagina);
        if (formularioVisivel) {
            confirmacao.setVisible(false);
        }
        irParaNovo.setSelected(formularioVisivel);
        irParaHistorico.setSelected(!formularioVisivel);
        ((CardLayout) paginas.getLayout()).show(paginas, pagina);
        if (getRootPane() != null) {
            getRootPane().setDefaultButton(formularioVisivel ? registrar : null);
        }
    }

    private JScrollPane criarPagina(String titulo, String orientacao, IconeSosDesk icone, JComponent corpo) {
        var conteudo = new PainelRolavel();
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setOpaque(false);
        conteudo.setBorder(BorderFactory.createEmptyBorder(TemaSosDesk.MARGEM, TemaSosDesk.MARGEM,
                TemaSosDesk.MARGEM, TemaSosDesk.MARGEM));
        conteudo.add(criarCabecalho(titulo, orientacao, icone));
        conteudo.add(Box.createVerticalStrut(TemaSosDesk.ESPACO));
        corpo.setAlignmentX(LEFT_ALIGNMENT);
        conteudo.add(corpo);
        JScrollPane rolagem = new JScrollPane(conteudo, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        TemaSosDesk.rolagem(rolagem, TemaSosDesk.FUNDO);
        return rolagem;
    }

    private JPanel criarCabecalho(String titulo, String orientacao, IconeSosDesk icone) {
        boolean destaque = NOVO.equals(titulo);
        JPanel cabecalho = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graficos) {
                Graphics2D g = TemaSosDesk.suavizar(graficos);
                try {
                    var forma = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 22, 22);
                    g.setPaint(new GradientPaint(0, 0, TemaSosDesk.CAMPO, getWidth(), getHeight(), TemaSosDesk.PAINEL));
                    g.fill(forma);
                    float centro = destaque ? getWidth() * 0.40f : getWidth() - 47f;
                    g.setPaint(new RadialGradientPaint(new Point2D.Float(centro, getHeight() / 2f), 245f,
                            new float[]{0f, 1f}, new Color[]{TemaSosDesk.BRILHO_VIOLETA, TemaSosDesk.TRANSPARENTE}));
                    g.fill(forma);
                    if (destaque) {
                        g.setPaint(new RadialGradientPaint(new Point2D.Float(getWidth() * 0.69f, 0), 230f,
                                new float[]{0f, 1f}, new Color[]{TemaSosDesk.BRILHO_AZUL, TemaSosDesk.TRANSPARENTE}));
                        g.fill(forma);
                    }
                    g.setColor(TemaSosDesk.BORDA);
                    g.draw(forma);
                } finally {
                    g.dispose();
                }
                super.paintComponent(graficos);
            }
        };
        cabecalho.setOpaque(false);
        cabecalho.setAlignmentX(LEFT_ALIGNMENT);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        cabecalho.setMaximumSize(new Dimension(Integer.MAX_VALUE, destaque ? 128 : 100));
        if (destaque) {
            JPanel marcaCentral = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            marcaCentral.setOpaque(false);
            marcaCentral.add(criarMarca(true));
            cabecalho.add(marcaCentral, BorderLayout.CENTER);
            JLabel descricaoDoSistema = rotulo("Sistema de chamados de suporte técnico", Font.PLAIN, 14, TemaSosDesk.SECUNDARIO);
            descricaoDoSistema.setHorizontalAlignment(JLabel.CENTER);
            cabecalho.add(descricaoDoSistema, BorderLayout.SOUTH);
            return cabecalho;
        }
        JPanel textos = coluna();
        textos.add(rotulo(titulo, Font.BOLD, 28, TemaSosDesk.TEXTO));
        textos.add(Box.createVerticalStrut(4));
        textos.add(rotulo(orientacao, Font.PLAIN, 13, TemaSosDesk.SECUNDARIO));
        cabecalho.add(textos, BorderLayout.CENTER);
        cabecalho.add(new JLabel(icone.criar(40, TemaSosDesk.VIOLETA)), BorderLayout.EAST);
        return cabecalho;
    }

    private JPanel criarFormulario() {
        JPanel formulario = criarCartao("Categoria do problema");
        JPanel opcoes = new GradeAdaptavel(4, 2, 760);
        primeiraCategoria = criarCategoria(opcoes, RegrasDoChamado.HARDWARE, IconeSosDesk.MONITOR);
        criarCategoria(opcoes, RegrasDoChamado.SOFTWARE, IconeSosDesk.CODIGO);
        criarCategoria(opcoes, RegrasDoChamado.INTERNET, IconeSosDesk.INTERNET);
        criarCategoria(opcoes, RegrasDoChamado.ACESSO_E_PERMISSOES, IconeSosDesk.ACESSO);
        formulario.add(opcoes);
        formulario.add(Box.createVerticalStrut(18));

        TemaSosDesk.estilizarCombo(setor);
        TemaSosDesk.estilizarEntrada(quantidade);
        JPanel dados = new GradeAdaptavel(2, 2, 0);
        JPanel campoSetor = coluna();
        adicionarCampo(campoSetor, aberturaEmpresa == null ? "Seu setor (opcional)" : "Seu setor cadastrado", setor);
        dados.add(campoSetor);
        JPanel campoQuantidade = coluna();
        adicionarCampo(campoQuantidade, "Funcionários afetados", quantidade);
        dados.add(campoQuantidade);
        formulario.add(dados);

        configurarDescricao();
        JPanel campos = new GradeAdaptavel(2, 1, 720);
        JPanel blocoDescricao = coluna();
        adicionarCampo(blocoDescricao, "Descrição do problema", rolarTexto(descricao), descricao, 132);
        JPanel linhaContador = new JPanel(new BorderLayout());
        linhaContador.setOpaque(false);
        linhaContador.setAlignmentX(LEFT_ALIGNMENT);
        linhaContador.add(contador, BorderLayout.EAST);
        blocoDescricao.add(linhaContador);
        campos.add(blocoDescricao);
        JPanel blocoAnexo = coluna();
        adicionarCampo(blocoAnexo, "Imagem opcional · PNG, JPG ou JPEG · até 5 MB", criarAreaDeAnexo(), previa, 158);
        campos.add(blocoAnexo);
        formulario.add(campos);

        mensagem.setEditable(false);
        mensagem.setFocusable(false);
        mensagem.setOpaque(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        mensagem.setFont(TemaSosDesk.fonte(Font.PLAIN, 13));
        mensagem.setForeground(TemaSosDesk.ERRO);
        mensagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, mensagem.getPreferredSize().height));
        mensagem.setAlignmentX(LEFT_ALIGNMENT);
        formulario.add(mensagem);
        prepararBotao(registrar, IconeSosDesk.CHECK, TemaSosDesk.EstiloBotao.PRINCIPAL);
        registrar.setFont(TemaSosDesk.fonte(Font.BOLD, 14));
        formulario.add(registrar);
        return formulario;
    }

    private JToggleButton criarCategoria(JPanel opcoes, String nome, IconeSosDesk icone) {
        JToggleButton cartao = new JToggleButton(nome);
        cartao.setActionCommand(nome);
        prepararBotao(cartao, null, TemaSosDesk.EstiloBotao.SECUNDARIO);
        cartao.setIcon(icone.criar(32, TemaSosDesk.VIOLETA, TemaSosDesk.AZUL_MARCA));
        cartao.setVerticalTextPosition(JToggleButton.BOTTOM);
        cartao.setHorizontalTextPosition(JToggleButton.CENTER);
        cartao.setIconTextGap(8);
        cartao.setPreferredSize(new Dimension(166, 100));
        cartao.addActionListener(evento -> atualizarCampos());
        categorias.add(cartao);
        opcoes.add(cartao);
        return cartao;
    }

    private JPanel criarResumo() {
        JPanel resumo = coluna();
        confirmacao.setIcon(IconeSosDesk.CHECK.criar(16, TemaSosDesk.SUCESSO));
        confirmacao.setBorder(BorderFactory.createEmptyBorder(0, 2, 12, 0));
        confirmacao.setVisible(false);
        resumo.add(confirmacao);

        JPanel paineis = new GradeAdaptavel(2, 1, 780);
        JPanel listagem = criarCartao("Chamados registrados");
        JPanel detalhes = criarCartao("Detalhes do chamado");
        resumo.add(paineis);
        paineis.add(listagem);
        paineis.add(detalhes);

        historico.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historico.setVisibleRowCount(6);
        historico.setFixedCellHeight(43);
        historico.setBackground(TemaSosDesk.CAMPO);
        historico.setForeground(TemaSosDesk.TEXTO);
        historico.getAccessibleContext().setAccessibleName("Chamados registrados");
        var renderizadorDoChamado = new DefaultListCellRenderer();
        historico.setCellRenderer((lista, registro, indice, selecionado, foco) -> {
            String texto = registro.categoria() + "  ·  " + DATA_DO_CHAMADO.format(registro.data());
            JLabel item = (JLabel) renderizadorDoChamado.getListCellRendererComponent(lista, texto, indice, selecionado, foco);
            item.setIcon(IconeSosDesk.HISTORICO.criar(16, selecionado ? TemaSosDesk.VIOLETA : TemaSosDesk.SECUNDARIO));
            item.setBackground(selecionado ? TemaSosDesk.SELECAO : TemaSosDesk.CAMPO);
            item.setForeground(selecionado ? TemaSosDesk.TEXTO : TemaSosDesk.SECUNDARIO);
            item.setFont(TemaSosDesk.fonte(selecionado ? Font.BOLD : Font.PLAIN, 13));
            item.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, foco ? 2 : 0, 1, 0, foco ? TemaSosDesk.VIOLETA : TemaSosDesk.BORDA),
                    BorderFactory.createEmptyBorder(0, 10, 0, 8)));
            return item;
        });
        historico.addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                consultarChamadoSelecionado();
            }
        });
        JScrollPane rolagem = new JScrollPane(historico, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        TemaSosDesk.rolagem(rolagem, TemaSosDesk.CAMPO);
        rolagem.setBorder(BorderFactory.createLineBorder(TemaSosDesk.BORDA));
        rolagem.setAlignmentX(LEFT_ALIGNMENT);
        rolagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        listagem.add(rolagem);
        listagem.add(Box.createVerticalStrut(10));
        listagem.add(mensagemHistorico);

        JPanel metadados = new GradeAdaptavel(2, 2, 0);
        adicionarCampoNaGrade(metadados, "Categoria", categoriaRegistrada);
        adicionarCampoNaGrade(metadados, "Setor", setorRegistrado);
        adicionarCampoNaGrade(metadados, "Funcionários afetados", quantidadeRegistrada);
        adicionarCampoNaGrade(metadados, "Prioridade", prioridadeRegistrada);
        detalhes.add(metadados);
        adicionarCampo(detalhes, "Status", statusRegistrado);
        descricaoRegistrada.setEditable(false);
        adicionarCampo(detalhes, "Descrição do problema", rolarTexto(descricaoRegistrada), descricaoRegistrada, 106);
        adicionarCampo(detalhes, "Anexo", anexoRegistrado);
        return resumo;
    }

    private void registrarChamado() {
        var selecao = categorias.getSelection();
        if (selecao == null) {
            mensagem.setText("Selecione a categoria do chamado.");
            primeiraCategoria.requestFocusInWindow();
            return;
        }
        int funcionariosAfetados;
        try {
            funcionariosAfetados = Integer.parseInt(quantidade.getText().strip());
        } catch (NumberFormatException e) {
            exibirErroDeQuantidade();
            return;
        }

        if (!RegrasDoChamado.quantidadeValida(funcionariosAfetados)) {
            exibirErroDeQuantidade();
            return;
        }

        Chamado chamado;
        try {
            String setorInformado = setor.getSelectedIndex() > 0 ? (String) setor.getSelectedItem() : null;
            chamado = new Chamado(selecao.getActionCommand(), setorInformado,
                    funcionariosAfetados, descricao.getText(), anexo);
        } catch (IllegalArgumentException e) {
            mensagem.setText(e.getMessage());
            descricao.requestFocusInWindow();
            return;
        }
        if (aberturaEmpresa != null) {
            try {
                aberturaEmpresa.accept(chamado);
                categorias.clearSelection();
                quantidade.setText("");
                descricao.setText("");
                anexo = null;
                exibirAnexo(previa, null, ANEXO_VAZIO);
                atualizarCampos();
                mensagem.setText(" ");
            } catch (FalhaSosDesk e) {
                mensagem.setText(e.getMessage());
            }
            return;
        }
        HistoricoDeChamados.Registro registro;
        try {
            registro = arquivo.salvar(chamado);
        } catch (IOException e) {
            mensagem.setText("Não foi possível salvar o chamado. Tente novamente.");
            return;
        }
        registros.add(0, registro);
        historico.setSelectedIndex(0);
        historico.ensureIndexIsVisible(0);
        mensagem.setText(" ");
        confirmacao.setVisible(true);
        mostrarPagina(HISTORICO);
    }

    private void consultarChamadoSelecionado() {
        confirmacao.setVisible(false);
        HistoricoDeChamados.Registro selecionado = historico.getSelectedValue();
        if (selecionado == null) {
            limparResumo();
            return;
        }
        try {
            exibirResumo(selecionado.carregar());
            mensagemHistorico.setVisible(false);
        } catch (IOException e) {
            limparResumo();
            mensagemHistorico.setText("Não foi possível abrir o chamado selecionado.");
            mensagemHistorico.setVisible(true);
        }
    }

    private void limparResumo() {
        categoriaRegistrada.setText("—");
        setorRegistrado.setText("—");
        quantidadeRegistrada.setText("—");
        prioridadeRegistrada.setForeground(TemaSosDesk.TEXTO);
        prioridadeRegistrada.setText("—");
        statusRegistrado.setText("—");
        statusRegistrado.setForeground(TemaSosDesk.TEXTO);
        descricaoRegistrada.setText("—");
        exibirAnexo(anexoRegistrado, null, "—");
    }

    private void exibirResumo(Chamado chamado) {
        String prioridade = chamado.prioridade();
        categoriaRegistrada.setText(chamado.categoria());
        setorRegistrado.setText(chamado.setor() == null ? "Não informado" : chamado.setor());
        quantidadeRegistrada.setText(Integer.toString(chamado.funcionariosAfetados()));
        prioridadeRegistrada.setText(prioridade);
        prioridadeRegistrada.setForeground("URGENTE".equals(prioridade) ? TemaSosDesk.ERRO : TemaSosDesk.SUCESSO);
        statusRegistrado.setText(RegrasDoChamado.STATUS_INICIAL);
        statusRegistrado.setForeground(TemaSosDesk.AVISO);
        descricaoRegistrada.setText(chamado.descricao());
        descricaoRegistrada.setCaretPosition(0);
        exibirAnexo(anexoRegistrado, chamado.anexo(), "Sem anexo");
    }

    private void configurarDescricao() {
        descricao.getAccessibleContext().setAccessibleDescription(TEXTO_DE_AJUDA);
        ((AbstractDocument) descricao.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass filtro, int inicio, String texto, AttributeSet atributos)
                    throws BadLocationException {
                replace(filtro, inicio, 0, texto, atributos);
            }

            @Override
            public void replace(FilterBypass filtro, int inicio, int tamanho, String texto, AttributeSet atributos)
                    throws BadLocationException {
                var documento = filtro.getDocument();
                String antes = documento.getText(0, inicio);
                String depois = documento.getText(inicio + tamanho, documento.getLength() - inicio - tamanho);
                String novoTexto = antes + (texto == null ? "" : texto) + depois;
                if (Chamado.contarCaracteres(novoTexto) <= Chamado.LIMITE_DESCRICAO) {
                    super.replace(filtro, inicio, tamanho, texto, atributos);
                } else {
                    mensagem.setText(LIMITE_ATINGIDO);
                }
            }
        });
        descricao.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent evento) {
                atualizarContador();
            }

            @Override
            public void removeUpdate(DocumentEvent evento) {
                atualizarContador();
            }

            @Override
            public void changedUpdate(DocumentEvent evento) {
                atualizarContador();
            }
        });
    }

    private void atualizarContador() {
        contador.setText(Chamado.contarCaracteres(descricao.getText()) + " / " + Chamado.LIMITE_DESCRICAO);
        if (LIMITE_ATINGIDO.equals(mensagem.getText())) {
            mensagem.setText(" ");
        }
    }

    private JPanel criarAreaDeAnexo() {
        var area = new JPanel(new BorderLayout(0, 6));
        area.setOpaque(false);
        previa.setHorizontalAlignment(JLabel.CENTER);
        previa.setPreferredSize(new Dimension(240, 113));
        previa.setBackground(TemaSosDesk.CAMPO);
        previa.setOpaque(true);
        previa.setBorder(BorderFactory.createDashedBorder(TemaSosDesk.VIOLETA, 1, 3, 2, true));
        exibirAnexo(previa, null, ANEXO_VAZIO);
        area.add(previa, BorderLayout.CENTER);
        var acoes = new JPanel(new GridLayout(1, 2, 8, 0));
        acoes.setOpaque(false);
        prepararBotao(selecionar, null, TemaSosDesk.EstiloBotao.SECUNDARIO);
        prepararBotao(remover, null, TemaSosDesk.EstiloBotao.SECUNDARIO);
        acoes.add(selecionar);
        acoes.add(remover);
        area.add(acoes, BorderLayout.SOUTH);

        var transferencia = new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport suporte) {
                return selecionar.isEnabled() && suporte.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            }

            @Override
            public boolean importData(TransferSupport suporte) {
                if (!canImport(suporte)) {
                    return false;
                }
                try {
                    Object dados = suporte.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    if (dados instanceof List<?> arquivos && arquivos.size() == 1 && arquivos.getFirst() instanceof File imagem) {
                        carregarImagem(imagem.toPath());
                        return true;
                    }
                    mensagem.setText("Arraste apenas uma imagem por chamado.");
                } catch (UnsupportedFlavorException | IOException e) {
                    mensagem.setText("Não foi possível receber a imagem arrastada.");
                }
                return false;
            }
        };
        area.setTransferHandler(transferencia);
        previa.setTransferHandler(transferencia);
        return area;
    }

    private void selecionarImagem() {
        Path caminho = SeletorDeImagem.selecionar(this, "Selecionar imagem do chamado");
        if (caminho != null) carregarImagem(caminho);
    }

    private void carregarImagem(Path caminho) {
        carregandoImagem = true;
        atualizarCampos();
        mensagem.setText(" ");
        new SwingWorker<AnexoImagem, Void>() {
            @Override
            protected AnexoImagem doInBackground() throws IOException {
                return AnexoImagem.carregar(caminho);
            }

            @Override
            protected void done() {
                try {
                    anexo = get();
                    exibirAnexo(previa, anexo, "");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensagem.setText("A leitura da imagem foi interrompida.");
                } catch (ExecutionException e) {
                    mensagem.setText(e.getCause().getMessage());
                } finally {
                    carregandoImagem = false;
                    atualizarCampos();
                }
            }
        }.execute();
    }

    private void atualizarCampos() {
        boolean temCategoria = categorias.getSelection() != null;
        descricao.setEnabled(temCategoria);
        selecionar.setEnabled(temCategoria && !carregandoImagem);
        selecionar.setText(anexo == null ? "Selecionar imagem" : "Substituir imagem");
        if (carregandoImagem) {
            selecionar.setText("Carregando…");
        }
        remover.setEnabled(temCategoria && !carregandoImagem && anexo != null);
        registrar.setEnabled(!carregandoImagem);
    }

    private void exibirAnexo(JLabel destino, AnexoImagem imagem, String vazio) {
        if (imagem != null) {
            destino.setIcon(new ImageIcon(imagem.previa()));
        } else {
            destino.setIcon(destino == previa ? IconeSosDesk.IMAGEM.criar(25, TemaSosDesk.VIOLETA) : null);
        }
        destino.putClientProperty("html.disable", true);
        destino.setToolTipText(imagem == null ? null : "Arquivo: " + imagem.nome());
        if (imagem == null) {
            destino.setText(vazio);
        } else {
            String nome = imagem.nome();
            destino.setText(nome.length() > 30 ? nome.substring(0, 27) + "…" : nome);
        }
        destino.setHorizontalTextPosition(JLabel.CENTER);
        destino.setVerticalTextPosition(JLabel.BOTTOM);
    }

    private void exibirErroDeQuantidade() {
        mensagem.setText("Digite um número inteiro maior que zero.");
        quantidade.requestFocusInWindow();
        quantidade.selectAll();
    }

    private static JPanel criarCartao(String titulo) {
        JPanel painel = TemaSosDesk.painelArredondado(TemaSosDesk.PAINEL, 20, 20);
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.setAlignmentX(LEFT_ALIGNMENT);
        painel.add(rotulo(titulo, Font.BOLD, 17, TemaSosDesk.TEXTO));
        painel.add(Box.createVerticalStrut(16));
        return painel;
    }

    private static JPanel coluna() {
        JPanel painel = new JPanel();
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.setOpaque(false);
        painel.setAlignmentX(LEFT_ALIGNMENT);
        return painel;
    }

    private static void prepararBotao(AbstractButton botao, IconeSosDesk icone, TemaSosDesk.EstiloBotao estilo) {
        TemaSosDesk.botao(botao, estilo);
        if (icone != null) {
            botao.setIcon(icone.criar(17, estilo == TemaSosDesk.EstiloBotao.PRINCIPAL ? TemaSosDesk.TEXTO : TemaSosDesk.VIOLETA));
            botao.setIconTextGap(9);
        }
        botao.setAlignmentX(LEFT_ALIGNMENT);
        botao.setMaximumSize(new Dimension(Integer.MAX_VALUE, TemaSosDesk.ALTURA_CAMPO));
    }

    private static void adicionarCampoNaGrade(JPanel grade, String titulo, JComponent campo) {
        JPanel coluna = coluna();
        adicionarCampo(coluna, titulo, campo);
        grade.add(coluna);
    }

    private static void adicionarCampo(JPanel painel, String titulo, JComponent campo) {
        adicionarCampo(painel, titulo, campo, campo, TemaSosDesk.ALTURA_CAMPO);
    }

    private static void adicionarCampo(JPanel painel, String titulo, JComponent campo, JComponent alvo, int altura) {
        JLabel legenda = rotulo(titulo, Font.PLAIN, 13, TemaSosDesk.SECUNDARIO);
        legenda.setLabelFor(alvo);
        campo.setAlignmentX(LEFT_ALIGNMENT);
        if (!(campo instanceof JLabel)) {
            campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, altura));
        }
        painel.add(legenda);
        painel.add(Box.createVerticalStrut(4));
        painel.add(campo);
        painel.add(Box.createVerticalStrut(12));
    }

    private static JScrollPane rolarTexto(JTextArea texto) {
        TemaSosDesk.estilizarTexto(texto);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setMargin(new java.awt.Insets(9, 10, 9, 10));
        JScrollPane rolagem = new JScrollPane(texto, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.setBorder(new TemaSosDesk.BordaArredondada(12, new java.awt.Insets(2, 2, 2, 2), texto));
        TemaSosDesk.rolagem(rolagem, TemaSosDesk.CAMPO);
        texto.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent evento) { rolagem.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent evento) { rolagem.repaint(); }
        });
        return rolagem;
    }

    private static JLabel rotulo(String texto, int estilo, int tamanho, Color cor) {
        return TemaSosDesk.rotulo(texto, estilo, tamanho, cor);
    }

    private static JLabel indicador() {
        JLabel etiqueta = new JLabel("—") {
            @Override
            protected void paintComponent(Graphics graficos) {
                Graphics2D g = TemaSosDesk.suavizar(graficos);
                try {
                    g.setColor(TemaSosDesk.misturar(TemaSosDesk.CARTAO, getForeground(), 0.13));
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                } finally {
                    g.dispose();
                }
                super.paintComponent(graficos);
            }
        };
        etiqueta.setFont(TemaSosDesk.fonte(Font.BOLD, 13));
        etiqueta.setForeground(TemaSosDesk.TEXTO);
        etiqueta.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        return etiqueta;
    }

    private static final class GradeAdaptavel extends JPanel {
        private final int larga;
        private final int estreita;
        private final int limiar;

        private GradeAdaptavel(int larga, int estreita, int limiar) {
            super(new GridLayout(0, larga, 12, 12));
            this.larga = larga;
            this.estreita = estreita;
            this.limiar = limiar;
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        private void ajustarColunas(int largura) {
            GridLayout grade = (GridLayout) getLayout();
            int colunas = largura == 0 || largura >= limiar ? larga : estreita;
            if (grade.getColumns() != colunas) {
                grade.setColumns(colunas);
                for (Container pai = getParent(); pai instanceof JPanel; pai = pai.getParent()) {
                    if (pai.getLayout() instanceof BoxLayout caixa) {
                        caixa.invalidateLayout(pai);
                    }
                }
            }
        }
    }

    private static final class PainelRolavel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredSize() {
            if (getParent() instanceof JViewport viewport && viewport.getParent() instanceof JScrollPane rolagem) {
                ajustarGrades(this, rolagem.getWidth());
            }
            return super.getPreferredSize();
        }

        private static void ajustarGrades(JPanel painel, int largura) {
            for (Component componente : painel.getComponents()) {
                if (componente instanceof GradeAdaptavel grade) {
                    grade.ajustarColunas(largura);
                }
                if (componente instanceof JPanel filho) {
                    ajustarGrades(filho, largura);
                }
            }
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visivel, int orientacao, int direcao) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visivel, int orientacao, int direcao) {
            return Math.max(16, visivel.height - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
