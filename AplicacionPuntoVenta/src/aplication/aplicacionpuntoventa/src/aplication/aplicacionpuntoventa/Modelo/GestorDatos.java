package aplication.aplicacionpuntoventa.Modelo;

import javafx.collections.ObservableList;

public class GestorDatos {

    private static ServicioInventario servicioInventario;

    private GestorDatos() {
    }

    private static ServicioInventario obtenerServicio() throws Exception {
        if (servicioInventario == null) {
            servicioInventario = new ServicioInventario();
        }
        return servicioInventario;
    }

    public static ObservableList<MInventario> getInventario() {
        try {
            return obtenerServicio().getListaProductos();
        } catch (Exception e) {
            System.err.println("❌ Error al obtener el inventario desde Access: " + e.getMessage());
            e.printStackTrace();
            return RepositorioInventario.getListaCompartida();
        }
    }

    public static void recargarDesdeAccess() {
        try {
            obtenerServicio().cargarDesdeAccess();
        } catch (Exception e) {
            System.err.println("❌ Error al recargar inventario desde Access: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void guardarInventarioEnCSV() {
        guardarInventarioEnAccess();
    }

    public static void guardarInventarioEnAccess() {
        try {
            ServicioInventario servicio = obtenerServicio();
            for (MInventario item : RepositorioInventario.getListaCompartida()) {
                servicio.actualizarExistenciaEnAccess(item.getId(), item.getStockActual());
            }
            System.out.println("✅ Existencias actualizadas en INVENTARIO.accdb.");
        } catch (Exception e) {
            System.err.println("❌ Error al actualizar INVENTARIO.accdb: " + e.getMessage());
            e.printStackTrace();
        }
    }
}