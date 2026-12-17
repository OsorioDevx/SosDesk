import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

final class BancoSosDesk {
    private final String url;

    BancoSosDesk(Path arquivo) {
        Path caminho = arquivo.toAbsolutePath().normalize();
        try {
            if (caminho.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                Files.createDirectories(caminho.getParent(), PosixFilePermissions.asFileAttribute(
                        PosixFilePermissions.fromString("rwx------")));
                try {
                    Files.createFile(caminho, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
                } catch (java.nio.file.FileAlreadyExistsException e) {
                    if (!Files.isRegularFile(caminho, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                        throw new IOException("Arquivo de banco inválido.", e);
                    }
                    Files.setPosixFilePermissions(caminho, PosixFilePermissions.fromString("rw-------"));
                }
            } else {
                Files.createDirectories(caminho.getParent());
            }
        } catch (IOException e) {
            throw new FalhaSosDesk("Não foi possível preparar o banco de dados local.", e);
        }
        url = "jdbc:sqlite:" + caminho;
        acessar(true, conexao -> {
            try (var comando = conexao.createStatement(); var versao = comando.executeQuery("PRAGMA user_version")) {
                if (!versao.next()) throw new SQLException("Versão do banco indisponível");
                int atual = versao.getInt(1);
                versao.close();
                if (atual == 0) {
                    try (var script = BancoSosDesk.class.getResourceAsStream("/banco/V1.sql")) {
                        if (script == null) throw new SQLException("Schema indisponível");
                        for (String sql : new String(script.readAllBytes(), StandardCharsets.UTF_8).split(";")) {
                            if (!sql.isBlank()) comando.execute(sql);
                        }
                    } catch (IOException e) {
                        throw new SQLException("Falha ao ler o schema", e);
                    }
                    comando.execute("PRAGMA user_version = 1");
                } else if (atual != 1) {
                    throw new FalhaSosDesk("A versão do banco local é incompatível com esta aplicação.");
                }
            }
            return null;
        });
    }

    <T> T acessar(boolean escrita, Operacao<T> operacao) {
        try (var conexao = DriverManager.getConnection(url); var controle = conexao.createStatement()) {
            controle.execute("PRAGMA foreign_keys = ON");
            controle.execute("PRAGMA busy_timeout = 5000");
            controle.execute(escrita ? "BEGIN IMMEDIATE" : "BEGIN");
            try {
                T resultado = operacao.executar(conexao);
                controle.execute("COMMIT");
                return resultado;
            } catch (SQLException | RuntimeException e) {
                try {
                    controle.execute("ROLLBACK");
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new FalhaSosDesk("Não foi possível acessar o banco de dados. Tente novamente.", e);
        }
    }

    @FunctionalInterface
    interface Operacao<T> {
        T executar(Connection conexao) throws SQLException;
    }
}
