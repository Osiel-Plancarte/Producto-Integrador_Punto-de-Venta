package aplication.aplicacionpuntoventa.Modelo;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServicioInventario {

	private static final Path RUTA_BD_DISCO = Paths.get(
	        System.getProperty("user.home"),
	        "AplicacionPuntoVenta",
	        "INVENTARIO.accdb"
	);

	private String obtenerUrlJdbc() throws Exception {
		System.out.println("Ruta real usada por JDBC: " + RUTA_BD_DISCO.toAbsolutePath());
		System.out.println("Existe archivo: " + Files.exists(RUTA_BD_DISCO));
	    if (Files.notExists(RUTA_BD_DISCO)) {
	        if (RUTA_BD_DISCO.getParent() != null) {
	            Files.createDirectories(RUTA_BD_DISCO.getParent());
	        }
	        try (InputStream in = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/INVENTARIO.accdb")) {
	            if (in == null) {
	                throw new IllegalStateException("No se encontro /aplication/aplicacionpuntoventa/Resource/INVENTARIO.accdb");
	            }
	            Files.copy(in, RUTA_BD_DISCO);
	        }
	    }
	    return "jdbc:ucanaccess://" + RUTA_BD_DISCO.toAbsolutePath();
	}
    private static final String CONSULTA_INVENTARIO = "SELECT * FROM PRODUCTOS";

    private final ObservableList<MInventario> listaProductos = RepositorioInventario.getListaCompartida();
    private final FilteredList<MInventario> datosFiltrados = new FilteredList<>(listaProductos, item -> true);

    public ServicioInventario() throws Exception {
        if (!RepositorioInventario.estaCargado()) {
            cargarDesdeAccess();
        }
    }

    

    public void actualizarExistenciaEnAccess(int idProducto, int nuevaExistencia) throws Exception {
        String sql = "UPDATE PRODUCTOS SET Existencia = ? WHERE Id = ?";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nuevaExistencia);
            ps.setInt(2, idProducto);
            ps.executeUpdate();
        }
    }

    public void insertarProductoEnAccess(String producto, int existencia, String categoria, String presentacion, double costoUnitario) throws Exception {
        String sql = "INSERT INTO PRODUCTOS (Producto, Existencia, Categoria, Presentacion, Costo) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, producto);
            ps.setInt(2, existencia);
            ps.setString(3, categoria);
            ps.setString(4, presentacion);
            ps.setDouble(5, costoUnitario);
            ps.executeUpdate();
        }
        cargarDesdeAccess();
    }

    public void eliminarProductoEnAccess(int idProducto) throws Exception {
        String sql = "DELETE FROM PRODUCTOS WHERE Id = ?";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            ps.executeUpdate();
        }
        cargarDesdeAccess();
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
            String id = String.valueOf(item.getId());

            return producto.contains(filtro)
                    || categoria.contains(filtro)
                    || id.contains(filtro);
        });
    }

    public void cargarDesdeAccess() throws Exception {
        List<MInventario> cargados = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(CONSULTA_INVENTARIO);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("Id");
                String nombre = rs.getString("Producto");
                int stock = rs.getInt("Existencia");
                String categoria = rs.getString("Categoria");
                String presentacion = rs.getString("Presentacion");
                double costoCompra = rs.getDouble("Costo");

                cargados.add(new MInventario(id, nombre, stock, categoria, presentacion, costoCompra));
            }
        }

        RepositorioInventario.establecerDatos(cargados);
    }

    public void generarReporteInventario(List<MInventario> items) throws JRException {
        if (items == null || items.isEmpty()) {
            return;
        }

        InputStream inputStream = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/reporte.jrxml");
        if (inputStream == null) {
            throw new JRException("No se encontro el archivo /aplication/aplicacionpuntoventa/Resource/reporte.jrxml");
        }

        JasperReport jasperReport = JasperCompileManager.compileReport(inputStream);
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(new ArrayList<>(items));
        Map<String, Object> parametros = new HashMap<>();

        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parametros, dataSource);
        JasperViewer viewer = new JasperViewer(jasperPrint, false);
        viewer.setTitle("Reporte General de Inventario");
        viewer.setVisible(true);
    }
}