package com.apkgym.app;

import android.app.Application;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.Rango;
import com.apkgym.usecase.DatosReporte.Parte;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;

/** Crea el archivo del reporte fuera del hilo principal, para guardarlo o compartirlo. */
public class ReporteViewModel extends AndroidViewModel {
    enum Formato {
        PDF("pdf", "application/pdf"), README("md", "text/markdown");

        final String extension, tipo;

        Formato(String extension, String tipo) {
            this.extension = extension;
            this.tipo = tipo;
        }
    }

    record Pedido(Rango rango, Set<Parte> partes, Formato formato) { }

    /** {@code compartir}: el archivo listo para enviar; null si se guardó o si falló. */
    record Resultado(boolean bien, @Nullable Uri compartir, Formato formato) { }

    private final AppContainer container;
    private final MutableLiveData<Boolean> creando = new MutableLiveData<>(false);
    private final MutableLiveData<Resultado> resultado = new MutableLiveData<>();

    public ReporteViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<Boolean> creando() { return creando; }

    /** Se entrega una sola vez: quien lo recibe llama a {@link #recibido()}. */
    LiveData<Resultado> resultado() { return resultado; }

    void recibido() { resultado.setValue(null); }

    String nombre(Formato f) { return "STrainer-reporte-" + LocalDate.now(container.reloj) + "." + f.extension; }

    void compartir(Pedido p) {
        crear(p.formato(), () -> {
            File carpeta = new File(getApplication().getCacheDir(), "reportes");
            File[] anteriores = carpeta.listFiles();
            if (anteriores != null) for (File f : anteriores) f.delete();
            if (!carpeta.isDirectory() && !carpeta.mkdirs()) throw new IOException("Sin carpeta");
            File archivo = new File(carpeta, nombre(p.formato()));
            try (OutputStream salida = new FileOutputStream(archivo)) { escribir(p, salida); }
            return FileProvider.getUriForFile(getApplication(), getApplication().getPackageName() + ".reportes", archivo);
        });
    }

    void guardar(Pedido p, Uri destino) {
        crear(p.formato(), () -> {
            try (OutputStream salida = getApplication().getContentResolver().openOutputStream(destino, "wt")) {
                if (salida == null) throw new IOException("No se pudo abrir");
                escribir(p, salida);
            }
            return null;
        });
    }

    private interface Tarea { @Nullable Uri hacer() throws IOException; }

    private void crear(Formato formato, Tarea tarea) {
        if (Boolean.TRUE.equals(creando.getValue())) return;
        creando.setValue(true);
        container.segundoPlano.execute(() -> {
            Resultado r;
            try {
                r = new Resultado(true, tarea.hacer(), formato);
            } catch (IOException | SecurityException e) {
                r = new Resultado(false, null, formato);
            }
            creando.postValue(false);
            resultado.postValue(r);
        });
    }

    private void escribir(Pedido p, OutputStream salida) throws IOException {
        Documento d = RedactarReporte.de(getApplication(), container.verReporte.ver(p.rango(), p.partes()));
        if (p.formato() == Formato.PDF) ReportePdf.escribir(d, salida);
        else salida.write(ReporteMarkdown.escribir(d).getBytes(StandardCharsets.UTF_8));
    }
}
