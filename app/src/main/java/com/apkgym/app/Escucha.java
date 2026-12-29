package com.apkgym.app;

import android.text.Editable;
import android.text.TextWatcher;

final class Escucha {
    private Escucha() { }

    static TextWatcher alCambiar(Runnable accion) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { accion.run(); }
        };
    }
}
