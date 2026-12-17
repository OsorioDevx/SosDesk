import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

final class ArquivoDeChamado {
    private static final int CAMPO_SETOR = 1;
    private final Path arquivo;

    ArquivoDeChamado(Path arquivo) {
        this.arquivo = arquivo.toAbsolutePath();
    }

    String lerCategoria() throws IOException {
        try (var entrada = new DataInputStream(Files.newInputStream(arquivo))) {
            return entrada.readUTF();
        }
    }

    Chamado carregar() throws IOException {
        try (var entrada = new DataInputStream(Files.newInputStream(arquivo))) {
            String categoria = entrada.readUTF();
            int quantidade = entrada.readInt();
            String descricao = entrada.readUTF();
            AnexoImagem anexo = null;
            if (entrada.readBoolean()) {
                String nome = entrada.readUTF();
                int tamanho = entrada.readInt();
                if (tamanho <= 0 || tamanho > AnexoImagem.LIMITE_BYTES) {
                    throw new IOException("Tamanho de anexo inválido no chamado salvo.");
                }
                byte[] conteudo = new byte[tamanho];
                entrada.readFully(conteudo);
                anexo = AnexoImagem.validar(nome, conteudo);
            }
            // Os arquivos salvos antes do campo Setor terminam após o anexo.
            int campo = entrada.read();
            if (campo != -1 && campo != CAMPO_SETOR) {
                throw new IOException("Campo de setor inválido no chamado salvo.");
            }
            String setor = campo == CAMPO_SETOR ? entrada.readUTF() : null;
            return new Chamado(categoria, setor, quantidade, descricao, anexo);
        } catch (NoSuchFileException e) {
            return null;
        } catch (IllegalArgumentException e) {
            throw new IOException("O chamado salvo contém dados inválidos.", e);
        }
    }

    void salvar(Chamado chamado) throws IOException {
        Path pasta = Files.createDirectories(arquivo.getParent());
        Path temporario = Files.createTempFile(pasta, "chamado-", ".tmp");
        try {
            try (var saida = new DataOutputStream(Files.newOutputStream(temporario))) {
                saida.writeUTF(chamado.categoria());
                saida.writeInt(chamado.funcionariosAfetados());
                saida.writeUTF(chamado.descricao());
                AnexoImagem anexo = chamado.anexo();
                saida.writeBoolean(anexo != null);
                if (anexo != null) {
                    saida.writeUTF(anexo.nome());
                    saida.writeInt(anexo.conteudo().length);
                    saida.write(anexo.conteudo());
                }
                if (chamado.setor() != null) {
                    saida.writeByte(CAMPO_SETOR);
                    saida.writeUTF(chamado.setor());
                }
            }
            try {
                Files.move(temporario, arquivo, ATOMIC_MOVE, REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, arquivo, REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporario);
        }
    }
}
