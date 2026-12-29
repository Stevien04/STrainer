package com.apkgym.app;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Los países con su nombre en español; se guarda el código, por ejemplo PE. */
final class Paises {
    private static final List<String> HISPANOS = Arrays.asList("AR", "BO", "CL", "CO", "CR", "CU", "DO", "EC", "SV", "ES",
            "GT", "GQ", "HN", "MX", "NI", "PA", "PY", "PE", "PR", "UY", "VE");

    /** Primero los de habla hispana y después el resto; cada grupo en orden alfabético. */
    static final List<String> CODIGOS = ordenados();

    private Paises() { }

    static String nombre(String codigo) { return codigo.isEmpty() ? "" : new Locale("", codigo).getDisplayCountry(Formato.ES); }

    /** Los códigos cuyo nombre contiene lo escrito, sin importar tildes ni mayúsculas; primero los que empiezan así. */
    static List<String> buscar(String texto) {
        String buscado = simple(texto);
        List<String> primero = new ArrayList<>(), despues = new ArrayList<>();
        for (String codigo : CODIGOS) {
            String n = simple(nombre(codigo));
            if (n.startsWith(buscado)) primero.add(codigo);
            else if (n.contains(buscado)) despues.add(codigo);
        }
        primero.addAll(despues);
        return primero;
    }

    private static String simple(String t) {
        return Normalizer.normalize(t.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static List<String> ordenados() {
        List<String> primero = new ArrayList<>(HISPANOS), resto = new ArrayList<>(Arrays.asList(Locale.getISOCountries()));
        resto.removeAll(HISPANOS);
        Collator orden = Collator.getInstance(Formato.ES);
        primero.sort((a, b) -> orden.compare(nombre(a), nombre(b)));
        resto.sort((a, b) -> orden.compare(nombre(a), nombre(b)));
        primero.addAll(resto);
        return List.copyOf(primero);
    }
}
