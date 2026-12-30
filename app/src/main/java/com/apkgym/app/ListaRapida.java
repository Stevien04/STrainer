package com.apkgym.app;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;
import java.util.List;
import java.util.function.BiConsumer;

/** Una lista que solo crea las filas que caben en pantalla y las reutiliza: puede cambiar con cada letra que se escribe. */
final class ListaRapida<T, V extends ViewBinding> extends RecyclerView.Adapter<ListaRapida.Fila<V>> {
    interface Crear<V> { V crear(LayoutInflater inflador, ViewGroup padre, boolean unir); }

    static final class Fila<V extends ViewBinding> extends RecyclerView.ViewHolder {
        final V vista;

        Fila(V vista) {
            super(vista.getRoot());
            this.vista = vista;
        }
    }

    private final Crear<V> crear;
    private final BiConsumer<V, T> llenar;
    private List<T> datos = List.of();

    private ListaRapida(Crear<V> crear, BiConsumer<V, T> llenar) {
        this.crear = crear;
        this.llenar = llenar;
    }

    /** @param llenar recibe filas ya usadas: tiene que poner todo lo que cambia de una a otra */
    static <T, V extends ViewBinding> ListaRapida<T, V> en(RecyclerView lista, Crear<V> crear, BiConsumer<V, T> llenar) {
        ListaRapida<T, V> adaptador = new ListaRapida<>(crear, llenar);
        lista.setLayoutManager(new LinearLayoutManager(lista.getContext()));
        lista.setItemAnimator(null);
        lista.setAdapter(adaptador);
        return adaptador;
    }

    @SuppressLint("NotifyDataSetChanged") // al buscar cambia casi toda la lista
    void mostrar(List<T> nuevos) {
        if (nuevos.equals(datos)) return;
        datos = nuevos;
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return datos.size(); }

    @NonNull @Override public Fila<V> onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new Fila<>(crear.crear(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override public void onBindViewHolder(@NonNull Fila<V> fila, int posicion) { llenar.accept(fila.vista, datos.get(posicion)); }
}
