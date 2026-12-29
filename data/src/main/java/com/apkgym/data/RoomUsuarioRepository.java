package com.apkgym.data;

import com.apkgym.domain.Altura;
import com.apkgym.domain.Usuario;
import com.apkgym.usecase.UsuarioRepository;
import java.util.Optional;

/** Guarda el usuario en SQLite. Se debe llamar fuera del hilo principal. */
final class RoomUsuarioRepository implements UsuarioRepository {
    private final UsuarioDao dao;

    RoomUsuarioRepository(GymDatabase base) { this.dao = base.usuarioDao(); }

    @Override public Optional<Usuario> usuario() {
        return Optional.ofNullable(dao.usuario())
                .map(f -> new Usuario(f.nombre, f.apellido, f.correo, f.pais, Optional.ofNullable(f.alturaMetros).map(Altura::new)));
    }

    @Override public void guardar(Usuario u) {
        UsuarioFila f = new UsuarioFila();
        f.nombre = u.nombre();
        f.apellido = u.apellido();
        f.correo = u.correo();
        f.pais = u.pais();
        f.alturaMetros = u.altura().map(Altura::metros).orElse(null);
        dao.guardar(f);
    }
}
