final class RegrasDoChamado {
    static final String HARDWARE = "Hardware";
    static final String SOFTWARE = "Software";
    static final String INTERNET = "Internet";
    static final String ACESSO_E_PERMISSOES = "Acesso e permissões";
    static final String STATUS_INICIAL = "Aguardando atendimento";
    private static final int LIMIAR_DE_URGENCIA = 10;

    private RegrasDoChamado() {
    }

    static boolean quantidadeValida(int quantidade) {
        return quantidade > 0;
    }

    static String classificarPrioridade(int quantidade) {
        return quantidade >= LIMIAR_DE_URGENCIA ? "URGENTE" : "NORMAL";
    }
}
