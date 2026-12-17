import java.io.Console;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ComandosLocais {
    private ComandosLocais() { }

    public static void main(String[] args) {
        if (args.length != 1 || !List.of("inicializar", "primeiro-atendente", "demo").contains(args[0])) {
            System.err.println("Uso: ComandosLocais inicializar | primeiro-atendente | demo");
            return;
        }
        try {
            switch (args[0]) {
                case "inicializar" -> {
                    AmbienteSosDesk.abrir();
                    System.out.println("Banco local inicializado.");
                }
                case "primeiro-atendente" -> primeiroAtendente();
                case "demo" -> {
                    String caminho = System.getenv("SOSDESK_DB_PATH");
                    String dominio = System.getenv("SOSDESK_EMAIL_DOMAIN");
                    if (caminho == null || caminho.isBlank() || (dominio != null && !dominio.isBlank()
                            && !dominio.strip().equalsIgnoreCase("empresa.example"))) {
                        throw new FalhaSosDesk("Informe um banco separado em SOSDESK_DB_PATH e use o domínio empresa.example para a demo.");
                    }
                    for (String conta : popular(AmbienteSosDesk.abrir())) System.out.println(conta);
                }
                default -> throw new IllegalStateException();
            }
        } catch (FalhaSosDesk e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static void primeiroAtendente() {
        Console terminal = System.console();
        if (terminal == null) throw new FalhaSosDesk("Use um terminal interativo para digitar a senha sem exibi-la.");
        String nome = terminal.readLine("Nome completo: ");
        String email = terminal.readLine("E-mail corporativo: ");
        char[] senha = terminal.readPassword("Senha: ");
        char[] confirmacao = terminal.readPassword("Confirme a senha: ");
        try {
            criarPrimeiro(AmbienteSosDesk.abrir(), nome, email, senha, confirmacao, Clock.systemUTC());
            System.out.println("Primeiro atendente cadastrado. Entre com as credenciais escolhidas.");
        } finally {
            if (senha != null) Arrays.fill(senha, '\0');
            if (confirmacao != null) Arrays.fill(confirmacao, '\0');
        }
    }

    static void criarPrimeiro(AmbienteSosDesk ambiente, String nome, String email, char[] senha, char[] confirmacao, Clock relogio) {
        var dados = ambiente.autenticacao().prepararCadastro(nome, email, senha, confirmacao);
        ambiente.banco().acessar(true, c -> {
            try (var consultar = c.prepareStatement("SELECT 1 FROM users WHERE role = 'ATENDENTE' LIMIT 1");
                 var existente = consultar.executeQuery()) {
                if (existente.next()) throw new FalhaSosDesk("Já existe um atendente. Use um convite individual para adicionar outro.");
            }
            AutenticacaoSosDesk.inserir(c, dados, null, AutenticacaoSosDesk.Perfil.ATENDENTE, relogio.millis());
            return null;
        });
    }

    static List<String> popular(AmbienteSosDesk ambiente) {
        boolean ocupado = ambiente.banco().acessar(false, c -> {
            try (var comando = c.prepareStatement("SELECT EXISTS(SELECT 1 FROM users)"); var r = comando.executeQuery()) {
                return r.next() && r.getBoolean(1);
            }
        });
        if (ocupado) throw new FalhaSosDesk("Use um banco demonstrativo vazio. Os dados existentes foram preservados.");
        var auth = ambiente.autenticacao();
        var chamados = ambiente.chamados();
        var saida = new ArrayList<String>();
        saida.add("Credenciais fictícias desta execução. As senhas aparecem somente aqui:");

        String primeiro = "luna.suporte@empresa.example";
        String segundo = "caio.suporte@empresa.example";
        char[] senha = AutenticacaoSosDesk.gerarCodigo().toCharArray();
        AutenticacaoSosDesk.Sessao agente;
        try {
            criarPrimeiro(ambiente, "Luna Demo", primeiro, senha, senha, Clock.systemUTC());
            agente = auth.entrar(primeiro, senha);
            saida.add("ATENDENTE  " + primeiro + "  " + new String(senha));
        } finally {
            Arrays.fill(senha, '\0');
        }
        senha = AutenticacaoSosDesk.gerarCodigo().toCharArray();
        try {
            auth.cadastrarAtendente("Caio Demo", segundo, senha, senha, auth.gerarConvite(agente, segundo).codigo());
            saida.add("ATENDENTE  " + segundo + "  " + new String(senha));
        } finally {
            Arrays.fill(senha, '\0');
        }

        String[][] casos = {
                {"Ana Demo", "ana.rh", "RH", RegrasDoChamado.HARDWARE, "O monitor fica sem sinal.", "1"},
                {"Bruno Demo", "bruno.financeiro", "Financeiro", RegrasDoChamado.INTERNET, "A internet caiu no setor.", "12"},
                {"Dara Demo", "dara.marketing", "Marketing", RegrasDoChamado.SOFTWARE, "O editor fecha ao abrir um arquivo.", "4"}
        };
        try {
            for (int i = 0; i < casos.length; i++) {
                String[] caso = casos[i];
                String email = caso[1] + "@empresa.example";
                senha = AutenticacaoSosDesk.gerarCodigo().toCharArray();
                long id;
                try {
                    auth.cadastrarFuncionario(caso[0], email, caso[2], senha, senha);
                    var sessao = auth.entrar(email, senha);
                    try {
                        id = chamados.abrir(sessao, new Chamado(caso[3], caso[2], Integer.parseInt(caso[5]), caso[4], null)).id();
                    } finally {
                        auth.sair(sessao);
                    }
                    saida.add("FUNCIONARIO  " + email + "  " + new String(senha));
                } finally {
                    Arrays.fill(senha, '\0');
                }
                if (i >= 1) chamados.assumir(agente, id);
                if (i == 2) chamados.resolver(agente, id, "Atualizei o aplicativo e confirmei a abertura do arquivo.", null);
            }
            return List.copyOf(saida);
        } finally {
            auth.sair(agente);
        }
    }
}
