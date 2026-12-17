import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

final class HistoricoDeChamados {
    private static final String EXTENSAO = ".chamado";
    private static final DateTimeFormatter DATA_DO_ARQUIVO = new DateTimeFormatterBuilder().appendInstant(9).toFormatter();

    private final Path ultimoChamadoAnterior;
    private final Path pasta;

    HistoricoDeChamados(Path ultimoChamadoAnterior) {
        this.ultimoChamadoAnterior = ultimoChamadoAnterior.toAbsolutePath();
        pasta = this.ultimoChamadoAnterior.resolveSibling("historico");
    }

    List<Registro> listar() throws IOException {
        var registros = new ArrayList<Registro>();
        if (Files.exists(pasta)) {
            try (var arquivos = Files.list(pasta)) {
                for (Path caminho : arquivos.filter(Files::isRegularFile)
                        .filter(arquivo -> arquivo.getFileName().toString().endsWith(EXTENSAO)).toList()) {
                    registros.add(identificar(caminho));
                }
            }
        }
        registros.sort(Comparator.comparing(Registro::data).thenComparing(Registro::caminho).reversed());
        if (Files.isRegularFile(ultimoChamadoAnterior)) {
            registros.add(identificar(ultimoChamadoAnterior));
        }
        return registros;
    }

    Registro salvar(Chamado chamado) throws IOException {
        Instant data = Instant.now();
        String nome = DATA_DO_ARQUIVO.format(data).replace(':', '-') + "-" + UUID.randomUUID() + EXTENSAO;
        Path caminho = pasta.resolve(nome);
        new ArquivoDeChamado(caminho).salvar(chamado);
        return new Registro(caminho, chamado.categoria(), data);
    }

    private static Registro identificar(Path caminho) throws IOException {
        String categoria;
        try {
            categoria = new ArquivoDeChamado(caminho).lerCategoria();
        } catch (IOException e) {
            categoria = "Chamado indisponível";
        }
        return new Registro(caminho, categoria, Files.getLastModifiedTime(caminho).toInstant());
    }

    record Registro(Path caminho, String categoria, Instant data) {
        Chamado carregar() throws IOException {
            Chamado chamado = new ArquivoDeChamado(caminho).carregar();
            if (chamado == null) {
                throw new IOException("O chamado não está mais disponível.");
            }
            return chamado;
        }
    }
}
