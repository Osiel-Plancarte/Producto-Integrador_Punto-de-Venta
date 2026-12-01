package aplication.aplicacionpuntoventa.Modelo;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class RepositorioInventario {

    private static final ObservableList<MInventario> INVENTARIO_COMPARTIDO = FXCollections.observableArrayList();
    private static boolean cargado = false;

    private RepositorioInventario() {
    }

    public static ObservableList<MInventario> getListaCompartida() {
        return INVENTARIO_COMPARTIDO;
    }

    public static boolean estaCargado() {
        return cargado;
    }

    public static void establecerDatos(java.util.List<MInventario> datos) {
        INVENTARIO_COMPARTIDO.setAll(datos);
        cargado = true;
    }
}