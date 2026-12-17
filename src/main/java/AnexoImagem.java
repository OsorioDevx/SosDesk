import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

record AnexoImagem(String nome, byte[] conteudo, BufferedImage previa) {
    static final int LIMITE_BYTES = 5 * 1024 * 1024;
    private static final int LIMITE_DIMENSAO = 32_768;
    private static final int LARGURA_PREVIA = 240;
    private static final int ALTURA_PREVIA = 96;

    static AnexoImagem carregar(Path arquivo) throws IOException {
        if (!Files.isRegularFile(arquivo)) {
            throw new IOException("Selecione um arquivo de imagem.");
        }
        byte[] conteudo;
        try (var entrada = Files.newInputStream(arquivo)) {
            conteudo = entrada.readNBytes(LIMITE_BYTES + 1);
        } catch (IOException e) {
            throw new IOException("Não foi possível ler a imagem selecionada.", e);
        }
        return validar(arquivo.getFileName().toString(), conteudo);
    }

    static AnexoImagem validar(String nome, byte[] conteudo) throws IOException {
        return validar(nome, conteudo, LARGURA_PREVIA, ALTURA_PREVIA);
    }

    static AnexoImagem validar(String nome, byte[] conteudo, int larguraPrevia, int alturaPrevia) throws IOException {
        String minusculo = nome.toLowerCase(Locale.ROOT);
        String formato;
        if (minusculo.endsWith(".png")) {
            formato = "png";
        } else if (minusculo.endsWith(".jpg") || minusculo.endsWith(".jpeg")) {
            formato = "jpeg";
        } else {
            throw new IOException("Use uma imagem PNG, JPG ou JPEG.");
        }
        if (conteudo.length > LIMITE_BYTES) {
            throw new IOException("A imagem deve ter até 5 MB.");
        }

        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(conteudo))) {
            var leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) {
                throw new IOException("O arquivo não contém uma imagem válida.");
            }

            var leitor = leitores.next();
            try {
                if (!formato.equalsIgnoreCase(leitor.getFormatName())) {
                    throw new IOException("O conteúdo da imagem não corresponde à extensão.");
                }
                if (!temMarcadorFinal(formato, conteudo)) {
                    throw new IOException("A imagem está incompleta ou corrompida.");
                }
                leitor.setInput(entrada, true, true);
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if (largura > LIMITE_DIMENSAO || altura > LIMITE_DIMENSAO) {
                    throw new IOException("As dimensões da imagem são grandes demais para a prévia.");
                }
                var parametros = leitor.getDefaultReadParam();
                int passo = Math.max(1, Math.max(largura / larguraPrevia, altura / alturaPrevia));
                parametros.setSourceSubsampling(passo, passo, 0, 0);
                boolean[] avisoDeLeitura = {false};
                leitor.addIIOReadWarningListener((origem, aviso) -> avisoDeLeitura[0] = true);
                BufferedImage imagem = leitor.read(0, parametros);
                if (avisoDeLeitura[0]) {
                    throw new IOException("A imagem está incompleta ou corrompida.");
                }
                return new AnexoImagem(nome, conteudo, reduzir(imagem, larguraPrevia, alturaPrevia));
            } finally {
                leitor.dispose();
            }
        } catch (javax.imageio.IIOException | RuntimeException e) {
            throw new IOException("A imagem está incompleta ou corrompida.", e);
        }
    }

    private static boolean temMarcadorFinal(String formato, byte[] conteudo) {
        if (formato.equals("jpeg")) {
            return conteudo.length >= 2 && conteudo[conteudo.length - 2] == (byte) 0xff
                    && conteudo[conteudo.length - 1] == (byte) 0xd9;
        }
        byte[] fimPng = {0, 0, 0, 0, 'I', 'E', 'N', 'D', (byte) 0xae, 0x42, 0x60, (byte) 0x82};
        return conteudo.length >= fimPng.length && java.util.Arrays.equals(
                conteudo, conteudo.length - fimPng.length, conteudo.length, fimPng, 0, fimPng.length);
    }

    private static BufferedImage reduzir(BufferedImage imagem, int larguraPrevia, int alturaPrevia) {
        double escala = Math.min(1, Math.min((double) larguraPrevia / imagem.getWidth(),
                (double) alturaPrevia / imagem.getHeight()));
        int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
        var previa = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graficos = previa.createGraphics();
        try {
            graficos.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graficos.drawImage(imagem, 0, 0, largura, altura, null);
        } finally {
            graficos.dispose();
        }
        return previa;
    }
}
