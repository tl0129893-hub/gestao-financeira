package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.auth.UsuarioAtual;
import br.com.gestaofinanceira.comum.Erros;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/contas")
@Authenticated
public class ContaResource {

    private static final String DUPLICADA = "Você já tem uma conta com esse nome.";

    public record ContaRequest(
            @NotBlank @Size(max = 60) String nome,
            @NotNull @Digits(integer = 11, fraction = 2) BigDecimal saldoInicial) {
    }

    public record ContaResponse(Long id, String nome, BigDecimal saldoInicial, BigDecimal saldo) {
    }

    @Inject
    UsuarioAtual usuarioAtual;

    @Inject
    SaldoService saldos;

    @GET
    public List<ContaResponse> listar() {
        Map<Long, BigDecimal> movimentos = saldos.movimentoPorConta(usuarioAtual.id());
        return Conta.<Conta>list("usuario.id = ?1 order by lower(nome), id", usuarioAtual.id()).stream()
                .map(conta -> resposta(conta, movimentos))
                .toList();
    }

    @POST
    @Transactional
    @ResponseStatus(201)
    public ContaResponse criar(@NotNull @Valid ContaRequest dados) {
        Conta conta = new Conta();
        conta.usuario = usuarioAtual.referencia();
        preencher(conta, dados);
        conta.persist();
        Erros.gravar(DUPLICADA);
        return resposta(conta, Map.of());
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public ContaResponse atualizar(Long id, @NotNull @Valid ContaRequest dados) {
        Conta conta = Conta.exigir(id, usuarioAtual.id());
        preencher(conta, dados);
        Erros.gravar(DUPLICADA);
        return resposta(conta, saldos.movimentoPorConta(usuarioAtual.id()));
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(Long id) {
        Conta.exigir(id, usuarioAtual.id()).delete();
        Erros.gravar("Esta conta tem lançamentos ou transferências e não pode ser excluída.");
    }

    private static void preencher(Conta conta, ContaRequest dados) {
        conta.nome = dados.nome().strip();
        conta.saldoInicial = dados.saldoInicial().setScale(2);
    }

    private static ContaResponse resposta(Conta conta, Map<Long, BigDecimal> movimentos) {
        BigDecimal saldo = conta.saldoInicial.add(movimentos.getOrDefault(conta.id, BigDecimal.ZERO));
        return new ContaResponse(conta.id, conta.nome, conta.saldoInicial, saldo);
    }
}
