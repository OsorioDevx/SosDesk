import java.util.Scanner;

public class SosDesk {
    private static final String HARDWARE = "Hardware";
    private static final String SOFTWARE = "Software";
    private static final String INTERNET = "Internet";
    private static final String ACESSO_E_PERMISSOES = "Acesso e permissões";
    private static final int LIMIAR_DE_URGENCIA = 10;

    public static void main(String[] args) {
        exibirMenu();

        try (Scanner scanner = new Scanner(System.in)) {
            String categoria = lerCategoria(scanner);
            if (categoria == null) {
                return;
            }

            System.out.println();
            Integer funcionariosAfetados = lerQuantidadeDeFuncionarios(scanner);
            if (funcionariosAfetados == null) {
                return;
            }

            String prioridade = funcionariosAfetados >= LIMIAR_DE_URGENCIA ? "URGENTE" : "NORMAL";
            exibirResumo(categoria, funcionariosAfetados, prioridade);
        }
    }

    private static void exibirMenu() {
        exibirCabecalho("SOSDESK SYSTEM");
        System.out.println("Selecione a categoria do problema:");
        System.out.println();
        System.out.println("1 - " + HARDWARE);
        System.out.println("2 - " + SOFTWARE);
        System.out.println("3 - " + INTERNET);
        System.out.println("4 - " + ACESSO_E_PERMISSOES);
        System.out.println();
    }

    private static String lerCategoria(Scanner scanner) {
        while (true) {
            Integer opcao = lerInteiro(scanner, "Digite sua opção: ",
                    "Entrada inválida. Digite um número inteiro de 1 a 4.");
            if (opcao == null) {
                return null;
            }

            String categoria;
            switch (opcao) {
                case 1:
                    categoria = HARDWARE;
                    break;
                case 2:
                    categoria = SOFTWARE;
                    break;
                case 3:
                    categoria = INTERNET;
                    break;
                case 4:
                    categoria = ACESSO_E_PERMISSOES;
                    break;
                default:
                    System.out.println("Erro: categoria inexistente.");
                    System.out.println("Escolha uma opção entre 1 e 4.");
                    continue;
            }

            return categoria;
        }
    }

    private static Integer lerQuantidadeDeFuncionarios(Scanner scanner) {
        while (true) {
            Integer quantidade = lerInteiro(scanner, "Quantos funcionários foram afetados? ",
                    "Quantidade inválida. Digite um número inteiro maior que zero.");
            if (quantidade == null) {
                return null;
            }

            if (quantidade > 0) {
                return quantidade;
            }

            System.out.println("Quantidade inválida. O valor deve ser maior que zero.");
        }
    }

    private static void exibirResumo(String categoria, int funcionariosAfetados, String prioridade) {
        System.out.println();
        exibirCabecalho("CHAMADO REGISTRADO");
        System.out.println("Categoria: " + categoria);
        System.out.println("Funcionários afetados: " + funcionariosAfetados);
        System.out.println("Prioridade: " + prioridade);
        System.out.println("Status: Aguardando atendimento");
    }

    private static void exibirCabecalho(String titulo) {
        System.out.println("================================");
        System.out.println("       " + titulo);
        System.out.println("================================");
        System.out.println();
    }

    private static Integer lerInteiro(Scanner scanner, String pergunta, String mensagemDeErro) {
        while (true) {
            System.out.print(pergunta);
            if (!scanner.hasNextLine()) {
                System.out.println("\nEntrada encerrada. Nenhum chamado foi registrado.");
                return null;
            }

            String entrada = scanner.nextLine().strip();
            try {
                return Integer.parseInt(entrada);
            } catch (NumberFormatException e) {
                System.out.println(mensagemDeErro);
            }
        }
    }
}
