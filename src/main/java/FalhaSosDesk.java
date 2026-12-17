final class FalhaSosDesk extends RuntimeException {
    FalhaSosDesk(String mensagem) {
        super(mensagem);
    }

    FalhaSosDesk(String mensagem, Exception causa) {
        super(mensagem, causa);
    }
}
