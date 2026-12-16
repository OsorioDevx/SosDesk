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
            System.out.println("Opção recebida: " + opcao);
        }
    }
}
