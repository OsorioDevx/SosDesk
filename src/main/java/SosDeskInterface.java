import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class SosDeskInterface extends JPanel {
    private static final Color FUNDO = new Color(0xF1F5F9);
    private static final Color TEXTO = new Color(0x172B45);
    private static final Color TEXTO_SECUNDARIO = new Color(0x4B6075);
    private static final Color BORDA = new Color(0xCED9E5);
    private static final Color AZUL = new Color(0x154EC1);
    private static final Color ERRO = new Color(0xA52632);
    private static final Color NORMAL = new Color(0x1B664C);

    private final JComboBox<String> categoria = new JComboBox<>(new String[]{
            "Selecione uma categoria", RegrasDoChamado.HARDWARE, RegrasDoChamado.SOFTWARE,
            RegrasDoChamado.INTERNET, RegrasDoChamado.ACESSO_E_PERMISSOES
    });
    private final JTextField quantidade = new JTextField(18);
    private final JButton registrar = new JButton("Registrar chamado");
    private final JLabel mensagem = rotulo(" ", Font.PLAIN, 13, ERRO);
    private final JLabel categoriaRegistrada = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel quantidadeRegistrada = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel prioridadeRegistrada = rotulo("—", Font.BOLD, 16, TEXTO);
    private final JLabel statusRegistrado = rotulo("—", Font.BOLD, 16, TEXTO);

    SosDeskInterface() {
        super(new BorderLayout(0, 20));
        setBackground(FUNDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        add(rotulo("SosDesk", Font.BOLD, 32, TEXTO), BorderLayout.NORTH);

        JPanel conteudo = new JPanel(new GridLayout(1, 2, 16, 0));
        conteudo.setOpaque(false);
        conteudo.add(criarFormulario());
        conteudo.add(criarResumo());
        add(conteudo, BorderLayout.CENTER);

        registrar.addActionListener(evento -> registrarChamado());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SosDeskInterface interfaceGrafica = new SosDeskInterface();
            JFrame janela = new JFrame("SosDesk");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(interfaceGrafica);
            janela.getRootPane().setDefaultButton(interfaceGrafica.registrar);
            janela.pack();
            janela.setMinimumSize(janela.getSize());
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }

    private JPanel criarFormulario() {
        JPanel formulario = criarCartao("Novo chamado");
        adicionarCampo(formulario, "Categoria", categoria);
        adicionarCampo(formulario, "Funcionários afetados", quantidade);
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
        JPanel resumo = criarCartao("Último chamado");
        adicionarCampo(resumo, "Categoria", categoriaRegistrada);
        adicionarCampo(resumo, "Funcionários afetados", quantidadeRegistrada);
        adicionarCampo(resumo, "Prioridade", prioridadeRegistrada);
        adicionarCampo(resumo, "Status", statusRegistrado);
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

        String prioridade = RegrasDoChamado.classificarPrioridade(funcionariosAfetados);
        categoriaRegistrada.setText(categoria.getItemAt(categoria.getSelectedIndex()));
        quantidadeRegistrada.setText(Integer.toString(funcionariosAfetados));
        prioridadeRegistrada.setText(prioridade);
        prioridadeRegistrada.setForeground("URGENTE".equals(prioridade) ? ERRO : NORMAL);
        statusRegistrado.setText(RegrasDoChamado.STATUS_INICIAL);
        mensagem.setText(" ");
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
        painel.setPreferredSize(new Dimension(340, 305));
        painel.add(rotulo(titulo, Font.BOLD, 21, TEXTO));
        painel.add(Box.createVerticalStrut(16));
        return painel;
    }

    private static void adicionarCampo(JPanel painel, String titulo, JComponent campo) {
        JLabel legenda = rotulo(titulo, Font.PLAIN, 13, TEXTO_SECUNDARIO);
        legenda.setLabelFor(campo);
        campo.setAlignmentX(LEFT_ALIGNMENT);
        if (!(campo instanceof JLabel)) {
            campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        }
        painel.add(legenda);
        painel.add(Box.createVerticalStrut(4));
        painel.add(campo);
        painel.add(Box.createVerticalStrut(12));
    }

    private static JLabel rotulo(String texto, int estilo, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(rotulo.getFont().deriveFont(estilo, (float) tamanho));
        rotulo.setForeground(cor);
        return rotulo;
    }
}
