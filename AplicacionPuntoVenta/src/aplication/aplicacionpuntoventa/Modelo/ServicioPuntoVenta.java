package aplication.aplicacionpuntoventa.Modelo;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ServicioPuntoVenta {

    private final ObservableList<MInventario> listaProductos;
    private final FilteredList<MInventario> datosFiltrados;
    private final ServicioInventario servicioInventario;

    public ServicioPuntoVenta(ObservableList<MInventario> listaProductos, ServicioInventario servicioInventario) {
        this.listaProductos = listaProductos;
        this.servicioInventario = servicioInventario;
        this.datosFiltrados = new FilteredList<>(this.listaProductos, item -> true);
    }

    public void descontarExistencias(ObservableList<MItemCarrito> carrito) throws Exception {
        for (MItemCarrito itemCarrito : carrito) {
            for (MInventario inv : listaProductos) {
                boolean coincideId = String.valueOf(inv.getId()).equals(itemCarrito.getCodigo());
                boolean coincideNombre = inv.getProducto() != null
                        && inv.getProducto().equalsIgnoreCase(itemCarrito.getDescripcion());

                if (coincideId || coincideNombre) {
                    int nuevoStock = Math.max(0, inv.getStockActual() - itemCarrito.getCantidad());
                    inv.setStockActual(nuevoStock);
                    servicioInventario.actualizarExistenciaEnAccess(inv.getId(), nuevoStock);
                    break;
                }
            }
        }
    }

    public ObservableList<MInventario> getListaProductos() {
        return listaProductos;
    }

    public FilteredList<MInventario> getDatosFiltrados() {
        return datosFiltrados;
    }

    public void aplicarFiltro(String textoBusqueda) {
        String filtro = (textoBusqueda == null) ? "" : textoBusqueda.trim().toLowerCase();

        datosFiltrados.setPredicate(item -> {
            if (filtro.isEmpty()) {
                return true;
            }
            String producto = item.getProducto() != null ? item.getProducto().toLowerCase() : "";
            String categoria = item.getCategoria() != null ? item.getCategoria().toLowerCase() : "";
            String presentacion = item.getPresentacion() != null ? item.getPresentacion().toLowerCase() : "";
            String id = String.valueOf(item.getId());

            return producto.contains(filtro)
                    || categoria.contains(filtro)
                    || presentacion.contains(filtro)
                    || id.contains(filtro);
        });
    }

    public MInventario buscarProductoPorId(int idBuscado) {
        for (MInventario inv : listaProductos) {
            if (inv.getId() == idBuscado) {
                return inv;
            }
        }
        return null;
    }

    public int obtenerCantidadEnCarrito(ObservableList<MItemCarrito> carrito, MInventario producto) {
        for (MItemCarrito item : carrito) {
            if (item.getDescripcion() != null && item.getDescripcion().equalsIgnoreCase(producto.getProducto())) {
                return item.getCantidad();
            }
        }
        return 0;
    }

    public void agregarProductoACarrito(ObservableList<MItemCarrito> carrito, MInventario producto, int cantidadDeseada) {
        for (MItemCarrito item : carrito) {
            if (item.getDescripcion() != null && item.getDescripcion().equalsIgnoreCase(producto.getProducto())) {
                item.incrementarCantidad(cantidadDeseada);
                return;
            }
        }

        MItemCarrito nuevoItem = new MItemCarrito(
                String.valueOf(producto.getId()),
                producto.getProducto(),
                producto.getCosto(),
                cantidadDeseada
        );
        carrito.add(nuevoItem);
    }


    public String construirTicket(ObservableList<MItemCarrito> carrito, double total, double efectivo) {
        StringBuilder ticket = new StringBuilder();
        ticket.append("========================================\n");
        ticket.append("           PUNTO DE VENTA - TICKET      \n");
        ticket.append("========================================\n");
        ticket.append("Fecha: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        ticket.append("Caja: Activa #1 - Turno Matutino\n");
        ticket.append("----------------------------------------\n");
        ticket.append(String.format("%-20s %-5s %10s\n", "PRODUCTO", "CANT", "SUBTOTAL"));
        ticket.append("----------------------------------------\n");

        for (MItemCarrito item : carrito) {
            String desc = item.getDescripcion() != null ? item.getDescripcion() : "";
            String descCorta = desc.length() > 20 ? desc.substring(0, 17) + "..." : desc;
            ticket.append(String.format("%-20s x%-4d $%10.2f\n",
                    descCorta,
                    item.getCantidad(),
                    item.getSubtotal()));
        }

        ticket.append("----------------------------------------\n");
        ticket.append(String.format("TOTAL: $%10.2f\n", total));
        ticket.append(String.format("EFECTIVO: $%10.2f\n", efectivo));
        ticket.append(String.format("CAMBIO: $%10.2f\n", efectivo - total));
        ticket.append("========================================\n");
        ticket.append("       ¡GRACIAS POR SU COMPRA!          \n");
        ticket.append("========================================\n");
        return ticket.toString();
    }
}