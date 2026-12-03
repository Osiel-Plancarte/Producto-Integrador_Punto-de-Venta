package aplication.aplicacionpuntoventa.Controlador.Cvista;

import aplication.aplicacionpuntoventa.Modelo.RepositorioInventario;
import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import java.io.File;
import java.io.PrintWriter;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.IntegerStringConverter;

public class CVDevolucion implements Initializable {

    private static final Path RUTA_BD_DISCO = Paths.get(
            System.getProperty("user.home"),
            "AplicacionPuntoVenta",
            "INVENTARIO.accdb"
    );

    @FXML private TextField txtBuscarTicket;
    @FXML private Button btnBuscarTicket;
    @FXML private Button btnDevolucionTotal;

    @FXML private TableView<FilaDevolucion> tablaArticulosDevolucion;
    @FXML private TableColumn<FilaDevolucion, Integer> colCodigoDev;
    @FXML private TableColumn<FilaDevolucion, String> colProductoDev;
    @FXML private TableColumn<FilaDevolucion, Double> colPrecioDev;
    @FXML private TableColumn<FilaDevolucion, Integer> colCantComprada;
    @FXML private TableColumn<FilaDevolucion, Integer> colCantDevolver;

    @FXML private ComboBox<String> cmbMotivo;
    @FXML private TextField txtObservaciones;

    @FXML private Label lblArticulosDevolver;
    @FXML private Label lblSubtotalDevuelto;
    @FXML private Label lblTotalReembolso;
    @FXML private ComboBox<String> cmbMetodoReembolso;
    @FXML private Button btnProcesarDevolucion;

    private final ObservableList<FilaDevolucion> itemsDevolucion = FXCollections.observableArrayList();
    private String folioActual = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbMotivo.setItems(FXCollections.observableArrayList(
                "Producto dañado o en mal estado",
                "Error al cobrar / equivocación de producto",
                "Cliente ya no lo requiere",
                "Caducidad / merma"
        ));
        cmbMetodoReembolso.setItems(FXCollections.observableArrayList(
                "Efectivo",
                "Cambio por otro producto",
                "Vale / Monedero"
        ));
        cmbMetodoReembolso.getSelectionModel().selectFirst();

