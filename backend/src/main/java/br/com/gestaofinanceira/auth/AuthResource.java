package br.com.gestaofinanceira.auth;

import br.com.gestaofinanceira.comum.Erros;
import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.security.Authenticated;
import io.smallrye.jwt.build.Jwt;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    /** Comparado quando o e-mail nao existe, para o tempo de resposta nao revelar quem tem conta. */
    private static final String HASH_FICTICIO = BcryptUtil.bcryptHash("senha-ficticia");

    @ConfigProperty(name = "mp.jwt.token.cookie")
    String nomeCookie;

    @ConfigProperty(name = "smallrye.jwt.new-token.lifespan")
    int duracaoSegundos;

    @ConfigProperty(name = "app.auth.cookie-secure")
    boolean cookieSecure;

    @Inject
    JsonWebToken jwt;

    @POST
    @Path("/login")
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    public Response login(@NotNull @Valid LoginRequest dados) {
        Usuario usuario = Usuario.buscarPorEmail(dados.email()).orElse(null);
        String hash = usuario == null ? HASH_FICTICIO : usuario.senhaHash;
        boolean senhaCorreta = BcryptUtil.matches(dados.senha(), hash);
        if (usuario == null || !senhaCorreta) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }

        String token = Jwt.subject(usuario.id.toString())
                .upn(usuario.email)
                .groups(usuario.papel.name())
                .sign();
        return Response.ok(UsuarioResponse.de(usuario)).cookie(cookie(token, duracaoSegundos)).build();
    }

    @POST
    @Path("/logout")
    @PermitAll
    public Response logout() {
        return Response.noContent().cookie(cookie("", 0)).build();
    }

    @GET
    @Path("/me")
    @Authenticated
    public Response usuarioAtual() {
        Usuario usuario = Usuario.findById(Long.valueOf(jwt.getSubject()));
        if (usuario == null) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        return Response.ok(UsuarioResponse.de(usuario)).build();
    }

    @PUT
    @Path("/senha")
    @Authenticated
    @Transactional
    @Consumes(MediaType.APPLICATION_JSON)
    public Response trocarSenha(@NotNull @Valid TrocaSenhaRequest dados) {
        Usuario usuario = Usuario.findById(Long.valueOf(jwt.getSubject()));
        if (usuario == null) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        if (!BcryptUtil.matches(dados.senhaAtual(), usuario.senhaHash)) {
            throw Erros.invalido("A senha atual está incorreta.");
        }
        if (dados.novaSenha().equals(dados.senhaAtual())) {
            throw Erros.invalido("A nova senha precisa ser diferente da atual.");
        }
        usuario.definirSenha(dados.novaSenha(), false);
        return Response.ok(UsuarioResponse.de(usuario)).build();
    }

    private NewCookie cookie(String valor, int maxAge) {
        return new NewCookie.Builder(nomeCookie)
                .value(valor)
                .path("/api")
                .maxAge(maxAge)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(NewCookie.SameSite.STRICT)
                .build();
    }
}
