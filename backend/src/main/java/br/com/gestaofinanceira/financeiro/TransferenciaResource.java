package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.auth.UsuarioAtual;
import br.com.gestaofinanceira.comum.Erros;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/transferencias")
@Authenticated
public class TransferenciaResource {

    public record TransferenciaRequest(
            @NotNull Long origemId,
            @NotNull Long destinoId,
            @NotNull @Positive @Digits(integer = 11, fraction = 2) BigDecimal valor,
            @NotNull LocalDate data) {
    }

    public record TransferenciaResponse(
            Long id, Long origemId, String origemNome, Long destinoId, String destinoNome,
            BigDecimal valor, LocalDate data) {

        static TransferenciaResponse de(Transferencia t) {
            return new TransferenciaResponse(
                    t.id, t.origem.id, t.origem.nome, t.destino.id, t.destino.nome, t.valor, t.data);
        }
    }

    @Inject
    UsuarioAtual usuarioAtual;

    @GET
    public List<TransferenciaResponse> listar(@QueryParam("mes") String mes) {
        YearMonth periodo = MesParam.ler(mes);
        return Transferencia.<Transferencia>list("""
                from Transferencia t join fetch t.origem join fetch t.destino
                where t.usuario.id = ?1 and t.data between ?2 and ?3
                order by t.data desc, t.id desc
                """, usuarioAtual.id(), periodo.atDay(1), periodo.atEndOfMonth()).stream()
                .map(TransferenciaResponse::de)
                .toList();
    }

    /** Transacao atomica: qualquer erro desfaz tudo e nenhum saldo muda. */
    @POST
    @Transactional
    @ResponseStatus(201)
    public TransferenciaResponse criar(@NotNull @Valid TransferenciaRequest dados) {
        if (dados.origemId().equals(dados.destinoId())) {
            throw Erros.invalido("Escolha contas diferentes para a origem e o destino.");
        }
        if (dados.data().getYear() < 1900 || dados.data().getYear() > 2999) {
            throw Erros.invalido("Informe uma data válida.");
        }
        // As duas contas precisam pertencer ao usuario do token.
        Transferencia transferencia = new Transferencia();
        transferencia.usuario = usuarioAtual.referencia();
        transferencia.origem = conta(dados.origemId(), "Conta de origem não encontrada.");
        transferencia.destino = conta(dados.destinoId(), "Conta de destino não encontrada.");
        transferencia.valor = dados.valor().setScale(2);
        transferencia.data = dados.data();
        transferencia.persist();
        return TransferenciaResponse.de(transferencia);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(Long id) {
        Transferencia.exigir(id, usuarioAtual.id()).delete();
    }

    private Conta conta(Long id, String mensagem) {
        return Conta.doUsuario(id, usuarioAtual.id()).orElseThrow(() -> Erros.invalido(mensagem));
    }
}
