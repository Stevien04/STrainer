package com.apkgym.usecase;

import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Semana;
import com.apkgym.domain.Sesion;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/** Casos de uso del entrenamiento: las respuestas iniciales y las rutinas que arma la persona. */
public final class Entrenamiento {
    private final EntrenoRepository repositorio;
    private final Clock reloj;

    public Entrenamiento(EntrenoRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /** Vacío mientras la persona no haya respondido las preguntas iniciales. */
    public Optional<ResumenEntreno> resumen() {
        return repositorio.perfil().map(perfil -> {
            var rutinas = repositorio.rutinas();
            LocalDate hoy = LocalDate.now(reloj);
            var sesiones = repositorio.sesiones(hoy, hoy);
            return new ResumenEntreno(perfil, rutinas, Semana.de(hoy, rutinas), Semana.siguiente(hoy, rutinas),
                    sesiones.stream().findFirst());
        });
    }

    public void guardarPerfil(PerfilEntreno perfil) { repositorio.guardar(perfil); }

    /** Devuelve los errores; vacío si se guardó. Un día de la semana solo puede tener una rutina. */
    public Set<ErrorEntreno> guardarRutina(Rutina rutina) {
        Set<ErrorEntreno> errores = EnumSet.noneOf(ErrorEntreno.class);
        if (!Rutina.nombreValido(rutina.nombre())) errores.add(ErrorEntreno.NOMBRE_INVALIDO);
        if (rutina.ejercicios().isEmpty()) errores.add(ErrorEntreno.SIN_EJERCICIOS);
        if (!diasOcupados(rutina).isEmpty()) errores.add(ErrorEntreno.DIA_OCUPADO);
        if (errores.isEmpty()) repositorio.guardar(rutina);
        return errores;
    }

    /** Los días que la rutina comparte con otra ya guardada. */
    public Set<DayOfWeek> diasOcupados(Rutina rutina) {
        Set<DayOfWeek> ocupados = EnumSet.noneOf(DayOfWeek.class);
        for (Rutina otra : repositorio.rutinas()) {
            if (otra.id() == rutina.id()) continue;
            for (DayOfWeek d : rutina.dias()) if (otra.dias().contains(d)) ocupados.add(d);
        }
        return ocupados;
    }

    public void borrarRutina(long id) { repositorio.borrarRutina(id); }

    /** Marca hecha la rutina de hoy con lo que suele demorar. Falso si hoy no toca ninguna. */
    public boolean marcarHecho() { return resumen().map(r -> marcarHecho(r.minutosHoy())).orElse(false); }

    /** Marca hecha la rutina de hoy con lo que demoró de verdad. Falso si hoy no toca ninguna. */
    public boolean marcarHecho(int minutos) {
        LocalDate hoy = LocalDate.now(reloj);
        Optional<Rutina> rutina = Semana.de(hoy, repositorio.rutinas());
        if (rutina.isEmpty() || repositorio.perfil().isEmpty() || !Sesion.minutosValidos(minutos)) return false;
        repositorio.guardar(new Sesion(hoy, rutina.get().nombre(), minutos));
        return true;
    }

    public void desmarcarHecho() { repositorio.borrarSesion(LocalDate.now(reloj)); }
}
