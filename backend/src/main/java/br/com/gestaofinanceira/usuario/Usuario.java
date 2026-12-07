package br.com.gestaofinanceira.usuario;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Optional;

@Entity
@Table(name = "usuario")
public class Usuario extends PanacheEntity {

    @Column(nullable = false)
    public String nome;

    /** Sempre em minusculas; use {@link #criar} e {@link #buscarPorEmail}. */
    @Column(nullable = false, unique = true)
    public String email;

    @Column(name = "senha_hash", nullable = false)
    public String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Papel papel;

    /** Senha definida pelo administrador, que a pessoa deve trocar no primeiro acesso. */
    @Column(name = "senha_provisoria", nullable = false)
    public boolean senhaProvisoria;

    public static Usuario criar(String nome, String email, String senha, Papel papel) {
        Usuario usuario = new Usuario();
        usuario.nome = nome;
        usuario.email = normalizar(email);
        usuario.definirSenha(senha, false);
        usuario.papel = papel;
        usuario.persist();
        return usuario;
    }

    public void definirSenha(String senha, boolean provisoria) {
        senhaHash = BcryptUtil.bcryptHash(senha);
        senhaProvisoria = provisoria;
    }

    public static Optional<Usuario> buscarPorEmail(String email) {
        return find("email", normalizar(email)).firstResultOptional();
    }

    private static String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
