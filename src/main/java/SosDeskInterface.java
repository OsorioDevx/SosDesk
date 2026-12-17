import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.text.AttributedString;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.TransferHandler;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

public final class SosDeskInterface extends JPanel {
    private static final Color FUNDO = new Color(0xF1F5F9);
    private static final Color TEXTO = new Color(0x172B45);
    private static final Color TEXTO_SECUNDARIO = new Color(0x4B6075);
    private static final Color BORDA = new Color(0xCED9E5);
    private static final Color AZUL = new Color(0x154EC1);
    private static final Color ERRO = new Color(0xA52632);
    private static final Color NORMAL = new Color(0x1B664C);
    private static final String TEXTO_DE_AJUDA = "Descreva brevemente o problema encontrado...";
    private static final String LIMITE_ATINGIDO = "A descrição deve ter até 500 caracteres.";
    private static final DateTimeFormatter DATA_DO_CHAMADO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final JComboBox<String> categoria = new JComboBox<>(new String[]{
            "Selecione uma categoria", RegrasDoChamado.HARDWARE, RegrasDoChamado.SOFTWARE,
            RegrasDoChamado.INTERNET, RegrasDoChamado.ACESSO_E_PERMISSOES
    });
    private final JComboBox<String> setor = new JComboBox<>();
    private final JTextField quantidade = new JTextField(18);
    private final JTextArea descricao = new JTextArea(4, 24) {
        @Override
        protected void paintComponent(Graphics graficos) {
            super.paintComponent(graficos);
            if (getText().isEmpty()) {
                Graphics2D texto = (Graphics2D) graficos.create();
                try {
                    texto.setColor(TEXTO_SECUNDARIO);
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
    private final JLabel contador = rotulo("0 / 500", Font.PLAIN, 13, TEXTO_SECUNDARIO);
    private final JLabel previa = rotulo("Arraste uma imagem aqui", Font.PLAIN, 13, TEXTO_SECUNDARIO);
    private final JButton selecionar = new JButton("Selecionar imagem");
    private final JButton remover = new JButton("Remover");
    private final JButton registrar = new JButton("Registrar chamado");
    private final JTextArea mensagem = new JTextArea(" ", 2, 24);
    private final DefaultListModel<HistoricoDeChamados.Registro> registros = new DefaultListModel<>();
    private final JList<HistoricoDeChamados.Registro> historico = new JList<>(registros);
    private final JLabel mensagemHistorico = rotulo("Nenhum chamado registrado.", Font.PLAIN, 13, TEXTO_SECUNDARIO);
    private final JLabel categoriaRegistrada = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel setorRegistrado = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel quantidadeRegistrada = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel prioridadeRegistrada = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel statusRegistrado = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JTextArea descricaoRegistrada = new JTextArea("—", 4, 24);
    private final JLabel anexoRegistrado = rotulo("—", Font.PLAIN, 13, TEXTO_SECUNDARIO);
    private final HistoricoDeChamados arquivo;
    private AnexoImagem anexo;
    private boolean carregandoImagem;

    SosDeskInterface(HistoricoDeChamados arquivo) {
        super(new BorderLayout(0, 20));
        this.arquivo = arquivo;
        setor.addItem("Selecione seu setor");
        Chamado.SETORES.forEach(setor::addItem);
        setBackground(FUNDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        add(rotulo("SosDesk", Font.BOLD, 32, TEXTO), BorderLayout.NORTH);

        JPanel conteudo = new PainelDeCartoes();
        conteudo.setOpaque(false);
        conteudo.add(criarFormulario());
        conteudo.add(criarResumo());
        JScrollPane rolagem = new JScrollPane(conteudo, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.getViewport().setBackground(FUNDO);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        add(rolagem, BorderLayout.CENTER);

        registrar.addActionListener(evento -> registrarChamado());
        categoria.addActionListener(evento -> atualizarCampos());
        selecionar.addActionListener(evento -> selecionarImagem());
        remover.addActionListener(evento -> {
            anexo = null;
            exibirAnexo(previa, null, "Arraste uma imagem aqui");
            mensagem.setText(" ");
            atualizarCampos();
        });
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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path caminho = Path.of(System.getProperty("user.home"), ".local", "share", "sosdesk", "ultimo-chamado");
            SosDeskInterface interfaceGrafica = new SosDeskInterface(new HistoricoDeChamados(caminho));
            JFrame janela = new JFrame("SosDesk");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(interfaceGrafica);
            janela.getRootPane().setDefaultButton(interfaceGrafica.registrar);
            janela.setMinimumSize(new Dimension(744, 430));
            janela.setSize(820, 820);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }

    private JPanel criarFormulario() {
        JPanel formulario = criarCartao("Novo chamado");
        adicionarCampo(formulario, "Categoria", categoria);
        adicionarCampo(formulario, "Seu setor (opcional)", setor);
        adicionarCampo(formulario, "Funcionários afetados", quantidade);
        configurarDescricao();
        adicionarCampo(formulario, "Descrição do problema", rolarTexto(descricao), descricao, 78);
        formulario.add(contador);
        formulario.add(Box.createVerticalStrut(10));
        adicionarCampo(formulario, "Imagem opcional · PNG, JPG ou JPEG · até 5 MB", criarAreaDeAnexo(), previa, 152);
        mensagem.setEditable(false);
        mensagem.setFocusable(false);
        mensagem.setOpaque(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        mensagem.setFont(mensagem.getFont().deriveFont(13f));
        mensagem.setForeground(ERRO);
        mensagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, mensagem.getPreferredSize().height));
        mensagem.setAlignmentX(LEFT_ALIGNMENT);
        formulario.add(mensagem);
        formulario.add(Box.createVerticalStrut(12));

        registrar.setBackground(AZUL);
        registrar.setForeground(Color.WHITE);
        registrar.setFont(registrar.getFont().deriveFont(Font.BOLD, 14f));
        registrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        registrar.setAlignmentX(LEFT_ALIGNMENT);
        formulario.add(registrar);
        return formulario;
    }

    private JPanel criarResumo() {
        JPanel resumo = criarCartao("Histórico de chamados");
        historico.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historico.setVisibleRowCount(3);
        historico.setFixedCellHeight(24);
        var renderizadorDoChamado = new DefaultListCellRenderer();
        historico.setCellRenderer((lista, registro, indice, selecionado, foco) -> {
            String texto = DATA_DO_CHAMADO.format(registro.data()) + " · " + registro.categoria();
            return renderizadorDoChamado.getListCellRendererComponent(lista, texto, indice, selecionado, foco);
        });
        historico.addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                consultarChamadoSelecionado();
            }
        });
        adicionarCampo(resumo, "Chamados registrados", new JScrollPane(historico), historico, 80);
        resumo.add(mensagemHistorico);
        adicionarCampo(resumo, "Categoria", categoriaRegistrada);
        adicionarCampo(resumo, "Setor", setorRegistrado);
        adicionarCampo(resumo, "Funcionários afetados", quantidadeRegistrada);
        adicionarCampo(resumo, "Prioridade", prioridadeRegistrada);
        adicionarCampo(resumo, "Status", statusRegistrado);
        descricaoRegistrada.setEditable(false);
        descricaoRegistrada.setBackground(Color.WHITE);
        adicionarCampo(resumo, "Descrição do problema", rolarTexto(descricaoRegistrada), descricaoRegistrada, 105);
        adicionarCampo(resumo, "Anexo", anexoRegistrado);
        return resumo;
    }

    private void registrarChamado() {
        if (categoria.getSelectedIndex() == 0) {
            mensagem.setText("Selecione a categoria do chamado.");
            categoria.requestFocusInWindow();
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
            chamado = new Chamado((String) categoria.getSelectedItem(), setorInformado,
                    funcionariosAfetados, descricao.getText(), anexo);
        } catch (IllegalArgumentException e) {
            mensagem.setText(e.getMessage());
            descricao.requestFocusInWindow();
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
    }

    private void consultarChamadoSelecionado() {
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
        prioridadeRegistrada.setForeground(TEXTO);
        prioridadeRegistrada.setText("—");
        statusRegistrado.setText("—");
        descricaoRegistrada.setText("—");
        exibirAnexo(anexoRegistrado, null, "—");
    }

    private void exibirResumo(Chamado chamado) {
        String prioridade = chamado.prioridade();
        categoriaRegistrada.setText(chamado.categoria());
        setorRegistrado.setText(chamado.setor() == null ? "Não informado" : chamado.setor());
        quantidadeRegistrada.setText(Integer.toString(chamado.funcionariosAfetados()));
        prioridadeRegistrada.setText(prioridade);
        prioridadeRegistrada.setForeground("URGENTE".equals(prioridade) ? ERRO : NORMAL);
        statusRegistrado.setText(RegrasDoChamado.STATUS_INICIAL);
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
        previa.setPreferredSize(new Dimension(240, 120));
        previa.setBorder(BorderFactory.createDashedBorder(BORDA));
        area.add(previa, BorderLayout.CENTER);
        var acoes = new JPanel(new GridLayout(1, 2, 8, 0));
        acoes.setOpaque(false);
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
        var seletor = new JFileChooser();
        seletor.setDialogTitle("Selecionar imagem do chamado");
        seletor.setAcceptAllFileFilterUsed(false);
        seletor.setFileFilter(new FileNameExtensionFilter("Imagens PNG, JPG e JPEG", "png", "jpg", "jpeg"));
        if (seletor.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            carregarImagem(seletor.getSelectedFile().toPath());
        }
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
        boolean temCategoria = categoria.getSelectedIndex() > 0;
        descricao.setEnabled(temCategoria);
        selecionar.setEnabled(temCategoria && !carregandoImagem);
        selecionar.setText(anexo == null ? "Selecionar imagem" : "Substituir imagem");
        if (carregandoImagem) {
            selecionar.setText("Carregando…");
        }
        remover.setEnabled(temCategoria && !carregandoImagem && anexo != null);
        registrar.setEnabled(!carregandoImagem);
    }

    private static void exibirAnexo(JLabel destino, AnexoImagem imagem, String vazio) {
        destino.setIcon(imagem == null ? null : new ImageIcon(imagem.previa()));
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
        JPanel painel = new JPanel();
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.setBackground(Color.WHITE);
        painel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDA),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        painel.add(rotulo(titulo, Font.BOLD, 21, TEXTO));
        painel.add(Box.createVerticalStrut(16));
        return painel;
    }

    private static void adicionarCampo(JPanel painel, String titulo, JComponent campo) {
        adicionarCampo(painel, titulo, campo, campo, 36);
    }

    private static void adicionarCampo(JPanel painel, String titulo, JComponent campo, JComponent alvo, int altura) {
        JLabel legenda = rotulo(titulo, Font.PLAIN, 13, TEXTO_SECUNDARIO);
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
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setFont(texto.getFont().deriveFont(14f));
        texto.setMargin(new java.awt.Insets(5, 6, 5, 6));
        return new JScrollPane(texto);
    }

    private static JLabel rotulo(String texto, int estilo, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(rotulo.getFont().deriveFont(estilo, (float) tamanho));
        rotulo.setForeground(cor);
        return rotulo;
    }

    private static final class PainelDeCartoes extends JPanel implements Scrollable {
        private PainelDeCartoes() {
            super(new GridLayout(1, 2, 16, 0));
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
