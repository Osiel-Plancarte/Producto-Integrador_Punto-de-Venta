package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Modelo.MItemCarrito;
import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.MItemCarrito;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.util.List;

public class CVentaLogica {
    private final ObservableList<MItemCarrito> carrito = FXCollections.observableArrayList();
    private final double TASA_IVA = 0.16;

    public ObservableList<MItemCarrito> getCarrito() {
        return carrito;
    }
    public String procesarCodigoEscaner(String codigo) {
        // Obtenemos el inventario global automáticamente
        ObservableList<MInventario> inventarioGlobal = aplication.aplicacionpuntoventa.Modelo.GestorDatos.getInventario();

        // 1. Buscar si ya está en el carrito
        for (MItemCarrito item : carrito) {
            if (item.getCodigo().equalsIgnoreCase(codigo)) {
                item.incrementarCantidad(1);
                carrito.set(carrito.indexOf(item), item); 
                return "Éxito";
            }
        }

        // 2. Si no está, buscar en el inventario
        for (MInventario inv : inventarioGlobal) {
            if (inv.getCodigo().equalsIgnoreCase(codigo)) {
                if (inv.getStockActual() > 0) {
                    MItemCarrito nuevoItem = new MItemCarrito(inv.getCodigo(), inv.getProducto(), inv.getCosto(), 1);
                    carrito.add(nuevoItem);
                    return "Éxito";
                } else {
                    return "Agotado: Sin stock.";
                }
            }
        }
        return "Producto no encontrado.";
    }

    private int obtenerStockDeInventario(String codigo, List<MInventario> inventarioGlobal) {
        for (MInventario inv : inventarioGlobal) {
            if (inv.getCodigo().equalsIgnoreCase(codigo)) {
                return inv.getStockActual();
            }
        }
        return 0;
    }

    public void eliminarItem(MItemCarrito item) {
        carrito.remove(item);
    }

    public double calcularSubtotal() {
        return carrito.stream().mapToDouble(MItemCarrito::getSubtotal).sum();
    }

    public double calcularIVA() {
        return calcularSubtotal() * TASA_IVA;
    }

    public double calcularTotal() {
        return calcularSubtotal() + calcularIVA();
    }
}