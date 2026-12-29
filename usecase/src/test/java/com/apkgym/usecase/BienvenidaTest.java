package com.apkgym.usecase;

import static org.junit.Assert.*;

import com.apkgym.domain.Altura;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.Usuario;
import java.util.Optional;
import org.junit.Test;

public class BienvenidaTest {
    private Usuario guardado;
    private final PesoEnMemoria peso = new PesoEnMemoria();
    private final Bienvenida caso = new Bienvenida(new UsuarioRepository() {
        @Override public Optional<Usuario> usuario() { return Optional.ofNullable(guardado); }
        @Override public void guardar(Usuario u) { guardado = u; }
    }, peso, new EntrenamientoTest.EntrenoEnMemoria());

    @Test public void soloParaQuienNoTieneDatos() {
        assertTrue(caso.haceFalta());
        peso.guardar(new Perfil(new Altura(1.7), 70));
        assertFalse(caso.haceFalta());
    }

    @Test public void conNombreYaNoHaceFalta() {
        guardado = new Usuario("Ana", "", "", "", Optional.empty());
        assertFalse(caso.haceFalta());
    }
}
