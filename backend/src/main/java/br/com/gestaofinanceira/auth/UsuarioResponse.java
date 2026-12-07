package br.com.gestaofinanceira.auth;

import br.com.gestaofinanceira.usuario.Papel;
import br.com.gestaofinanceira.usuario.Usuario;

public record UsuarioResponse(Long id, String nome, String email, Papel papel, boolean senhaProvisoria) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.id, usuario.nome, usuario.email, usuario.papel, usuario.senhaProvisoria);
    }
}
