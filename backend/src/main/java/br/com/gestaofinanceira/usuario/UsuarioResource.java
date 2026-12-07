package br.com.gestaofinanceira.usuario;

import br.com.gestaofinanceira.auth.UsuarioAtual;
import br.com.gestaofinanceira.auth.UsuarioResponse;
import br.com.gestaofinanceira.comum.Erros;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import java.util.List;
import org.jboss.resteasy.reactive.ResponseStatus;

/** Gestao de usuarios, restrita a administradores. */
@Path("/usuarios")
@RolesAllowed("ADMIN")
public class UsuarioResource {

    public record NovoUsuarioRequest(
            @NotBlank @Size(max = 100) String nome,
            @NotBlank @Email @Size(max = 255) String email,
            @NotNull Papel papel,
            @NotBlank @Size(min = 8, max = 72) String senha) {

        /** Evita que a senha apareca em logs. */
        @Override
        public String toString() {
            return "NovoUsuarioRequest[email=" + email + "]";
        }
    }

    public record SenhaProvisoriaRequest(@NotBlank @Size(min = 8, max = 72) String senha) {

        @Override
        public String toString() {
            return "SenhaProvisoriaRequest[]";
        }
    }

    @Inject
    UsuarioAtual usuarioAtual;

    @GET
    public List<UsuarioResponse> listar() {
        return Usuario.<Usuario>list("order by lower(nome), id").stream().map(UsuarioResponse::de).toList();
    }

    @POST
    @Transactional
    @ResponseStatus(201)
    public UsuarioResponse criar(@NotNull @Valid NovoUsuarioRequest dados) {
        Usuario usuario = Usuario.criar(dados.nome().strip(), dados.email(), dados.senha(), dados.papel());
        usuario.senhaProvisoria = true;
        Erros.gravar("Já existe um usuário com esse e-mail.");
        return UsuarioResponse.de(usuario);
    }

    @PUT
    @Path("/{id}/senha")
    @Transactional
    public void redefinirSenha(Long id, @NotNull @Valid SenhaProvisoriaRequest dados) {
        // A propria senha so muda informando a atual, em /auth/senha.
        if (id.equals(usuarioAtual.id())) {
            throw Erros.invalido("Para trocar a sua própria senha, use a página Minha senha.");
        }
        Usuario usuario = Usuario.<Usuario>findByIdOptional(id).orElseThrow(Erros::naoEncontrado);
        usuario.definirSenha(dados.senha(), true);
    }
}
