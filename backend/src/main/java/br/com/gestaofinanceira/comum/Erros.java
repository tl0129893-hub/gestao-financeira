package br.com.gestaofinanceira.comum;

import io.quarkus.hibernate.orm.panache.Panache;
import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.hibernate.exception.ConstraintViolationException;

/** Erros da API com uma mensagem que pode ser exibida ao usuario. */
public final class Erros {

    @RegisterForReflection
    public record Erro(String mensagem) {
    }

    private Erros() {
    }

    public static WebApplicationException invalido(String mensagem) {
        return erro(Response.Status.BAD_REQUEST, mensagem);
    }

    public static WebApplicationException naoEncontrado() {
        return erro(Response.Status.NOT_FOUND, "Registro não encontrado.");
    }

    public static WebApplicationException conflito(String mensagem) {
        return erro(Response.Status.CONFLICT, mensagem);
    }

    /** Envia as alteracoes ao banco e traduz a violacao de unicidade ou de vinculo em 409. */
    public static void gravar(String mensagemConflito) {
        try {
            Panache.getEntityManager().flush();
        } catch (ConstraintViolationException e) {
            throw conflito(mensagemConflito);
        }
    }

    private static WebApplicationException erro(Response.Status status, String mensagem) {
        return new WebApplicationException(Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new Erro(mensagem))
                .build());
    }
}
