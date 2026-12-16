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
        System.out.print("Digite sua opção: ");

        try (Scanner scanner = new Scanner(System.in)) {
            if (!scanner.hasNextInt()) {
                System.out.println("Entrada inválida. Digite um número inteiro.");
                return;
            }

            int opcao = scanner.nextInt();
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
                    return;
            }

            System.out.println();
            System.out.print("Quantos funcionários foram afetados? ");
            if (!scanner.hasNextInt()) {
                System.out.println("Quantidade inválida. Digite um número inteiro maior que zero.");
                return;
            }

            int funcionariosAfetados = scanner.nextInt();
            if (funcionariosAfetados <= 0) {
                System.out.println("Quantidade inválida. Digite um número inteiro maior que zero.");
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
}
