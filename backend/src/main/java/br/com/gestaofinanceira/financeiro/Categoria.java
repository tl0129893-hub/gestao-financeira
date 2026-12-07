package br.com.gestaofinanceira.financeiro;

import br.com.gestaofinanceira.comum.Erros;
import br.com.gestaofinanceira.usuario.Usuario;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Optional;

@Entity
@Table(name = "categoria", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "tipo", "nome"}))
public class Categoria extends PanacheEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    public Usuario usuario;

    @Column(nullable = false, length = 60)
    public String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Tipo tipo;

    public static Optional<Categoria> doUsuario(Long id, Long usuarioId) {
        return find("id = ?1 and usuario.id = ?2", id, usuarioId).firstResultOptional();
    }

    static Categoria exigir(Long id, Long usuarioId) {
        return doUsuario(id, usuarioId).orElseThrow(Erros::naoEncontrado);
    }
}
