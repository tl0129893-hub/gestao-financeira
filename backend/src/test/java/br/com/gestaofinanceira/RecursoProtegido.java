package br.com.gestaofinanceira;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.jwt.JsonWebToken;

/** Endpoint que existe apenas nos testes, para validar a configuracao de seguranca. */
@Path("/teste/protegido")
@Authenticated
public class RecursoProtegido {

    @Inject
    JsonWebToken jwt;

    @GET
    public String usuario() {
        return jwt.getName();
    }
}
