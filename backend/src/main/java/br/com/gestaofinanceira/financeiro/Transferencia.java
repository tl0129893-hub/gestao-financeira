package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.comum.Erros;
import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Um unico registro representa a saida da origem e a entrada no destino.
 * Assim, nunca existe uma saida sem a entrada correspondente.
 */
@Entity
@Table(name = "transferencia", indexes = @Index(columnList = "usuario_id, data"))
public class Transferencia extends PanacheEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    public Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "origem_id", nullable = false)
    public Conta origem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destino_id", nullable = false)
    public Conta destino;

    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal valor;

    @Column(nullable = false)
    public LocalDate data;

    static Transferencia exigir(Long id, Long usuarioId) {
        return Transferencia.<Transferencia>find("id = ?1 and usuario.id = ?2", id, usuarioId)
                .firstResultOptional()
                .orElseThrow(Erros::naoEncontrado);
    }
}
