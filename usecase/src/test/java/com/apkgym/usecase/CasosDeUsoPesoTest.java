package com.apkgym.usecase;

import static org.junit.Assert.*;

import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Periodo;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.Test;

public class CasosDeUsoPesoTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);
    private final Clock reloj = Clock.fixed(HOY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final PesoRepository repo = new PesoEnMemoria();
    private final GuardarPerfil guardarPerfil = new GuardarPerfil(repo, reloj);
    private final RegistrarPeso registrar = new RegistrarPeso(repo, reloj);
    private final BorrarRegistro borrar = new BorrarRegistro(repo);
    private final VerPeso ver = new VerPeso(repo, reloj);

    @Test public void sinDatosNoHayResumen() {
        assertTrue(ver.resumen().isEmpty());
        assertTrue(ver.progreso(Periodo.DIA).isEmpty());
    }

    @Test public void datosInicialesCreanElPrimerRegistro() {
        assertTrue(guardarPerfil.inicial(87.3, 1.75, 75).isEmpty());
        ResumenPeso r = ver.resumen().orElseThrow();
        assertEquals(87.3, r.actualKg(), 0);
        assertEquals(HOY, r.ultimaFecha());
        assertTrue(r.cambioSemana().isEmpty());
        assertEquals(28.5, r.imc().valor(), 0);
    }

    @Test public void informaTodosLosErroresYNoGuarda() {
        assertEquals(Set.of(ErrorPeso.PESO_INVALIDO, ErrorPeso.ALTURA_INVALIDA, ErrorPeso.META_INVALIDA),
                guardarPerfil.inicial(Double.NaN, 5, 0));
        assertEquals(Set.of(ErrorPeso.META_DEMASIADO_BAJA), guardarPerfil.inicial(87.3, 1.75, 50));
        assertTrue(ver.resumen().isEmpty());
    }

    @Test public void editarElPesoCorrigeElUltimoRegistroEnSuFecha() {
        guardarPerfil.inicial(87.3, 1.75, 75);
        borrarHoyYDejar(HOY.minusDays(3), 88);
        registrar.ejecutar(90, HOY.minusDays(10), false);
        assertTrue(guardarPerfil.actualizar(86.5, 1.75, 75, false).isEmpty());
        ResumenPeso r = ver.resumen().orElseThrow();
        assertEquals(86.5, r.actualKg(), 0);
        assertEquals(HOY.minusDays(3), r.ultimaFecha());
        assertEquals(90, r.inicialKg(), 0);
        assertEquals(2, repo.registros().size());
        assertEquals(Set.of(ErrorPeso.PESO_INVALIDO), guardarPerfil.actualizar(Double.NaN, 1.75, 75, false));
        assertEquals(86.5, ver.resumen().orElseThrow().actualKg(), 0);
    }

    private void borrarHoyYDejar(LocalDate fecha, double kg) {
        registrar.ejecutar(kg, fecha, false);
        borrar.ejecutar(HOY);
    }

    @Test public void actualizarConservaLosRegistros() {
        guardarPerfil.inicial(87.3, 1.75, 75);
        assertTrue(guardarPerfil.actualizar(87.3, 1.8, 80, false).isEmpty());
        assertEquals(80, ver.resumen().orElseThrow().perfil().metaKg(), 0);
        assertEquals(1, repo.registros().size());
        assertEquals(Set.of(ErrorPeso.META_DEMASIADO_BAJA), guardarPerfil.actualizar(87.3, 1.8, 45, false));
    }

    @Test public void registrarCorrigeElMismoDiaYRechazaElFuturo() {
        guardarPerfil.inicial(87.3, 1.75, 75);
        registrar.ejecutar(86.9, HOY, false);
        registrar.ejecutar(88, HOY.minusDays(6), false);
        assertEquals(2, repo.registros().size());
        assertEquals(-1.1, ver.resumen().orElseThrow().cambioSemana().orElseThrow(), 1e-9);
        assertEquals(88, ver.resumen().orElseThrow().inicialKg(), 0);
        assertEquals(Set.of(ErrorPeso.FECHA_FUTURA), registrar.ejecutar(80, HOY.plusDays(1), false));
    }

    @Test public void cambioSemanalIgnoraRegistrosAntiguos() {
        guardarPerfil.inicial(87.3, 1.75, 75);
        registrar.ejecutar(95, HOY.minusDays(30), false);
        assertTrue(ver.resumen().orElseThrow().cambioSemana().isEmpty());
    }

    @Test public void laMetaPorSemanaOMesLaEligeLaPersona() {
        ElegirMetaRitmo elegir = new ElegirMetaRitmo(repo);
        guardarPerfil.inicial(85, 1.75, 75);
        assertTrue(ver.resumen().orElseThrow().metaRitmo().isEmpty());
        assertEquals(Set.of(ErrorPeso.RITMO_INVALIDO), elegir.ejecutar(Double.NaN, MetaRitmo.Cada.MES));
        assertTrue(elegir.ejecutar(0.5, MetaRitmo.Cada.SEMANA).isEmpty());
        assertEquals(HOY.plusWeeks(20), ver.resumen().orElseThrow().llegadaConMeta().orElseThrow());
        elegir.quitar();
        assertTrue(ver.resumen().orElseThrow().llegadaConMeta().isEmpty());
    }

    @Test public void ritmoRealApareceConDosSemanasDeRegistros() {
        guardarPerfil.inicial(87, 1.75, 75);
        assertTrue(ver.resumen().orElseThrow().ritmoReal().isEmpty());
        registrar.ejecutar(87.5, HOY.minusDays(7), false);
        registrar.ejecutar(88, HOY.minusDays(14), false);
        assertEquals(-0.5, ver.resumen().orElseThrow().ritmoReal().orElseThrow().kg(MetaRitmo.Cada.SEMANA), 0);
    }

    @Test public void rechazaCambiosImposiblesYConfirmaLosInusuales() {
        guardarPerfil.inicial(87, 1.7, 70);
        registrar.ejecutar(87.4, HOY.minusDays(1), false);
        assertEquals(Set.of(ErrorPeso.CAMBIO_IMPOSIBLE), registrar.ejecutar(57, HOY, true));
        assertEquals(Set.of(ErrorPeso.CAMBIO_IMPOSIBLE), guardarPerfil.actualizar(57, 1.7, 60, true));
        assertEquals(Set.of(ErrorPeso.CAMBIO_POR_CONFIRMAR), registrar.ejecutar(83.5, HOY, false));
        assertEquals(87, ver.resumen().orElseThrow().actualKg(), 0);
        assertTrue(registrar.ejecutar(83.5, HOY, true).isEmpty());
        assertTrue("editar otra cosa no vuelve a preguntar", guardarPerfil.actualizar(83.5, 1.7, 72, false).isEmpty());
    }

    @Test public void rechazaDatosQueNoEncajan() {
        assertEquals(Set.of(ErrorPeso.PESO_NO_ENCAJA), guardarPerfil.inicial(30, 1.7, 60));
        assertEquals(Set.of(ErrorPeso.META_DEMASIADO_ALTA), guardarPerfil.inicial(87, 1.7, 150));
        guardarPerfil.inicial(72, 1.7, 70);
        ElegirMetaRitmo elegir = new ElegirMetaRitmo(repo);
        assertEquals(Set.of(ErrorPeso.RITMO_INVALIDO), elegir.ejecutar(30, MetaRitmo.Cada.SEMANA));
        assertEquals(Set.of(ErrorPeso.RITMO_SUPERA_LO_QUE_FALTA), elegir.ejecutar(5, MetaRitmo.Cada.MES));
        assertTrue(elegir.ejecutar(2, MetaRitmo.Cada.MES).isEmpty());
    }

    @Test public void borraSalvoElUnico() {
        guardarPerfil.inicial(87.3, 1.75, 75);
        assertEquals(Set.of(ErrorPeso.UNICO_REGISTRO), borrar.ejecutar(HOY));
        registrar.ejecutar(88, HOY.minusDays(1), false);
        assertTrue(borrar.ejecutar(HOY).isEmpty());
        assertEquals(88, ver.resumen().orElseThrow().actualKg(), 0);
    }

    @Test public void muestraComoMuchoSietePeriodos() {
        guardarPerfil.inicial(87.3, 1.75, 75);
        for (int i = 1; i < 12; i++) registrar.ejecutar(87.3 + i * 0.1, HOY.minusDays(i), false);
        assertEquals(7, ver.progreso(Periodo.DIA).size());
        assertEquals(7, ver.resumen().orElseThrow().recientes().size());
        assertEquals(HOY, ver.progreso(Periodo.DIA).get(6).inicio());
    }
}
