package com.apkgym.domain;

public enum EstadoImc {
    BAJO_PESO, SALUDABLE, SOBREPESO, OBESIDAD;

    static EstadoImc de(double imc) {
        if (imc < 18.5) return BAJO_PESO;
        if (imc < 25) return SALUDABLE;
        if (imc < 30) return SOBREPESO;
        return OBESIDAD;
    }
}
