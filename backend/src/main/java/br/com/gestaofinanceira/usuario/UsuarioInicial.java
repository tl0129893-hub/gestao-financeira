package br.com.gestaofinanceira.usuario;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Cria o primeiro administrador, quando configurado. */
@ApplicationScoped
public class UsuarioInicial {

    @ConfigProperty(name = "app.usuario-inicial.email")
    Optional<String> email;

    @ConfigProperty(name = "app.usuario-inicial.senha")
    Optional<String> senha;

    @Transactional
    void aoIniciar(@Observes StartupEvent evento) {
        if (email.isEmpty() || senha.isEmpty() || Usuario.buscarPorEmail(email.get()).isPresent()) {
            return;
        }
        Usuario.criar("Administrador", email.get(), senha.get(), Papel.ADMIN);
    }
}
