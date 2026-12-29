package com.apkgym.usecase;

import static org.junit.Assert.*;

import com.apkgym.domain.Altura;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Usuario;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.junit.Test;

public class DatosUsuarioTest {
    private static final Optional<PerfilNutricion.Sexo> NADIE = Optional.empty();
    private static final Optional<Integer> SIN_EDAD = Optional.empty();
    private Usuario guardado;
    private final PesoEnMemoria peso = new PesoEnMemoria();
    private final NutricionCasosTest.NutricionEnMemoria comida = new NutricionCasosTest.NutricionEnMemoria();
    private final DatosUsuario casos = new DatosUsuario(new UsuarioRepository() {
        @Override public Optional<Usuario> usuario() { return Optional.ofNullable(guardado); }
        @Override public void guardar(Usuario u) { guardado = u; }
    }, peso, comida);

    @Test public void soloElNombreEsObligatorio() {
        assertEquals(EnumSet.of(ErrorUsuario.NOMBRE_INVALIDO, ErrorUsuario.CORREO_INVALIDO, ErrorUsuario.PAIS_DESCONOCIDO, ErrorUsuario.ALTURA_INVALIDA),
                casos.guardar("  ", "", "ana@correo", "Narnia", Optional.of(9.0), NADIE, SIN_EDAD));
        assertNull(guardado);
        assertTrue(casos.guardar(" Ana  María ", "", "", "", Optional.empty(), NADIE, SIN_EDAD).isEmpty());
        assertEquals("Ana María", guardado.nombreCompleto());
        assertEquals("A", guardado.iniciales());
    }

    @Test public void edadYSexoSonLosDeLasCalorias() {
        Optional<PerfilNutricion.Sexo> mujer = Optional.of(PerfilNutricion.Sexo.MUJER);
        assertEquals(Set.of(ErrorUsuario.SEXO_FALTA), casos.guardar("Ana", "", "", "", Optional.empty(), NADIE, Optional.of(28)));
        assertEquals(Set.of(ErrorUsuario.EDAD_INVALIDA), casos.guardar("Ana", "", "", "", Optional.empty(), mujer, Optional.of(5)));
        comida.guardar(new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 27, java.util.OptionalInt.of(1900)));
        assertTrue(casos.guardar("Ana", "", "", "", Optional.empty(), mujer, Optional.of(28)).isEmpty());
        assertEquals("conserva sus calorías", new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 28, java.util.OptionalInt.of(1900)), casos.ver().nutricion().get());
    }

    @Test public void laEstaturaEsLaMismaDeMiPeso() {
        peso.guardar(new Perfil(new Altura(1.7), 70), new RegistroPeso(LocalDate.of(2026, 12, 21), 86.1));
        assertEquals(1.7, casos.ver().altura().get().metros(), 0);
        assertTrue(casos.guardar("Ana", "Pérez", "ana@correo.com", "PE", Optional.of(1.72), NADIE, SIN_EDAD).isEmpty());
        assertEquals("PE", guardado.pais());
        assertEquals(1.72, peso.perfil().get().altura().metros(), 0);
        assertEquals("la meta no cambia", 70, peso.perfil().get().metaKg(), 0);
        assertEquals(Set.of(ErrorUsuario.ALTURA_INVALIDA), casos.guardar("Ana", "", "", "", Optional.empty(), NADIE, SIN_EDAD));
        assertEquals("70 kg sería demasiado poco", Set.of(ErrorUsuario.ALTURA_NO_ENCAJA), casos.guardar("Ana", "", "", "", Optional.of(2.1), NADIE, SIN_EDAD));
        assertEquals("no guarda a medias", "Pérez", guardado.apellido());
    }
}
