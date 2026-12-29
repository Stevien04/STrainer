package com.apkgym.usecase;

import com.apkgym.domain.Altura;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Usuario;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Los datos de la persona. La estatura es la misma de Mi peso, y el sexo y la edad, los del cálculo de calorías:
 * cambiarlos aquí los cambia allá.
 */
public final class DatosUsuario {
    /** La estatura puede existir sin usuario, si ya se escribió en Mi peso. */
    public record Datos(Optional<Usuario> usuario, Optional<Altura> altura, Optional<PerfilNutricion> nutricion) { }

    private final UsuarioRepository repositorio;
    private final PesoRepository peso;
    private final NutricionRepository nutricion;

    public DatosUsuario(UsuarioRepository repositorio, PesoRepository peso, NutricionRepository nutricion) {
        this.repositorio = repositorio;
        this.peso = peso;
        this.nutricion = nutricion;
    }

    public Datos ver() {
        Optional<Usuario> usuario = repositorio.usuario();
        return new Datos(usuario, peso.perfil().map(Perfil::altura).or(() -> usuario.flatMap(Usuario::altura)), nutricion.perfil());
    }

    /**
     * @param metros vacío si no la escribió; solo se admite si Mi peso todavía no la tiene
     * @param sexo y edad van juntos: los dos o ninguno, y ninguno solo si todavía no se usan para las calorías
     * @return los errores; vacío si se guardó
     */
    public Set<ErrorUsuario> guardar(String nombre, String apellido, String correo, String pais, Optional<Double> metros,
                                     Optional<PerfilNutricion.Sexo> sexo, Optional<Integer> edad) {
        Set<ErrorUsuario> errores = EnumSet.noneOf(ErrorUsuario.class);
        Optional<Perfil> perfil = peso.perfil();
        if (!Usuario.nombreValido(nombre)) errores.add(ErrorUsuario.NOMBRE_INVALIDO);
        if (!Usuario.correoValido(correo)) errores.add(ErrorUsuario.CORREO_INVALIDO);
        if (!Usuario.paisValido(pais)) errores.add(ErrorUsuario.PAIS_DESCONOCIDO);
        if (metros.isPresent() ? !Altura.esValida(metros.get()) : perfil.isPresent()) errores.add(ErrorUsuario.ALTURA_INVALIDA);
        Optional<PerfilNutricion> anterior = nutricion.perfil();
        boolean conEdad = anterior.isPresent() || sexo.isPresent() || edad.isPresent();
        if (conEdad && sexo.isEmpty()) errores.add(ErrorUsuario.SEXO_FALTA);
        if (conEdad && !PerfilNutricion.edadValida(edad.orElse(-1))) errores.add(ErrorUsuario.EDAD_INVALIDA);
        if (!errores.isEmpty()) return errores;

        Optional<Altura> altura = metros.map(Altura::new);
        boolean cambia = perfil.isPresent() && !perfil.get().altura().equals(altura.get());
        Perfil nuevo = cambia ? new Perfil(altura.get(), perfil.get().metaKg()) : null;
        if (cambia && !encaja(nuevo)) {
            errores.add(ErrorUsuario.ALTURA_NO_ENCAJA);
            return errores;
        }
        repositorio.guardar(new Usuario(nombre, apellido, correo, pais, altura));
        if (cambia) peso.guardar(nuevo);
        if (conEdad) nutricion.guardar(new PerfilNutricion(sexo.get(), edad.get(),
                anterior.map(PerfilNutricion::kcalPropias).orElse(OptionalInt.empty())));
        return errores;
    }

    /** Las mismas reglas que Mi peso: ni el peso ni la meta pueden quedar fuera de lugar. */
    private boolean encaja(Perfil perfil) {
        List<RegistroPeso> registros = peso.registros();
        if (registros.isEmpty()) return true;
        double kg = registros.get(registros.size() - 1).kg();
        Set<ErrorPeso> errores = EnumSet.noneOf(ErrorPeso.class);
        ValidarPeso.conAltura(kg, perfil.altura(), errores);
        return errores.isEmpty() && !perfil.metaDemasiadoBaja(kg) && !perfil.metaDemasiadoAlta(kg);
    }
}
