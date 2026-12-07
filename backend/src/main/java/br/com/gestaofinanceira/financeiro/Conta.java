package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.comum.Erros;
import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.Optional;

@Entity
@Table(name = "conta", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "nome"}))
public class Conta extends PanacheEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    public Usuario usuario;

    @Column(nullable = false, length = 60)
    public String nome;

    @Column(name = "saldo_inicial", nullable = false, precision = 15, scale = 2)
    public BigDecimal saldoInicial;

    public static Optional<Conta> doUsuario(Long id, Long usuarioId) {
        return find("id = ?1 and usuario.id = ?2", id, usuarioId).firstResultOptional();
    }

    static Conta exigir(Long id, Long usuarioId) {
        return doUsuario(id, usuarioId).orElseThrow(Erros::naoEncontrado);
    }
}
