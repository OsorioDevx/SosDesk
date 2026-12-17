import java.awt.image.BufferedImage;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChamadoComAnexoTest {
    @TempDir
    Path pasta;

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\n\t", "\u00a0"})
    void rejeitaDescricaoEmBranco(String descricao) {
        assertThrows(IllegalArgumentException.class, () -> new Chamado("Internet", "RH", 10, descricao, null));
    }

    @Test
    void contaCaracteresUnicodeEDefineOLimite() {
        String descricao = "🖥".repeat(499) + "\n";
        assertEquals(500, Chamado.contarCaracteres(descricao));
        assertEquals(descricao, new Chamado("Internet", "RH", 10, descricao, null).descricao());
        assertThrows(IllegalArgumentException.class, () -> new Chamado("Internet", "RH", 10, descricao + "a", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"captura.PNG", "captura.JPG", "captura.jpeg"})
    void aceitaImagemValidaEGeraPrevia(String nome) throws IOException {
        Path imagem = criarImagem(pasta.resolve(nome), nome.endsWith("PNG") ? "png" : "jpg");
        AnexoImagem anexo = AnexoImagem.carregar(imagem);
        assertEquals(nome, anexo.nome());
        assertArrayEquals(Files.readAllBytes(imagem), anexo.conteudo());
        assertEquals(240, anexo.previa().getWidth());
        assertEquals(60, anexo.previa().getHeight());
    }

    @Test
    void rejeitaExtensaoConteudoIncompativelCorrupcaoETamanhoExcedido() throws IOException {
        Path png = criarImagem(pasta.resolve("captura.png"), "png");
        byte[] conteudo = Files.readAllBytes(png);
        assertThrows(IOException.class, () -> AnexoImagem.validar("captura.gif", conteudo));
        assertThrows(IOException.class, () -> AnexoImagem.validar("captura.jpg", conteudo));
        assertThrows(IOException.class, () -> AnexoImagem.validar("captura.png", new byte[]{1, 2, 3}));
        assertThrows(IOException.class, () -> AnexoImagem.validar("captura.png", Arrays.copyOf(conteudo, conteudo.length - 1)));
        assertThrows(IOException.class, () -> AnexoImagem.carregar(
                Files.write(pasta.resolve("grande.png"), new byte[AnexoImagem.LIMITE_BYTES + 1])));
    }

    @Test
    void recuperaDescricaoEImagemMesmoAposRemoverOOriginal() throws IOException {
        Path destino = pasta.resolve("dados/ultimo-chamado");
        var arquivo = new ArquivoDeChamado(destino);
        assertNull(arquivo.carregar());

        Path imagem = criarImagem(pasta.resolve("captura.png"), "png");
        AnexoImagem anexo = AnexoImagem.carregar(imagem);
        arquivo.salvar(new Chamado("Hardware", "Financeiro", 9, "Monitor apagado.\nO cabo está conectado.", anexo));
        Files.delete(imagem);

        Chamado salvo = new ArquivoDeChamado(destino).carregar();
        assertEquals("Hardware", salvo.categoria());
        assertEquals("Financeiro", salvo.setor());
        assertEquals("NORMAL", salvo.prioridade());
        assertEquals("Monitor apagado.\nO cabo está conectado.", salvo.descricao());
        assertEquals("captura.png", salvo.anexo().nome());
        assertArrayEquals(anexo.conteudo(), salvo.anexo().conteudo());

        arquivo.salvar(new Chamado("Internet", "Comercial", 10, "Sem acesso.", null));
        salvo = arquivo.carregar();
        assertEquals("URGENTE", salvo.prioridade());
        assertEquals("Sem acesso.", salvo.descricao());
        assertEquals("Comercial", salvo.setor());
        assertNull(salvo.anexo());
    }

    @Test
    void recuperaChamadoSalvoAntesDaInclusaoDoSetor() throws IOException {
        Path destino = pasta.resolve("ultimo-chamado");
        byte[] imagem = Files.readAllBytes(criarImagem(pasta.resolve("captura.png"), "png"));
        try (var saida = new DataOutputStream(Files.newOutputStream(destino))) {
            saida.writeUTF("Internet");
            saida.writeInt(10);
            saida.writeUTF("Sem conexão.");
            saida.writeBoolean(true);
            saida.writeUTF("captura.png");
            saida.writeInt(imagem.length);
            saida.write(imagem);
        }

        Chamado chamado = new ArquivoDeChamado(destino).carregar();
        assertNull(chamado.setor());
        assertEquals("Sem conexão.", chamado.descricao());
        assertArrayEquals(imagem, chamado.anexo().conteudo());
    }

    private static Path criarImagem(Path caminho, String formato) throws IOException {
        var imagem = new BufferedImage(480, 120, BufferedImage.TYPE_INT_RGB);
        assertTrue(ImageIO.write(imagem, formato, caminho.toFile()));
        return caminho;
    }
}
