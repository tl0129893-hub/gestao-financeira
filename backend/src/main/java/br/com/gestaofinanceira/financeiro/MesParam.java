package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.comum.Erros;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

final class MesParam {

    private MesParam() {
    }

    static YearMonth ler(String mes) {
        try {
            return YearMonth.parse(mes == null ? "" : mes);
        } catch (DateTimeParseException e) {
            throw Erros.invalido("Informe o mês no formato AAAA-MM.");
        }
    }
}
