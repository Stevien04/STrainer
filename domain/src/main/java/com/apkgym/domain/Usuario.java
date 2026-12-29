package com.apkgym.domain;

import java.util.Objects;
import java.util.Optional;

/** Quién usa la app. Solo el nombre es obligatorio; lo demás puede quedar vacío. El país es su código ISO: PE, MX… */
public record Usuario(String nombre, String apellido, String correo, String pais, Optional<Altura> altura) {
    public static final int LARGO_MAXIMO = 40, CORREO_MAXIMO = 254;

    public Usuario {
        nombre = limpio(nombre);
        apellido = limpio(apellido);
        correo = correo.trim();
        Objects.requireNonNull(altura);
        if (!nombreValido(nombre)) throw new IllegalArgumentException("Nombre vacío o demasiado largo");
        if (apellido.length() > LARGO_MAXIMO) throw new IllegalArgumentException("Apellido demasiado largo");
        if (!paisValido(pais)) throw new IllegalArgumentException("País desconocido: " + pais);
        if (!correoValido(correo)) throw new IllegalArgumentException("Correo no válido");
    }

    public static boolean nombreValido(String nombre) {
        String n = limpio(nombre);
        return !n.isEmpty() && n.length() <= LARGO_MAXIMO;
    }

    /** Vacío vale: el correo es opcional. */
    public static boolean correoValido(String correo) {
        String c = correo.trim();
        return c.isEmpty() || c.length() <= CORREO_MAXIMO && c.matches("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");
    }

    /** Vacío vale: el país es opcional. */
    public static boolean paisValido(String pais) {
        return pais.isEmpty() || java.util.Arrays.asList(java.util.Locale.getISOCountries()).contains(pais);
    }

    public String nombreCompleto() { return apellido.isEmpty() ? nombre : nombre + " " + apellido; }

    public String iniciales() { return inicial(nombre) + inicial(apellido); }

    private static String inicial(String t) {
        return t.isEmpty() ? "" : t.substring(0, t.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT);
    }

    private static String limpio(String t) { return t.trim().replaceAll("\\s+", " "); }
}
