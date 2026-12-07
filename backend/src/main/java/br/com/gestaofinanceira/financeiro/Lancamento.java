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

/** O valor e sempre positivo; a categoria define se e receita ou despesa. */
@Entity
@Table(name = "lancamento", indexes = @Index(columnList = "usuario_id, data"))
public class Lancamento extends PanacheEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    public Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    public Conta conta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    public Categoria categoria;

    @Column(nullable = false, length = 120)
    public String descricao;

    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal valor;

    @Column(nullable = false)
    public LocalDate data;

    static Lancamento exigir(Long id, Long usuarioId) {
        return Lancamento.<Lancamento>find("id = ?1 and usuario.id = ?2", id, usuarioId)
                .firstResultOptional()
                .orElseThrow(Erros::naoEncontrado);
    }
}