        configurarTabla();
        recalcularResumen();
    }

    private void configurarTabla() {
        tablaArticulosDevolucion.setItems(itemsDevolucion);

        colCodigoDev.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getIdProducto()).asObject());
        colProductoDev.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProducto()));
        colPrecioDev.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCostoUnitario()).asObject());
        colCantComprada.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getCantidadComprada()).asObject());

        colCantDevolver.setCellValueFactory(c -> c.getValue().cantidadDevolverProperty().asObject());
        colCantDevolver.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        colCantDevolver.setOnEditCommit(event -> {
            FilaDevolucion fila = event.getRowValue();
            int nuevaCant = (event.getNewValue() == null) ? 0 : event.getNewValue();

            if (nuevaCant < 0) {
                nuevaCant = 0;
            } else if (nuevaCant > fila.getCantidadComprada()) {
                nuevaCant = fila.getCantidadComprada();
                mostrarAlerta(Alert.AlertType.WARNING, "Cantidad excedida",
                        "No puedes devolver más de la cantidad comprada (" + fila.getCantidadComprada() + ").");
            }

            fila.setCantidadDevolver(nuevaCant);
            tablaArticulosDevolucion.refresh();
            recalcularResumen();
        });
    }

    @FXML
    private void buscarTicket() {
        String folio = (txtBuscarTicket.getText() != null) ? txtBuscarTicket.getText().trim() : "";
        if (folio.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Folio requerido", "Ingresa el folio de la venta a consultar.");
            return;
        }

        itemsDevolucion.clear();
        folioActual = "";

        String sql = "SELECT Id, Producto, Cantidad, Costo FROM VENTADETALLE WHERE CStr(FOLIO) = ? AND Cantidad > 0";
        try (Connection conn = DriverManager.getConnection("jdbc:ucanaccess://" + RUTA_BD_DISCO.toAbsolutePath());
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    itemsDevolucion.add(new FilaDevolucion(
                            rs.getInt("Id"),
                            rs.getString("Producto"),
                            rs.getInt("Cantidad"),
                            rs.getDouble("Costo")
                    ));
                }
            }

            if (itemsDevolucion.isEmpty()) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sin resultados",
                        "No se encontraron artículos disponibles para devolución en el folio " + folio + ".");
            } else {
                folioActual = folio;
            }
            recalcularResumen();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error de consulta",
                    "No se pudo consultar la venta:\n" + e.getMessage());
        }
    }

    @FXML
    private void marcarDevolucionTotal() {
        if (itemsDevolucion.isEmpty()) {
            return;
        }
        for (FilaDevolucion fila : itemsDevolucion) {
            fila.setCantidadDevolver(fila.getCantidadComprada());
        }
        tablaArticulosDevolucion.refresh();
        recalcularResumen();
    }

    private void recalcularResumen() {
        int totalArticulos = 0;
        double subtotalDev = 0.0;

        for (FilaDevolucion fila : itemsDevolucion) {
            int cant = fila.getCantidadDevolver();
            if (cant > 0) {
                totalArticulos += cant;
                subtotalDev += cant * fila.getCostoUnitario();
            }
        }

        double reembolso = subtotalDev * 1.16;
        lblArticulosDevolver.setText(String.valueOf(totalArticulos));
        lblSubtotalDevuelto.setText(String.format("$ %.2f", subtotalDev));
        lblTotalReembolso.setText(String.format("$ %.2f", reembolso));
    }

    @FXML
    private void procesarDevolucion() {
        if (folioActual.isEmpty() || itemsDevolucion.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin venta cargada", "Primero busca un folio de venta válido.");
            return;
        }

        boolean hayDevolucion = itemsDevolucion.stream().anyMatch(f -> f.getCantidadDevolver() > 0);
        if (!hayDevolucion) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin cantidades",
                    "Indica al menos 1 unidad en la columna 'A DEVOLVER' o pulsa 'Devolver Todo'.");
            return;
        }

        if (!Files.exists(RUTA_BD_DISCO)) {
            mostrarAlerta(Alert.AlertType.ERROR, "Base no encontrada",
                    "No se encontró " + RUTA_BD_DISCO.toAbsolutePath());
            return;
        }

        String motivo = (cmbMotivo.getValue() != null) ? cmbMotivo.getValue() : "No especificado";
        String metodo = (cmbMetodoReembolso.getValue() != null) ? cmbMetodoReembolso.getValue() : "Efectivo";
        String obs = (txtObservaciones.getText() != null) ? txtObservaciones.getText().trim() : "";

        String sqlSumarStock = "UPDATE INVENTARIO SET Existencia = Existencia + ? WHERE Id = ?";
        String sqlActualizarDetalle = "UPDATE VENTADETALLE SET Cantidad = ?, Total = ? WHERE CStr(FOLIO) = ? AND Id = ?";
        String sqlEliminarDetalle = "DELETE FROM VENTADETALLE WHERE CStr(FOLIO) = ? AND Id = ?";

        double totalReembolsado = 0.0;
        StringBuilder detalleTicket = new StringBuilder();

        try (Connection conn = DriverManager.getConnection("jdbc:ucanaccess://" + RUTA_BD_DISCO.toAbsolutePath())) {
            for (FilaDevolucion fila : itemsDevolucion) {
                int cantDev = fila.getCantidadDevolver();
                if (cantDev <= 0) {
                    continue;
                }

                try (PreparedStatement psStock = conn.prepareStatement(sqlSumarStock)) {
                    psStock.setInt(1, cantDev);
                    psStock.setInt(2, fila.getIdProducto());
                    psStock.executeUpdate();
                }

                int restante = fila.getCantidadComprada() - cantDev;
                if (restante <= 0) {
                    try (PreparedStatement psDel = conn.prepareStatement(sqlEliminarDetalle)) {
                        psDel.setString(1, folioActual);
                        psDel.setInt(2, fila.getIdProducto());
                        psDel.executeUpdate();
                    }
                } else {
                    double nuevoTotalFila = restante * fila.getCostoUnitario();
                    try (PreparedStatement psUpd = conn.prepareStatement(sqlActualizarDetalle)) {
                        psUpd.setInt(1, restante);
                        psUpd.setDouble(2, nuevoTotalFila);
                        psUpd.setString(3, folioActual);
                        psUpd.setInt(4, fila.getIdProducto());
                        psUpd.executeUpdate();
                    }
                }

                double montoFila = cantDev * fila.getCostoUnitario() * 1.16;
                totalReembolsado += montoFila;
                detalleTicket.append(String.format(" - %-22s Cant: %d  Reembolso: $%.2f%n",
                        fila.getProducto(), cantDev, montoFila));
            }

            if (RepositorioInventario.estaCargado()) {
                new ServicioInventario().cargarDesdeAccess();
            }

            String comprobante = construirComprobante(folioActual, motivo, metodo, obs, totalReembolsado, detalleTicket.toString());
            guardarComprobanteTxt(comprobante);
            mostrarComprobanteDialogo(comprobante);

            itemsDevolucion.clear();
            folioActual = "";
            txtBuscarTicket.clear();
            txtObservaciones.clear();
            recalcularResumen();

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error en devolución",
                    "No se pudo completar la devolución:\n" + e.getMessage());
        }
    }

    private String construirComprobante(String folio, String motivo, String metodo, String obs,
                                        double totalReembolsado, String detalle) {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        return "========================================\n"
                + "         COMPROBANTE DE DEVOLUCIÓN      \n"
                + "               LA ROSITA                \n"
                + "========================================\n"
                + "Fecha: " + fecha + "\n"
                + "Folio Venta Original: " + folio + "\n"
                + "Motivo: " + motivo + "\n"
                + "Reembolso en: " + metodo + "\n"
                + (obs.isEmpty() ? "" : "Observaciones: " + obs + "\n")
                + "----------------------------------------\n"
                + detalle
                + "----------------------------------------\n"
                + String.format("TOTAL REEMBOLSADO: $ %.2f%n", totalReembolsado)
                + "========================================\n";
    }

    private void guardarComprobanteTxt(String contenido) {
        try {
            File dir = new File("tickets");
            if (!dir.exists()) {
                dir.mkdir();
            }
            String nombre = "tickets/devolucion_"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";
            try (PrintWriter pw = new PrintWriter(new File(nombre))) {
                pw.write(contenido);
            }
        } catch (Exception ignored) {
        }
    }

    private void mostrarComprobanteDialogo(String contenido) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Comprobante de Devolución");
        alerta.setHeaderText("Devolución procesada e inventario actualizado");

        TextArea area = new TextArea(contenido);
        area.setEditable(false);
        area.setStyle("-fx-font-family: monospace;");

        alerta.getDialogPane().setContent(area);
        alerta.setResizable(true);
        alerta.showAndWait();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    public static class FilaDevolucion {
        private final int idProducto;
        private final String producto;
        private final int cantidadComprada;
        private final double costoUnitario;
        private final IntegerProperty cantidadDevolver = new SimpleIntegerProperty(0);

        public FilaDevolucion(int idProducto, String producto, int cantidadComprada, double costoUnitario) {
            this.idProducto = idProducto;
            this.producto = producto;
            this.cantidadComprada = cantidadComprada;
            this.costoUnitario = costoUnitario;
        }

        public int getIdProducto() { return idProducto; }
        public String getProducto() { return producto; }
        public int getCantidadComprada() { return cantidadComprada; }
        public double getCostoUnitario() { return costoUnitario; }
        public int getCantidadDevolver() { return cantidadDevolver.get(); }
        public void setCantidadDevolver(int val) { cantidadDevolver.set(val); }
        public IntegerProperty cantidadDevolverProperty() { return cantidadDevolver; }
    }
}