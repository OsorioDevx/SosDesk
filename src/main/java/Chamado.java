import java.util.List;

record Chamado(String categoria, String setor, int funcionariosAfetados, String descricao, AnexoImagem anexo) {
    static final int LIMITE_DESCRICAO = 500;
    static final List<String> SETORES = List.of("RH", "Financeiro", "Administrativo", "Marketing", "Diretoria", "Comercial");

    Chamado {
        if (setor != null && !SETORES.contains(setor)) {
            throw new IllegalArgumentException("Selecione um setor da lista.");
        }
        if (contarCaracteres(descricao) > LIMITE_DESCRICAO
                || descricao.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))) {
            throw new IllegalArgumentException("Informe uma descrição entre 1 e 500 caracteres.");
        }
        if (!RegrasDoChamado.quantidadeValida(funcionariosAfetados)) {
            throw new IllegalArgumentException("Digite um número inteiro maior que zero.");
        }
    }

    static int contarCaracteres(String texto) {
        return texto.codePointCount(0, texto.length());
    }

    String prioridade() {
        return RegrasDoChamado.classificarPrioridade(funcionariosAfetados);
    }
}
