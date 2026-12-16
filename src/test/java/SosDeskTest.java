import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Isolated("Redireciona a entrada e a saída do terminal")
class SosDeskTest {
    @ParameterizedTest
    @CsvSource({
            "1, Hardware, 1, NORMAL",
            "2, Software, 9, NORMAL",
            "3, Internet, 10, URGENTE",
            "4, Acesso e permissões, 15, URGENTE"
    })
    void registraChamadoComCategoriaPrioridadeEStatus(int opcao, String categoria,
                                                      int quantidade, String prioridade) {
        String saida = executar(opcao + "\n" + quantidade + "\n");

        assertTrue(saida.contains("CHAMADO REGISTRADO"));
        assertTrue(saida.contains("Categoria: " + categoria));
        assertTrue(saida.contains("Funcionários afetados: " + quantidade));
        assertTrue(saida.contains("Prioridade: " + prioridade));
        assertTrue(saida.contains("Status: Aguardando atendimento"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"5", "abc", "2.5", "", "1 2", "2147483648"})
    void pedeOutraCategoriaQuandoARespostaEInvalida(String categoriaInvalida) {
        String saida = executar(categoriaInvalida + "\n3\n10\n");

        assertEquals(2, contarPerguntas(saida, "Digite sua opção: "));
        assertEquals(1, contarPerguntas(saida, "Quantos funcionários foram afetados? "));
        assertTrue(saida.contains("Categoria: Internet"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "abc", "2.5", "2,5", "", "10 15", "2147483648"})
    void pedeOutraQuantidadeSemPerderACategoria(String quantidadeInvalida) {
        String saida = executar("3\n" + quantidadeInvalida + "\n9\n");

        assertEquals(1, contarPerguntas(saida, "Digite sua opção: "));
        assertEquals(2, contarPerguntas(saida, "Quantos funcionários foram afetados? "));
        assertTrue(saida.contains("Quantidade inválida."));
        assertTrue(saida.contains("Categoria: Internet"));
        assertTrue(saida.contains("Funcionários afetados: 9"));
        assertTrue(saida.contains("Prioridade: NORMAL"));
    }

    @Test
    void registraUmUnicoChamadoAposCorrigirOsDoisCampos() {
        String saida = executar("8\n3\n0\n10\n");

        assertTrue(saida.contains("Erro: categoria inexistente."));
        assertTrue(saida.contains("Quantidade inválida. O valor deve ser maior que zero."));
        assertEquals(1, saida.lines().filter(linha -> linha.contains("CHAMADO REGISTRADO")).count());
        assertTrue(saida.contains("Categoria: Internet"));
        assertTrue(saida.contains("Funcionários afetados: 10"));
        assertTrue(saida.contains("Prioridade: URGENTE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "8\n", "3\n", "3\n0\n", "3\nabc\n"})
    void encerraSemRegistrarQuandoAEntradaAcaba(String entrada) {
        String saida = executar(entrada);

        assertTrue(saida.contains("Entrada encerrada. Nenhum chamado foi registrado."));
        assertFalse(saida.contains("CHAMADO REGISTRADO"));
    }

    private static long contarPerguntas(String saida, String pergunta) {
        return saida.lines().filter(linha -> linha.startsWith(pergunta)).count();
    }

    private static String executar(String entrada) {
        InputStream entradaOriginal = System.in;
        PrintStream saidaOriginal = System.out;
        ByteArrayOutputStream saida = new ByteArrayOutputStream();

        try (PrintStream terminal = new PrintStream(saida, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(entrada.getBytes(StandardCharsets.UTF_8)));
            System.setOut(terminal);
            SosDesk.main(new String[0]);
        } finally {
            System.setIn(entradaOriginal);
            System.setOut(saidaOriginal);
        }

        return saida.toString(StandardCharsets.UTF_8);
    }
}
