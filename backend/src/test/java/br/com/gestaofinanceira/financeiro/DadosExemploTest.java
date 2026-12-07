package br.com.gestaofinanceira.financeiro;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.com.gestaofinanceira.usuario.Papel;
import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

@QuarkusTest
class DadosExemploTest {

    @Inject
    DadosExemplo exemplos;

    @Test
    @TestTransaction
    void noPrimeiroDiaDoMesNaoCriaLancamentosFuturos() {
        Usuario usuario = Usuario.criar("Exemplo", "exemplo@example.com", "segredo123", Papel.USUARIO);
        LocalDate hoje = LocalDate.of(2026, 3, 1);

        exemplos.criar(usuario, hoje);

        assertEquals(3, Conta.count("usuario", usuario));
        assertEquals(25, Lancamento.count("usuario", usuario));
        assertEquals(0, Lancamento.count("usuario = ?1 and data > ?2", usuario, hoje));
        assertEquals(3, Transferencia.count("usuario = ?1 and data <= ?2", usuario, hoje));
        assertEquals(7, Lancamento.count("usuario = ?1 and data = ?2", usuario, hoje));
    }
}
