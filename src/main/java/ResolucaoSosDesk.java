import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;

import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

final class ResolucaoSosDesk extends JPanel {
    private AnexoImagem evidencia;

    ResolucaoSosDesk(String numero, Runnable voltar, BiConsumer<String, AnexoImagem> concluir) {
        super(new BorderLayout());
        JPanel pagina = ComponentesSosDesk.pagina();
        JPanel cartao = ComponentesSosDesk.cartao();
        cartao.add(ComponentesSosDesk.titulo("Resolver " + numero));
        cartao.add(Box.createVerticalStrut(14));
        var solucao = ComponentesSosDesk.area("", 6, true);
        JLabel rotulo = ComponentesSosDesk.texto("Solução aplicada (obrigatória, até 2.000 caracteres)");
        rotulo.setLabelFor(solucao);
        cartao.add(rotulo);
        var rolagem = ComponentesSosDesk.rolar(solucao);
        rolagem.setAlignmentX(LEFT_ALIGNMENT);
        cartao.add(rolagem);
        cartao.add(Box.createVerticalStrut(14));

        var previa = ComponentesSosDesk.texto("Sem imagem de evidência");
        previa.setVerticalTextPosition(JLabel.BOTTOM);
        previa.setHorizontalTextPosition(JLabel.CENTER);
        cartao.add(previa);
        cartao.add(Box.createVerticalStrut(6));
        JLabel mensagem = TemaSosDesk.rotulo(" ", Font.PLAIN, 13, TemaSosDesk.ERRO);
        mensagem.putClientProperty("html.disable", true);
        var selecionar = ComponentesSosDesk.botao("Selecionar imagem", false, null);
        var remover = ComponentesSosDesk.botao("Remover imagem", false, () -> {
            evidencia = null;
            previa.setIcon(null);
            previa.setText("Sem imagem de evidência");
            selecionar.setText("Selecionar imagem");
            mensagem.setText(" ");
        });
        remover.setEnabled(false);
        remover.addActionListener(evento -> remover.setEnabled(false));
        JPanel anexos = acoes();
        anexos.add(selecionar);
        anexos.add(remover);
        cartao.add(anexos);
        cartao.add(mensagem);

        JPanel acoes = acoes();
        var cancelar = ComponentesSosDesk.botao("Voltar", false, voltar);
        acoes.add(cancelar);
        var confirmar = ComponentesSosDesk.botao("Concluir chamado", true, () -> {
            String descricao = solucao.getText().strip();
            if (descricao.codePoints().allMatch(cp -> Character.isWhitespace(cp) || Character.isSpaceChar(cp))
                    || Chamado.contarCaracteres(descricao) > 2000) {
                mensagem.setText("Descreva a solução em até 2.000 caracteres.");
                solucao.requestFocusInWindow();
                return;
            }
            confirmarConclusao(() -> {
                try {
                    concluir.accept(descricao, evidencia);
                } catch (FalhaSosDesk e) {
                    mensagem.setText(e.getMessage());
                }
            });
        });
        acoes.add(confirmar);
        selecionar.addActionListener(evento -> {
            Path caminho = SeletorDeImagem.selecionar(this, "Selecionar evidência da resolução");
            if (caminho == null) return;
            selecionar.setEnabled(false);
            remover.setEnabled(false);
            confirmar.setEnabled(false);
            mensagem.setText(" ");
            new SwingWorker<AnexoImagem, Void>() {
                @Override protected AnexoImagem doInBackground() throws IOException { return AnexoImagem.carregar(caminho); }

                @Override protected void done() {
                    try {
                        evidencia = get();
                        previa.setIcon(new ImageIcon(evidencia.previa()));
                        previa.setText(evidencia.nome());
                        selecionar.setText("Substituir imagem");
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        mensagem.setText("A leitura da imagem foi interrompida.");
                    } catch (ExecutionException e) {
                        mensagem.setText(e.getCause() instanceof IOException ? e.getCause().getMessage() : "Não foi possível carregar a imagem.");
                    } finally {
                        selecionar.setEnabled(true);
                        remover.setEnabled(evidencia != null);
                        confirmar.setEnabled(true);
                    }
                }
            }.execute();
        });
        pagina.add(ComponentesSosDesk.rolar(cartao));
        pagina.add(acoes, BorderLayout.SOUTH);
        add(pagina);
    }

    private void confirmarConclusao(Runnable concluir) {
        Window origem = SwingUtilities.getWindowAncestor(this);
        var janela = new JDialog(origem, "Confirmar resolução", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel conteudo = ComponentesSosDesk.pagina();
        conteudo.add(ComponentesSosDesk.texto("Confirmar a solução e marcar o chamado como resolvido?"), BorderLayout.CENTER);
        JPanel acoes = acoes();
        acoes.add(ComponentesSosDesk.botao("Cancelar", false, janela::dispose));
        acoes.add(ComponentesSosDesk.botao("Confirmar conclusão", true, () -> {
            janela.dispose();
            concluir.run();
        }));
        conteudo.add(acoes, BorderLayout.SOUTH);
        janela.setContentPane(conteudo);
        janela.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        janela.pack();
        janela.setLocationRelativeTo(this);
        janela.setVisible(true);
    }

    private static JPanel acoes() {
        JPanel painel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        painel.setOpaque(false);
        painel.setAlignmentX(LEFT_ALIGNMENT);
        return painel;
    }
}
