package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.auth.UsuarioAtual;
import br.com.gestaofinanceira.comum.Erros;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import java.util.List;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/categorias")
@Authenticated
public class CategoriaResource {

    private static final String DUPLICADA = "Você já tem uma categoria desse tipo com esse nome.";

    public record CategoriaRequest(@NotBlank @Size(max = 60) String nome, @NotNull Tipo tipo) {
    }

    public record CategoriaResponse(Long id, String nome, Tipo tipo) {

        static CategoriaResponse de(Categoria categoria) {
            return new CategoriaResponse(categoria.id, categoria.nome, categoria.tipo);
        }
    }

    @Inject
    UsuarioAtual usuarioAtual;

    @GET
    public List<CategoriaResponse> listar() {
        return Categoria.<Categoria>list("usuario.id = ?1 order by lower(nome), id", usuarioAtual.id()).stream()
                .map(CategoriaResponse::de)
                .toList();
    }

    @POST
    @Transactional
    @ResponseStatus(201)
    public CategoriaResponse criar(@NotNull @Valid CategoriaRequest dados) {
        Categoria categoria = new Categoria();
        categoria.usuario = usuarioAtual.referencia();
        categoria.nome = dados.nome().strip();
        categoria.tipo = dados.tipo();
        categoria.persist();
        Erros.gravar(DUPLICADA);
        return CategoriaResponse.de(categoria);
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public CategoriaResponse atualizar(Long id, @NotNull @Valid CategoriaRequest dados) {
        Categoria categoria = Categoria.exigir(id, usuarioAtual.id());
        // Trocar o tipo inverteria o sinal de todo o historico da categoria.
        if (categoria.tipo != dados.tipo() && Lancamento.count("categoria.id", id) > 0) {
            throw Erros.conflito("Esta categoria tem lançamentos, por isso o tipo não pode mudar.");
        }
        categoria.nome = dados.nome().strip();
        categoria.tipo = dados.tipo();
        Erros.gravar(DUPLICADA);
        return CategoriaResponse.de(categoria);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(Long id) {
        Categoria.exigir(id, usuarioAtual.id()).delete();
        Erros.gravar("Esta categoria tem lançamentos e não pode ser excluída.");
    }
}
