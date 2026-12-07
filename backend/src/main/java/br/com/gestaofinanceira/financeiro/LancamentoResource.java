package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.auth.UsuarioAtual;
import br.com.gestaofinanceira.comum.Erros;
import io.quarkus.panache.common.Parameters;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/lancamentos")
@Authenticated
public class LancamentoResource {

    public record LancamentoRequest(
            @NotBlank @Size(max = 120) String descricao,
            @NotNull @Positive @Digits(integer = 11, fraction = 2) BigDecimal valor,
            @NotNull LocalDate data,
            @NotNull Long contaId,
            @NotNull Long categoriaId) {
    }

    public record LancamentoResponse(
            Long id, String descricao, BigDecimal valor, LocalDate data, Tipo tipo,
            Long contaId, String contaNome, Long categoriaId, String categoriaNome) {

        static LancamentoResponse de(Lancamento l) {
            return new LancamentoResponse(l.id, l.descricao, l.valor, l.data, l.categoria.tipo,
                    l.conta.id, l.conta.nome, l.categoria.id, l.categoria.nome);
        }
    }

    @Inject
    UsuarioAtual usuarioAtual;

    /** Lancamentos do mes; conta e categoria sao filtros opcionais e combinaveis. */
    @GET
    public List<LancamentoResponse> listar(
            @QueryParam("mes") String mes,
            @QueryParam("contaId") Long contaId,
            @QueryParam("categoriaId") Long categoriaId) {
        YearMonth periodo = MesParam.ler(mes);
        StringBuilder consulta = new StringBuilder("""
                from Lancamento l join fetch l.conta join fetch l.categoria
                where l.usuario.id = :usuario and l.data between :inicio and :fim
                """);
        Parameters parametros = Parameters.with("usuario", usuarioAtual.id())
                .and("inicio", periodo.atDay(1))
                .and("fim", periodo.atEndOfMonth());
        if (contaId != null) {
            consulta.append(" and l.conta.id = :conta");
            parametros.and("conta", contaId);
        }
        if (categoriaId != null) {
            consulta.append(" and l.categoria.id = :categoria");
            parametros.and("categoria", categoriaId);
        }
        consulta.append(" order by l.data desc, l.id desc");
        return Lancamento.<Lancamento>list(consulta.toString(), parametros).stream()
                .map(LancamentoResponse::de)
                .toList();
    }

    @POST
    @Transactional
    @ResponseStatus(201)
    public LancamentoResponse criar(@NotNull @Valid LancamentoRequest dados) {
        Lancamento lancamento = new Lancamento();
        lancamento.usuario = usuarioAtual.referencia();
        preencher(lancamento, dados);
        lancamento.persist();
        return LancamentoResponse.de(lancamento);
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public LancamentoResponse atualizar(Long id, @NotNull @Valid LancamentoRequest dados) {
        Lancamento lancamento = Lancamento.exigir(id, usuarioAtual.id());
        preencher(lancamento, dados);
        return LancamentoResponse.de(lancamento);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(Long id) {
        Lancamento.exigir(id, usuarioAtual.id()).delete();
    }

    private void preencher(Lancamento lancamento, LancamentoRequest dados) {
        if (dados.data().getYear() < 1900 || dados.data().getYear() > 2999) {
            throw Erros.invalido("Informe uma data válida.");
        }
        // A conta e a categoria tambem precisam pertencer ao usuario.
        Conta conta = Conta.doUsuario(dados.contaId(), usuarioAtual.id())
                .orElseThrow(() -> Erros.invalido("Conta não encontrada."));
        Categoria categoria = Categoria.doUsuario(dados.categoriaId(), usuarioAtual.id())
                .orElseThrow(() -> Erros.invalido("Categoria não encontrada."));
        lancamento.conta = conta;
        lancamento.categoria = categoria;
        lancamento.descricao = dados.descricao().strip();
        lancamento.valor = dados.valor().setScale(2);
        lancamento.data = dados.data();
    }
}
