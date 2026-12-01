package aplication.aplicacionpuntoventa.Modelo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ServicioVentas {

	private static final Path RUTA_BD_DISCO = Paths.get(
	        System.getProperty("user.home"),
	        "AplicacionPuntoVenta",
	        "INVENTARIO.accdb"
	).toAbsolutePath().normalize();

    private String obtenerUrlJdbc() throws Exception {
        if (Files.notExists(RUTA_BD_DISCO)) {
            if (RUTA_BD_DISCO.getParent() != null) {
                Files.createDirectories(RUTA_BD_DISCO.getParent());
            }
            try (var in = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/INVENTARIO.accdb")) {
                if (in == null) {
                    throw new IllegalStateException("No se encontro INVENTARIO.accdb en " + RUTA_BD_DISCO.toAbsolutePath());
                }
                Files.copy(in, RUTA_BD_DISCO);
            }
        }
        return "jdbc:ucanaccess://" + RUTA_BD_DISCO.toAbsolutePath();
    }

    public void imprimirTablasDisponibles() throws Exception {
        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             ResultSet rs = conn.getMetaData().getTables(null, null, "%", new String[]{"TABLE"})) {
            System.out.println("=== TABLAS EN LA BD ===");
            while (rs.next()) {
                System.out.println("- " + rs.getString("TABLE_NAME"));
            }
        }
    }

    public MVenta guardarVentaEnAccess(List<MItemCarrito> items, double pago, double tasaIva) throws Exception {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("El carrito esta vacio.");
        }

        LocalDateTime ahora = LocalDateTime.now();

        int totalArticulos = 0;
        double subtotal = 0.0;
        for (MItemCarrito item : items) {
            totalArticulos += item.getCantidad();
            subtotal += item.getSubtotal();
        }

        double impuesto = subtotal * tasaIva;
        double total = subtotal + impuesto;
        double cambio = pago - total;
        double gananciaEstimada = subtotal * 0.25;

        String sqlStock = "UPDATE INVENTARIO SET Existencia = Existencia - ? WHERE Id = ? AND Existencia >= ?";
        String sqlVenta = "INSERT INTO VENTAS (FECHA, TARTICULOS, SUBTOTAL, IVA, TOTAL, CAMBIO, PAGO) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO VENTADETALLE (FOLIO, Id, Producto, Cantidad, Costo) VALUES (?, ?, ?, ?, ?)";

        int folioGenerado = 0;

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc())) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psVenta = conn.prepareStatement(sqlVenta, Statement.RETURN_GENERATED_KEYS)) {
                    psVenta.setTimestamp(1, Timestamp.valueOf(ahora));
                    psVenta.setInt(2, totalArticulos);
                    psVenta.setDouble(3, subtotal);
                    psVenta.setDouble(4, impuesto);
                    psVenta.setDouble(5, total);
                    psVenta.setDouble(6, cambio);
                    psVenta.setDouble(7, pago);
                    psVenta.executeUpdate();

                    try (ResultSet keys = psVenta.getGeneratedKeys()) {
                        if (keys.next()) {
                            folioGenerado = keys.getInt(1);
                        }
                    }
                }

                try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle);
                     PreparedStatement psStock = conn.prepareStatement(sqlStock)) {

                    for (MItemCarrito item : items) {
                        int idProducto;
                        try {
                            idProducto = Integer.parseInt(item.getCodigo());
                        } catch (NumberFormatException e) {
                            throw new IllegalArgumentException("Código inválido: " + item.getCodigo());
                        }

                        psStock.setInt(1, item.getCantidad());
                        psStock.setInt(2, idProducto);
                        psStock.setInt(3, item.getCantidad());
                        if (psStock.executeUpdate() != 1) {
                            throw new IllegalStateException("Existencia insuficiente para: " + item.getDescripcion());
                        }

                        psDetalle.setInt(1, folioGenerado);
                        psDetalle.setInt(2, idProducto);
                        psDetalle.setString(3, item.getDescripcion());
                        psDetalle.setInt(4, item.getCantidad());
                        psDetalle.setDouble(5, item.getPrecio());
                        psDetalle.addBatch();
                    }
                    psDetalle.executeBatch();
                }

                conn.commit();
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        }

        MVenta ventaCreada = new MVenta(
                String.valueOf(folioGenerado),
                ahora,
                totalArticulos,
                subtotal,
                impuesto,
                total,
                pago,
                cambio,
                gananciaEstimada
        );
        RepositorioVentas.agregarVenta(ventaCreada);
        return ventaCreada;
    }

    public List<MVenta> cargarVentasDesdeAccess() throws Exception {
        List<MVenta> ventas = new ArrayList<>();
        String sql = "SELECT FOLIO, FECHA, PAGO, TARTICULOS, SUBTOTAL, IVA, TOTAL, CAMBIO FROM VENTAS ORDER BY FOLIO DESC";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String folio = String.valueOf(rs.getObject("FOLIO"));
                Timestamp ts = rs.getTimestamp("FECHA");
                LocalDateTime fechaHora = (ts != null) ? ts.toLocalDateTime() : LocalDateTime.now();
                double pago = rs.getDouble("PAGO");
                int numArticulos = rs.getInt("TARTICULOS");
                double subtotal = rs.getDouble("SUBTOTAL");
                double impuesto = rs.getDouble("IVA");
                double total = rs.getDouble("TOTAL");
                double cambio = rs.getDouble("CAMBIO");
                double gananciaEstimada = subtotal * 0.25;

                ventas.add(new MVenta(folio, fechaHora, numArticulos, subtotal, impuesto, total, pago, cambio, gananciaEstimada));
            }
        }

        System.out.println("Ventas cargadas desde Access: " + ventas.size());
        RepositorioVentas.establecerDatos(ventas);
        return ventas;
    }
}