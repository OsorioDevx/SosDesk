import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoricoDeChamadosTest {
    @TempDir
    Path pasta;

    @Test
    void preservaRegistroAnteriorECarregaNovosChamadosEmOrdem() throws IOException {
        Path ultimoChamadoAnterior = pasta.resolve("ultimo-chamado");
        new ArquivoDeChamado(ultimoChamadoAnterior).salvar(new Chamado("Hardware", null, 1, "Teclado com problema.", null));
        var historico = new HistoricoDeChamados(ultimoChamadoAnterior);

        assertEquals(1, historico.listar().size());
        historico.salvar(new Chamado("Internet", "RH", 9, "Primeira queda de conexão.", null));
        historico.salvar(new Chamado("Internet", "Comercial", 10, "Segunda queda de conexão.", null));

        var registros = new HistoricoDeChamados(ultimoChamadoAnterior).listar();
        assertEquals(3, registros.size());
        assertEquals("Segunda queda de conexão.", registros.get(0).carregar().descricao());
        assertEquals("Comercial", registros.get(0).carregar().setor());
        assertEquals("Primeira queda de conexão.", registros.get(1).carregar().descricao());
        assertEquals("Teclado com problema.", registros.get(2).carregar().descricao());
        assertTrue(Files.isRegularFile(ultimoChamadoAnterior));
    }

    @Test
    void permiteConsultarOsDemaisChamadosSeUmArquivoEstiverCorrompido() throws IOException {
        var historico = new HistoricoDeChamados(pasta.resolve("ultimo-chamado"));
        var registro = historico.salvar(new Chamado("Software", "RH", 1, "Falha ao abrir.", null));
        Files.writeString(registro.caminho(), "incompleto");
        historico.salvar(new Chamado("Hardware", "Marketing", 1, "Falha no monitor.", null));

        var registros = historico.listar();
        assertEquals(2, registros.size());
        assertEquals("Falha no monitor.", registros.getFirst().carregar().descricao());
        assertEquals("Chamado indisponível", registros.getLast().categoria());
        assertThrows(IOException.class, registros.getLast()::carregar);
    }
}
