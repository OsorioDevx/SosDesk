import java.nio.file.Path;
import java.nio.file.InvalidPathException;

record AmbienteSosDesk(BancoSosDesk banco, AutenticacaoSosDesk autenticacao, ChamadosSosDesk chamados) {
    static AmbienteSosDesk abrir() {
        String configurado = System.getenv("SOSDESK_DB_PATH");
        Path caminho;
        try {
            caminho = configurado == null || configurado.isBlank()
                    ? Path.of(System.getProperty("user.home"), ".local", "share", "sosdesk", "sosdesk.db")
                    : Path.of(configurado);
        } catch (InvalidPathException e) {
            throw new FalhaSosDesk("Confira o caminho do banco de dados local.", e);
        }
        BancoSosDesk banco = new BancoSosDesk(caminho);
        var autenticacao = new AutenticacaoSosDesk(banco, System.getenv("SOSDESK_EMAIL_DOMAIN"));
        return new AmbienteSosDesk(banco, autenticacao, new ChamadosSosDesk(banco, autenticacao));
    }
}
