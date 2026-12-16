import java.util.Scanner;

public class SosDesk {
    public static void main(String[] args) {
        System.out.println("================================");
        System.out.println("       SOSDESK SYSTEM");
        System.out.println("================================");
        System.out.println();
        System.out.println("Selecione a categoria do problema:");
        System.out.println();
        System.out.println("1 - Hardware");
        System.out.println("2 - Software");
        System.out.println("3 - Internet");
        System.out.println("4 - Acesso e permissões");
        System.out.println();

        try (Scanner scanner = new Scanner(System.in)) {
            String categoria = lerCategoria(scanner);
            if (categoria == null) {
                return;
            }

            System.out.println();
            Integer funcionariosAfetados = lerQuantidade(scanner);
            if (funcionariosAfetados == null) {
                return;
            }

            String prioridade = funcionariosAfetados >= 10 ? "URGENTE" : "NORMAL";

            System.out.println();
            System.out.println("================================");
            System.out.println("       CHAMADO REGISTRADO");
            System.out.println("================================");
            System.out.println();
            System.out.println("Categoria: " + categoria);
            System.out.println("Funcionários afetados: " + funcionariosAfetados);
            System.out.println("Prioridade: " + prioridade);
            System.out.println("Status: Aguardando atendimento");
        }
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
                    categoria = "Hardware";
                    break;
                case 2:
                    categoria = "Software";
                    break;
                case 3:
                    categoria = "Internet";
                    break;
                case 4:
                    categoria = "Acesso e permissões";
                    break;
                default:
                    System.out.println("Erro: categoria inexistente.");
                    System.out.println("Escolha uma opção entre 1 e 4.");
                    continue;
            }

            return categoria;
        }
    }

    private static Integer lerQuantidade(Scanner scanner) {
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

    private static Integer lerInteiro(Scanner scanner, String pergunta, String mensagemInvalida) {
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
                System.out.println(mensagemInvalida);
            }
        }
    }
}
