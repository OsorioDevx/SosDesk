import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

final class DesktopSosDesk {
    private final JFrame janela = new JFrame("SosDesk");
    private final AmbienteSosDesk ambiente;
    private AutenticacaoSosDesk.Sessao sessao;

    private DesktopSosDesk(AmbienteSosDesk ambiente) {
        this.ambiente = ambiente;
        janela.setMinimumSize(new Dimension(744, 490));
        janela.setSize(1136, 850);
        janela.setLocationRelativeTo(null);
        janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        janela.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent evento) { ambiente.autenticacao().sair(sessao); }
        });
        login(" ");
        janela.setVisible(true);
    }

    static void iniciar() {
        SwingUtilities.invokeLater(() -> {
            try {
                new DesktopSosDesk(AmbienteSosDesk.abrir());
            } catch (FalhaSosDesk | IllegalArgumentException e) {
                String mensagem = e instanceof FalhaSosDesk ? e.getMessage() : "Confira a configuração do ambiente local.";
                JOptionPane.showMessageDialog(null, mensagem, "SosDesk", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void login(String aviso) {
        JPanel cartao = formulario("Entrar no SosDesk");
        var email = ComponentesSosDesk.entrada(28);
        var senha = senha();
        ComponentesSosDesk.campo(cartao, "E-mail", email);
        ComponentesSosDesk.campo(cartao, "Senha", senha);
        JCheckBox revelar = new JCheckBox("Mostrar senha");
        revelar.setForeground(TemaSosDesk.SECUNDARIO);
        revelar.setOpaque(false);
        revelar.setFont(TemaSosDesk.fonte(Font.PLAIN, 13));
        char oculto = senha.getEchoChar();
        revelar.addActionListener(evento -> senha.setEchoChar(revelar.isSelected() ? (char) 0 : oculto));
        revelar.setAlignmentX(0f);
        cartao.add(revelar);
        JLabel mensagem = ComponentesSosDesk.texto(aviso);
        mensagem.setForeground(TemaSosDesk.SUCESSO);
        cartao.add(Box.createVerticalStrut(10));
        cartao.add(mensagem);
        cartao.add(Box.createVerticalStrut(10));
        var entrar = ComponentesSosDesk.botao("Entrar", true, null);
        var funcionario = ComponentesSosDesk.botao("Cadastrar funcionário", false, () -> cadastro(false));
        var atendente = ComponentesSosDesk.botao("Tenho um convite de atendente", false, () -> cadastro(true));
        cartao.add(entrar);
        cartao.add(Box.createVerticalStrut(12));
        cartao.add(funcionario);
        cartao.add(Box.createVerticalStrut(6));
        cartao.add(atendente);
        entrar.addActionListener(evento -> {
            String endereco = email.getText();
            char[] chave = senha.getPassword();
            senha.setText("");
            entrar.setEnabled(false);
            funcionario.setEnabled(false);
            atendente.setEnabled(false);
            executar(() -> {
                try {
                    return ambiente.autenticacao().entrar(endereco, chave);
                } finally {
                    Arrays.fill(chave, '\0');
                }
            }, this::abrirPainel, erro -> {
                exibirErro(mensagem, erro);
                entrar.setEnabled(true);
                funcionario.setEnabled(true);
                atendente.setEnabled(true);
            });
        });
        mostrarFormulario(cartao);
        janela.getRootPane().setDefaultButton(entrar);
    }

    private void cadastro(boolean suporte) {
        JPanel cartao = formulario(suporte ? "Cadastro por convite" : "Cadastro de funcionário");
        var nome = ComponentesSosDesk.entrada(28);
        var email = ComponentesSosDesk.entrada(28);
        var convite = senha();
        var setores = new JComboBox<>(Chamado.SETORES.toArray(String[]::new));
        setores.setSelectedIndex(-1);
        TemaSosDesk.estilizarCombo(setores);
        var senha = senha();
        var confirmacao = senha();
        ComponentesSosDesk.campo(cartao, "Nome completo", nome);
        ComponentesSosDesk.campo(cartao, "E-mail corporativo", email);
        if (suporte) {
            ComponentesSosDesk.campo(cartao, "Código de convite", convite);
        } else {
            ComponentesSosDesk.campo(cartao, "Setor", setores);
        }
        ComponentesSosDesk.campo(cartao, "Senha (mínimo de 12 caracteres)", senha);
        ComponentesSosDesk.campo(cartao, "Confirme a senha", confirmacao);
        JLabel mensagem = ComponentesSosDesk.texto(" ");
        cartao.add(mensagem);
        cartao.add(Box.createVerticalStrut(10));
        var cadastrar = ComponentesSosDesk.botao("Cadastrar", true, null);
        var voltar = ComponentesSosDesk.botao("Voltar para o login", false, () -> login(" "));
        cartao.add(cadastrar);
        cartao.add(Box.createVerticalStrut(8));
        cartao.add(voltar);
        cadastrar.addActionListener(evento -> {
            String pessoa = nome.getText();
            String endereco = email.getText();
            String setor = (String) setores.getSelectedItem();
            char[] codigo = convite.getPassword();
            char[] chave = senha.getPassword();
            char[] repetida = confirmacao.getPassword();
            senha.setText("");
            confirmacao.setText("");
            cadastrar.setEnabled(false);
            voltar.setEnabled(false);
            executar(() -> {
                try {
                    if (suporte) {
                        ambiente.autenticacao().cadastrarAtendente(pessoa, endereco, chave, repetida, new String(codigo));
                    } else {
                        ambiente.autenticacao().cadastrarFuncionario(pessoa, endereco, setor, chave, repetida);
                    }
                    return null;
                } finally {
                    Arrays.fill(chave, '\0');
                    Arrays.fill(repetida, '\0');
                    Arrays.fill(codigo, '\0');
                }
            }, ignorado -> login("Cadastro concluído. Entre com seu e-mail e senha."), erro -> {
                exibirErro(mensagem, erro);
                cadastrar.setEnabled(true);
                voltar.setEnabled(true);
            });
        });
        mostrarFormulario(cartao);
        janela.getRootPane().setDefaultButton(cadastrar);
    }

    private void abrirPainel(AutenticacaoSosDesk.Sessao autorizada) {
        sessao = autorizada;
        try {
            janela.getRootPane().setDefaultButton(null);
            janela.setContentPane(painelDoPerfil(ambiente, sessao, () -> {
                ambiente.autenticacao().sair(sessao);
                sessao = null;
                login("Sessão encerrada.");
            }));
            janela.validate();
            janela.repaint();
        } catch (FalhaSosDesk e) {
            ambiente.autenticacao().sair(sessao);
            sessao = null;
            login(e.getMessage());
        }
    }

    static PainelDeChamados painelDoPerfil(AmbienteSosDesk ambiente, AutenticacaoSosDesk.Sessao sessao, Runnable sair) {
        return new PainelDeChamados(ambiente, sessao, ambiente.autenticacao().usuario(sessao), sair);
    }

    private void mostrarFormulario(JPanel cartao) {
        JPanel centro = ComponentesSosDesk.pagina();
        JPanel grade = new JPanel(new GridBagLayout());
        grade.setOpaque(false);
        var posicao = new GridBagConstraints();
        posicao.anchor = GridBagConstraints.CENTER;
        grade.add(cartao, posicao);
        centro.add(ComponentesSosDesk.rolar(grade), BorderLayout.CENTER);
        janela.setContentPane(centro);
        janela.validate();
        janela.repaint();
    }

    private static JPanel formulario(String titulo) {
        JPanel cartao = ComponentesSosDesk.cartao();
        JPanel marca = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        marca.setOpaque(false);
        marca.setAlignmentX(0f);
        marca.add(SosDeskInterface.criarMarca(true));
        cartao.add(marca);
        cartao.add(Box.createVerticalStrut(14));
        cartao.add(ComponentesSosDesk.titulo(titulo));
        cartao.add(Box.createVerticalStrut(14));
        return cartao;
    }

    private static JPasswordField senha() {
        var campo = new JPasswordField(28);
        TemaSosDesk.estilizarEntrada(campo);
        return campo;
    }

    private static void exibirErro(JLabel mensagem, Throwable erro) {
        mensagem.setForeground(TemaSosDesk.ERRO);
        mensagem.setText(erro instanceof FalhaSosDesk ? erro.getMessage() : "Não foi possível concluir a operação.");
    }

    private static <T> void executar(Callable<T> tarefa, Consumer<T> sucesso, Consumer<Throwable> falha) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return tarefa.call(); }

            @Override protected void done() {
                try {
                    sucesso.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    falha.accept(e);
                } catch (ExecutionException e) {
                    falha.accept(e.getCause());
                }
            }
        }.execute();
    }
}
