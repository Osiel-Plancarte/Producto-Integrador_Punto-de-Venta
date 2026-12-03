package aplication.aplicacionpuntoventa.Modelo;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;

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

    private static final String CONSULTA_INVENTARIO = "SELECT * FROM INVENTARIO";

    private final ObservableList<MInventario> listaProductos = RepositorioInventario.getListaCompartida();
    private final FilteredList<MInventario> datosFiltrados = new FilteredList<>(listaProductos, item -> true);

    public ServicioInventario() throws Exception {
        if (!RepositorioInventario.estaCargado()) {
            cargarDesdeAccess();
        }
    }

    public void actualizarExistenciaEnAccess(int idProducto, int nuevaExistencia) throws Exception {
        String sql = "UPDATE INVENTARIO SET Existencia = ? WHERE Id = ?";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nuevaExistencia);
            ps.setInt(2, idProducto);
            ps.executeUpdate();
        }
    }

    public void insertarProductoEnAccess(String producto, int existencia, String categoria, String presentacion, double costoUnitario) throws Exception {
        insertarProductoEnAccess(producto, existencia, categoria, presentacion, costoUnitario, "sin_imagen.png");
    }

    public void insertarProductoEnAccess(String producto, int existencia, String categoria, String presentacion, double costoUnitario, String imagen) throws Exception {
        String imgFinal = (imagen == null || imagen.isBlank()) ? "sin_imagen.png" : imagen.trim();
        String sql = "INSERT INTO INVENTARIO (Producto, Existencia, Categoria, Presentacion, Costo, Imagen) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, producto);
            ps.setInt(2, existencia);
            ps.setString(3, categoria);
            ps.setString(4, presentacion);
            ps.setDouble(5, costoUnitario);
            ps.setString(6, imgFinal);
            ps.executeUpdate();
        }
        cargarDesdeAccess();
    }

    public void eliminarProductoEnAccess(int idProducto) throws Exception {
        String sql = "DELETE FROM INVENTARIO WHERE Id = ?";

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

                String imagen = "sin_imagen.png";
                try {
                    String imgBd = rs.getString("Imagen");
                    if (imgBd != null && !imgBd.isBlank()) {
                        imagen = imgBd.trim();
                    }
                } catch (Exception ignored) {
                }

                cargados.add(new MInventario(id, nombre, stock, categoria, presentacion, costoCompra, imagen));
            }
        }

        RepositorioInventario.establecerDatos(cargados);
    }

    public void generarReporteInventario(String categoriaFiltro, String rutaPdfDestino) throws Exception {
        InputStream jasperStream = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/reporte.jasper");
        JasperReport jasperReport;

        if (jasperStream != null) {
            jasperReport = (JasperReport) net.sf.jasperreports.engine.util.JRLoader.loadObject(jasperStream);
        } else {
            InputStream jrxmlStream = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/reporte.jrxml");
            if (jrxmlStream == null) {
                throw new IllegalStateException("No se encontró reporte.jrxml ni reporte.jasper");
            }
            jasperReport = JasperCompileManager.compileReport(jrxmlStream);
        }

        InputStream logoStream = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/logo.jpeg");

        Map<String, Object> parametros = new HashMap<>();
        parametros.put("P_CATEGORIA", (categoriaFiltro == null || categoriaFiltro.isBlank()) ? "TODAS" : categoriaFiltro);
        parametros.put("P_LOGO", logoStream);

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc())) {
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parametros, conn);

            if (rutaPdfDestino != null && !rutaPdfDestino.isBlank()) {
                net.sf.jasperreports.engine.JasperExportManager.exportReportToPdfFile(jasperPrint, rutaPdfDestino);
            }

            mostrarVistaPreviaFX(jasperPrint, "Vista Previa - Inventario (" + parametros.get("P_CATEGORIA") + ")");
        }
    }

    private void mostrarVistaPreviaFX(JasperPrint jasperPrint, String tituloVentana) {
        int totalPaginas = jasperPrint.getPages().size();
        if (totalPaginas == 0) {
            javafx.scene.control.Alert vacio = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
            vacio.setTitle("Sin resultados");
            vacio.setHeaderText(null);
            vacio.setContentText("No hay registros que coincidan con el filtro seleccionado.");
            vacio.showAndWait();
            return;
        }

        javafx.stage.Stage stagePreview = new javafx.stage.Stage();
        stagePreview.setTitle(tituloVentana);

        final int[] paginaActual = {0};
        final float[] zoom = {1.5f};

        javafx.scene.image.ImageView imageView = new javafx.scene.image.ImageView();
        imageView.setPreserveRatio(true);

        javafx.scene.control.Label lblPagina = new javafx.scene.control.Label();
        lblPagina.setStyle("-fx-font-weight: bold; -fx-text-fill: #3D2622; -fx-font-size: 13px;");

        javafx.scene.control.Button btnAnterior = new javafx.scene.control.Button("◀ Anterior");
        javafx.scene.control.Button btnSiguiente = new javafx.scene.control.Button("Siguiente ▶");
        javafx.scene.control.Button btnZoomMenos = new javafx.scene.control.Button("🔍 -");
        javafx.scene.control.Button btnZoomMas = new javafx.scene.control.Button("🔍 +");
        javafx.scene.control.Button btnGuardarPdf = new javafx.scene.control.Button("💾 Exportar PDF");

        String estiloSecundario = "-fx-background-color: #8C7A6B; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 12; -fx-cursor: hand;";
        String estiloPrimario = "-fx-background-color: #5C4033; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 14; -fx-cursor: hand;";

        btnAnterior.setStyle(estiloSecundario);
        btnSiguiente.setStyle(estiloSecundario);
        btnZoomMenos.setStyle(estiloSecundario);
        btnZoomMas.setStyle(estiloSecundario);
        btnGuardarPdf.setStyle(estiloPrimario);

        Runnable renderizarPagina = () -> {
            try {
                java.awt.Image awtImage = net.sf.jasperreports.engine.JasperPrintManager.printPageToImage(
                        jasperPrint, paginaActual[0], zoom[0]
                );
                java.awt.image.BufferedImage bufferedImage = (java.awt.image.BufferedImage) awtImage;
                javafx.scene.image.WritableImage fxImage = javafx.embed.swing.SwingFXUtils.toFXImage(bufferedImage, null);

                imageView.setImage(fxImage);
                lblPagina.setText("Página " + (paginaActual[0] + 1) + " de " + totalPaginas);
                btnAnterior.setDisable(paginaActual[0] == 0);
                btnSiguiente.setDisable(paginaActual[0] >= totalPaginas - 1);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        };

        btnAnterior.setOnAction(e -> {
            if (paginaActual[0] > 0) {
                paginaActual[0]--;
                renderizarPagina.run();
            }
        });

        btnSiguiente.setOnAction(e -> {
            if (paginaActual[0] < totalPaginas - 1) {
                paginaActual[0]++;
                renderizarPagina.run();
            }
        });

        btnZoomMenos.setOnAction(e -> {
            if (zoom[0] > 0.75f) {
                zoom[0] -= 0.25f;
                renderizarPagina.run();
            }
        });

        btnZoomMas.setOnAction(e -> {
            if (zoom[0] < 3.0f) {
                zoom[0] += 0.25f;
                renderizarPagina.run();
            }
        });

        btnGuardarPdf.setOnAction(e -> {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Guardar Reporte en PDF");
            fc.setInitialFileName("Reporte_Inventario.pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Archivo PDF (*.pdf)", "*.pdf"));
            java.io.File destino = fc.showSaveDialog(stagePreview);
            if (destino != null) {
                try {
                    net.sf.jasperreports.engine.JasperExportManager.exportReportToPdfFile(jasperPrint, destino.getAbsolutePath());
                    javafx.scene.control.Alert ok = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                    ok.setTitle("PDF Exportado");
                    ok.setHeaderText(null);
                    ok.setContentText("PDF guardado correctamente en:\n" + destino.getAbsolutePath());
                    ok.showAndWait();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        javafx.scene.layout.Region espaciador = new javafx.scene.layout.Region();
        javafx.scene.layout.HBox.setHgrow(espaciador, javafx.scene.layout.Priority.ALWAYS);

        javafx.scene.layout.HBox barraSuperior = new javafx.scene.layout.HBox(10,
                btnAnterior, lblPagina, btnSiguiente,
                btnZoomMenos, btnZoomMas,
                espaciador, btnGuardarPdf
        );
        barraSuperior.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        barraSuperior.setStyle("-fx-background-color: #EFE8DD; -fx-padding: 10 15; -fx-border-color: #D1C7B7; -fx-border-width: 0 0 1 0;");

        javafx.scene.layout.StackPane contenedorHoja = new javafx.scene.layout.StackPane(imageView);
        contenedorHoja.setStyle("-fx-background-color: #D6CFC4; -fx-padding: 20;");

        javafx.scene.control.ScrollPane scrollPane = new javafx.scene.control.ScrollPane(contenedorHoja);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #D6CFC4;");

        javafx.scene.layout.BorderPane root = new javafx.scene.layout.BorderPane();
        root.setTop(barraSuperior);
        root.setCenter(scrollPane);

        renderizarPagina.run();

        javafx.scene.Scene scene = new javafx.scene.Scene(root, 880, 720);
        stagePreview.setScene(scene);
        stagePreview.show();
    }

    public void actualizarProductoEnAccess(int idProducto, int nuevaExistencia, double nuevoCosto) throws Exception {
        String sql = "UPDATE INVENTARIO SET Existencia = ?, Costo = ? WHERE Id = ?";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nuevaExistencia);
            ps.setDouble(2, nuevoCosto);
            ps.setInt(3, idProducto);
            ps.executeUpdate();
        }
        cargarDesdeAccess();
    }

    public void actualizarImagenProductoEnAccess(int idProducto, String nuevaImagen) throws Exception {
        String imgFinal = (nuevaImagen == null || nuevaImagen.isBlank()) ? "sin_imagen.png" : nuevaImagen.trim();
        String sql = "UPDATE INVENTARIO SET Imagen = ? WHERE Id = ?";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, imgFinal);
            ps.setInt(2, idProducto);
            ps.executeUpdate();
        }
        cargarDesdeAccess();
    }
}