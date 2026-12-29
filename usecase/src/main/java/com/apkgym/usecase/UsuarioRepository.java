package com.apkgym.usecase;

import com.apkgym.domain.Usuario;
import java.util.Optional;

public interface UsuarioRepository {
    Optional<Usuario> usuario();

    void guardar(Usuario usuario);
}
