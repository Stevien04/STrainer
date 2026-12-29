package com.apkgym.usecase;

/** Decide si la persona es nueva: quien ya dejó algún dato no necesita la bienvenida. */
public final class Bienvenida {
    private final UsuarioRepository usuario;
    private final PesoRepository peso;
    private final EntrenoRepository entreno;

    public Bienvenida(UsuarioRepository usuario, PesoRepository peso, EntrenoRepository entreno) {
        this.usuario = usuario;
        this.peso = peso;
        this.entreno = entreno;
    }

    public boolean haceFalta() {
        return usuario.usuario().isEmpty() && peso.perfil().isEmpty() && entreno.perfil().isEmpty() && entreno.rutinas().isEmpty();
    }
}
