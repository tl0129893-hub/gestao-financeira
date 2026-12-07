package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.auth.UsuarioAtual;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

@Path("/resumo")
@Authenticated
public class ResumoResource {

    public record ResumoResponse(
            BigDecimal receitas, BigDecimal despesas, BigDecimal resultado, BigDecimal saldoTotal) {
    }

    @Inject
    UsuarioAtual usuarioAtual;

    @Inject
    SaldoService saldos;

    @GET
    public ResumoResponse resumo(@QueryParam("mes") String mes) {
        YearMonth periodo = MesParam.ler(mes);
        Long usuarioId = usuarioAtual.id();
        Map<Tipo, BigDecimal> totais = saldos.totaisDoMes(usuarioId, periodo);
        BigDecimal receitas = totais.getOrDefault(Tipo.RECEITA, BigDecimal.ZERO);
        BigDecimal despesas = totais.getOrDefault(Tipo.DESPESA, BigDecimal.ZERO);
        BigDecimal saldoTotal = Conta.<Conta>list("usuario.id", usuarioId).stream()
                .map(conta -> conta.saldoInicial)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(saldos.movimentoPorConta(usuarioId).values().stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        return new ResumoResponse(receitas, despesas, receitas.subtract(despesas), saldoTotal);
    }
}
