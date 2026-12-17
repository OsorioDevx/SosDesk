import java.awt.Component;
import java.awt.Container;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SosDeskInterfaceTest {
    @TempDir
    Path pasta;

    @Test
    @Timeout(15)
    void validaFormularioEPermiteSubstituirOuRemoverOAnexo() throws Exception {
        var arquivo = new HistoricoDeChamados(pasta.resolve("ultimo-chamado"));
        var painel = naEdt(() -> new SosDeskInterface(arquivo));
        Path primeira = pasta.resolve("primeira.png");
        Path segunda = pasta.resolve("segunda.jpg");
        var imagem = new BufferedImage(32, 24, BufferedImage.TYPE_INT_RGB);
        assertTrue(ImageIO.write(imagem, "png", primeira.toFile()));
        assertTrue(ImageIO.write(imagem, "jpg", segunda.toFile()));
        Path invalida = Files.writeString(pasta.resolve("invalida.png"), "arquivo sem imagem");

        naEdt(() -> {
            JTextArea descricao = localizar(painel, JTextArea.class);
            assertFalse(descricao.isEnabled());
            escolha(painel, "Internet").doClick(0);
            assertTrue(descricao.isEnabled());
            localizar(painel, JTextField.class).setText("10");
            JComboBox<?> setores = lista(painel, "Seu setor (opcional)");
            assertEquals(7, setores.getItemCount());
            assertEquals(List.of("RH", "Financeiro", "Administrativo", "Marketing", "Diretoria", "Comercial"),
                    java.util.stream.IntStream.range(1, setores.getItemCount()).mapToObj(setores::getItemAt).toList());
            setores.setSelectedItem("Marketing");
            descricao.setText("   ");
            botao(painel, "Registrar chamado").doClick(0);
            assertTrue(exibe(painel, "Informe uma descrição entre 1 e 500 caracteres."));
            descricao.setText("x".repeat(500));
            descricao.append("x");
            assertEquals(500, descricao.getText().length());
            assertTrue(exibe(painel, "500 / 500"));
            descricao.setText("Conexão caiu.\nO roteador está ligado.");
            return null;
        });
        assertTrue(arquivo.listar().isEmpty());

        soltar(painel, primeira);
        soltar(painel, invalida);
        naEdt(() -> {
            assertTrue(exibe(painel, "primeira.png"));
            assertTrue(exibe(painel, "O arquivo não contém uma imagem válida."));
            return null;
        });
        soltar(painel, segunda);
        naEdt(() -> {
            assertTrue(exibe(painel, "segunda.jpg"));
            botao(painel, "Registrar chamado").doClick(0);
            assertTrue(exibe(painel, "URGENTE"));
            assertTrue(escolha(painel, "Histórico").isSelected());
            return null;
        });
        Chamado primeiroChamado = arquivo.listar().getFirst().carregar();
        assertEquals("segunda.jpg", primeiroChamado.anexo().nome());
        assertEquals("Marketing", primeiroChamado.setor());

        naEdt(() -> {
            var reaberto = new SosDeskInterface(arquivo);
            assertTrue(exibe(reaberto, "segunda.jpg"));
            assertTrue(exibe(reaberto, "Marketing"));
            assertTrue(componentes(reaberto).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                    .anyMatch(campo -> campo.getText().equals("Conexão caiu.\nO roteador está ligado.")));
            escolha(painel, "Novo chamado").doClick(0);
            assertTrue(escolha(painel, "Internet").isSelected());
            botao(painel, "Remover").doClick(0);
            lista(painel, "Seu setor (opcional)").setSelectedItem("Financeiro");
            localizar(painel, JTextArea.class).setText("Conexão voltou.");
            botao(painel, "Registrar chamado").doClick(0);
            assertTrue(exibe(painel, "Sem anexo"));
            assertTrue(exibe(painel, "Financeiro"));
            assertTrue(exibe(painel, "Conexão voltou."));
            return null;
        });
        assertNull(arquivo.listar().getFirst().carregar().anexo());

        Files.delete(segunda);
        naEdt(() -> {
            var reaberto = new SosDeskInterface(arquivo);
            escolha(reaberto, "Histórico").doClick(0);
            JList<?> historico = localizar(reaberto, JList.class);
            assertEquals(2, historico.getModel().getSize());
            assertEquals(0, historico.getSelectedIndex());
            assertTrue(exibe(reaberto, "Financeiro"));
            historico.setSelectedIndex(1);
            assertTrue(exibe(reaberto, "Marketing"));
            assertTrue(exibe(reaberto, "segunda.jpg"));
            assertTrue(exibe(reaberto, "Conexão caiu.\nO roteador está ligado."));
            historico.setSelectedIndex(0);
            assertTrue(exibe(reaberto, "Sem anexo"));
            assertTrue(exibe(reaberto, "Financeiro"));
            return null;
        });
    }

    @Test
    void permiteRegistrarSemInformarSetor() throws Exception {
        var arquivo = new HistoricoDeChamados(pasta.resolve("ultimo-chamado"));
        naEdt(() -> {
            var painel = new SosDeskInterface(arquivo);
            escolha(painel, "Internet").doClick(0);
            localizar(painel, JTextField.class).setText("10");
            localizar(painel, JTextArea.class).setText("Sem conexão.");
            botao(painel, "Registrar chamado").doClick(0);
            assertTrue(exibe(painel, "Não informado"));
            return null;
        });
        assertNull(arquivo.listar().getFirst().carregar().setor());
    }

    @Test
    void reorganizaCartoesAoRedimensionarSemPerderASelecao() throws Exception {
        naEdt(() -> {
            var painel = new SosDeskInterface(new HistoricoDeChamados(pasta.resolve("ultimo-chamado")));
            JToggleButton hardware = escolha(painel, "Hardware");
            JToggleButton internet = escolha(painel, "Internet");
            internet.doClick(0);

            painel.setSize(1120, 800);
            organizarComponentes(painel);
            assertEquals(hardware.getY(), internet.getY());
            painel.setSize(744, 620);
            organizarComponentes(painel);
            assertTrue(internet.getY() > hardware.getY());
            assertEquals(hardware.getHeight(), internet.getHeight());
            assertTrue(internet.getHeight() >= internet.getPreferredSize().height);
            assertTrue(internet.isSelected());
            return null;
        });
    }

    private static void organizarComponentes(Container painel) {
        painel.doLayout();
        for (Component componente : painel.getComponents()) {
            if (componente instanceof Container filho) {
                organizarComponentes(filho);
            }
        }
    }

    private static void soltar(SosDeskInterface painel, Path caminho) throws Exception {
        naEdt(() -> {
            JLabel area = componentes(painel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .filter(rotulo -> rotulo.getTransferHandler() != null).findFirst().orElseThrow();
            assertTrue(area.getTransferHandler().importData(new TransferHandler.TransferSupport(area,
                    new ArquivoArrastado(caminho.toFile()))));
            return null;
        });
        while (!naEdt(() -> botao(painel, "Registrar chamado").isEnabled())) {
            Thread.sleep(20);
        }
    }

    private static boolean exibe(Container painel, String texto) {
        return componentes(painel).anyMatch(componente ->
                componente instanceof JLabel rotulo && texto.equals(rotulo.getText())
                        || componente instanceof JTextArea campo && texto.equals(campo.getText()));
    }

    private static JButton botao(Container painel, String texto) {
        return componentes(painel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(botao -> texto.equals(botao.getText())).findFirst().orElseThrow();
    }

    private static JToggleButton escolha(Container painel, String texto) {
        return componentes(painel).filter(JToggleButton.class::isInstance).map(JToggleButton.class::cast)
                .filter(botao -> texto.equals(botao.getText())).findFirst().orElseThrow();
    }

    private static JComboBox<?> lista(Container painel, String titulo) {
        return componentes(painel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(rotulo -> titulo.equals(rotulo.getText()) && rotulo.getLabelFor() instanceof JComboBox<?>)
                .map(rotulo -> (JComboBox<?>) rotulo.getLabelFor()).findFirst().orElseThrow();
    }

    private static <T> T localizar(Container painel, Class<T> tipo) {
        return componentes(painel).filter(tipo::isInstance).map(tipo::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> componentes(Component componente) {
        if (componente instanceof Container grupo) {
            return Stream.concat(Stream.of(componente), Stream.of(grupo.getComponents()).flatMap(SosDeskInterfaceTest::componentes));
        }
        return Stream.of(componente);
    }

    private static <T> T naEdt(Callable<T> acao) throws Exception {
        var tarefa = new FutureTask<>(acao);
        SwingUtilities.invokeAndWait(tarefa);
        return tarefa.get();
    }

    private record ArquivoArrastado(File arquivo) implements Transferable {
        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.javaFileListFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor formato) {
            return DataFlavor.javaFileListFlavor.equals(formato);
        }

        @Override
        public Object getTransferData(DataFlavor formato) throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(formato)) {
                throw new UnsupportedFlavorException(formato);
            }
            return List.of(arquivo);
        }
    }
}
