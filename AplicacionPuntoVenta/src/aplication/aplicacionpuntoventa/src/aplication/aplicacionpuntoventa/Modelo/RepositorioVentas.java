package aplication.aplicacionpuntoventa.Modelo;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class RepositorioVentas {

    private static final ObservableList<MVenta> VENTAS_COMPARTIDAS = FXCollections.observableArrayList();
    private static boolean cargado = false;

    private RepositorioVentas() {
    }

    public static ObservableList<MVenta> getListaCompartida() {
        return VENTAS_COMPARTIDAS;
    }

    public static boolean estaCargado() {
        return cargado;
    }

    public static void establecerDatos(java.util.List<MVenta> datos) {
        VENTAS_COMPARTIDAS.setAll(datos);
        cargado = true;
    }

    public static void agregarVenta(MVenta venta) {
        VENTAS_COMPARTIDAS.add(0, venta);
        cargado = true;
    }
}