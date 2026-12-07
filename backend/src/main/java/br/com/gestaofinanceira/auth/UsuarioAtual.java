package br.com.gestaofinanceira.auth;

import br.com.gestaofinanceira.usuario.Usuario;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

/** Dono dos dados da requisicao. O id vem sempre do token, nunca do cliente. */
@RequestScoped
public class UsuarioAtual {

    @Inject
    JsonWebToken jwt;

    public Long id() {
        return Long.valueOf(jwt.getSubject());
    }

    public Usuario referencia() {
        return Usuario.getEntityManager().getReference(Usuario.class, id());
    }
}
