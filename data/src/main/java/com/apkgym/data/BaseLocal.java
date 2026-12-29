package com.apkgym.data;

import android.content.Context;
import com.apkgym.usecase.EntrenoRepository;
import com.apkgym.usecase.NutricionRepository;
import com.apkgym.usecase.PesoRepository;
import com.apkgym.usecase.UsuarioRepository;

/** La base de datos del teléfono, abierta una sola vez para toda la app. */
public final class BaseLocal {
    public final PesoRepository peso;
    public final EntrenoRepository entreno;
    public final NutricionRepository nutricion;
    public final UsuarioRepository usuario;

    private BaseLocal(GymDatabase base) {
        peso = new RoomPesoRepository(base);
        entreno = new RoomEntrenoRepository(base);
        nutricion = new RoomNutricionRepository(base);
        usuario = new RoomUsuarioRepository(base);
    }

    public static BaseLocal abrir(Context contexto) { return new BaseLocal(GymDatabase.preparar(contexto).build()); }
}
