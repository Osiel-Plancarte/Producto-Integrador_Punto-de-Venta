package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.ResourceBundle;

public class CInventario implements Initializable {

    @FXML private Button imprimir;
    @FXML private TextField txtBuscarInventario;
    @FXML private TableView<MInventario> tablaInventario;
    @FXML private TableColumn<MInventario, Integer> colIdInv;
    @FXML private TableColumn<MInventario, String> colProducto;
    @FXML private TableColumn<MInventario, Integer> colExistencias;
    @FXML private TableColumn<MInventario, String> colCategoria;
    @FXML private TableColumn<MInventario, String> colpresentacion;
    @FXML private TableColumn<MInventario, Double> colCosto;


    private ServicioInventario servicioInventario;
    @FXML private Button btnAnadir;
    @FXML private Button btnEliminar;

    @FXML
    private void abrirAgregar() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/aplication/aplicacionpuntoventa/Vista/agregar.fxml")
            );
            Parent root = loader.load();

            CAgregar controller = loader.getController();
            controller.setServicioInventario(servicioInventario);

            Stage dialog = new Stage();
            dialog.setTitle("Agregar Producto");
            dialog.initModality(Modality.APPLICATION_MODAL);
            if (tablaInventario != null && tablaInventario.getScene() != null) {
                dialog.initOwner(tablaInventario.getScene().getWindow());
            }
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            if (controller.isGuardadoExitoso()) {
                recargarInventario();
                tablaInventario.refresh();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("No se pudo abrir agregar.fxml: " + e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    private void eliminarProducto() {
        MInventario seleccionado = tablaInventario.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Alert alerta = new Alert(Alert.AlertType.WARNING);
            alerta.setTitle("Sin selección");
            alerta.setHeaderText(null);
            alerta.setContentText("Selecciona un producto de la tabla para eliminarlo.");
            alerta.showAndWait();
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText(null);
        confirmacion.setContentText("¿Deseas eliminar \"" + seleccionado.getProducto() + "\" (ID: " + seleccionado.getId() + ") del inventario?");

        confirmacion.showAndWait().ifPresent(respuesta -> {
            if (respuesta == ButtonType.OK) {
                try {
                    servicioInventario.eliminarProductoEnAccess(seleccionado.getId());
                    tablaInventario.refresh();
                } catch (Exception e) {
                    e.printStackTrace();
                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Error al eliminar");
                    error.setHeaderText(null);
                    error.setContentText("No se pudo eliminar de Access: " + e.getMessage());
                    error.showAndWait();
                }
            }
        });
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colIdInv.setCellValueFactory(new PropertyValueFactory<>("id"));
        colProducto.setCellValueFactory(new PropertyValueFactory<>("producto"));
        colExistencias.setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        colpresentacion.setCellValueFactory(new PropertyValueFactory<>("presentacion"));
        colCosto.setCellValueFactory(new PropertyValueFactory<>("costo"));

        try {
            servicioInventario = new ServicioInventario();
            configurarBusqueda();
            recargarInventario();
        } catch (SQLException e) {
            System.err.println("Error al inicializar ServicioInventario: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    }

    @FXML
    private void imprimir() {
        ObservableList<MInventario> itemsTabla = tablaInventario.getItems();
        if (itemsTabla == null || itemsTabla.isEmpty()) {
            Alert alerta = new Alert(Alert.AlertType.WARNING);
            alerta.setTitle("Inventario vacío");
            alerta.setHeaderText(null);
            alerta.setContentText("No hay productos en la tabla para generar el PDF.");
            alerta.showAndWait();
            return;
        }

        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(tablaInventario.getScene().getWindow())) {
            PageLayout layout = job.getJobSettings().getPageLayout();
            double anchoUtil = layout.getPrintableWidth();
            double altoUtil = layout.getPrintableHeight();

            DecimalFormat df = new DecimalFormat("$#,##0.00");
            String fechaEmision = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

            TextFlow paginaActual = crearPaginaBase(anchoUtil);

            Text titulo = new Text("LA ROSITA - REPORTE GENERAL DE INVENTARIO\n");
            titulo.setFont(Font.font("Consolas", FontWeight.BOLD, 13));

            Text subtitulo = new Text(
                "Fecha de emisión: " + fechaEmision + "   |   Total de productos listados: " + itemsTabla.size() + "\n" +
                "========================================================================================\n" +
                String.format("%-4s %-32s %6s  %-14s %-10s %12s\n", "ID", "PRODUCTO", "EXIST.", "CATEGORÍA", "PRES.", "COSTO (U)") +
                "----------------------------------------------------------------------------------------\n"
            );
            subtitulo.setFont(Font.font("Consolas", FontWeight.BOLD, 8.5));

            paginaActual.getChildren().addAll(titulo, subtitulo);

            int totalUnidades = 0;
            double valorTotalInventario = 0.0;

            for (MInventario item : itemsTabla) {
                int existencias = item.getStockActual();
                double costo = item.getCosto();
                totalUnidades += existencias;
                valorTotalInventario += (existencias * costo);

                String prod = item.getProducto() != null ? item.getProducto() : "";
                if (prod.length() > 31) prod = prod.substring(0, 28) + "...";

                String cat = item.getCategoria() != null ? item.getCategoria() : "";
                if (cat.length() > 13) cat = cat.substring(0, 13);

                String pres = item.getPresentacion() != null ? item.getPresentacion() : "";
                if (pres.length() > 9) pres = pres.substring(0, 9);

                String linea = String.format(
                    "%-4d %-32s %6d  %-14s %-10s %12s\n",
                    item.getId(),
                    prod,
                    existencias,
                    cat,
                    pres,
                    df.format(costo)
                );

                Text tFila = new Text(linea);
                tFila.setFont(Font.font("Consolas", FontWeight.NORMAL, 8.5));

                paginaActual.getChildren().add(tFila);
                paginaActual.applyCss();
                paginaActual.layout();

                if (paginaActual.prefHeight(anchoUtil) > altoUtil && paginaActual.getChildren().size() > 2) {
                    paginaActual.getChildren().remove(tFila);
                    job.printPage(paginaActual);

                    paginaActual = crearPaginaBase(anchoUtil);
                    Text headerCont = new Text(
                        "LA ROSITA - REPORTE DE INVENTARIO (Continuación)\n" +
                        String.format("%-4s %-32s %6s  %-14s %-10s %12s\n", "ID", "PRODUCTO", "EXIST.", "CATEGORÍA", "PRES.", "COSTO (U)") +
                        "----------------------------------------------------------------------------------------\n"
                    );
                    headerCont.setFont(Font.font("Consolas", FontWeight.BOLD, 8.5));
                    paginaActual.getChildren().addAll(headerCont, tFila);
                }
            }

            Text tResumen = new Text(
                "========================================================================================\n" +
                String.format("TOTAL PRODUCTOS: %d   |   UNIDADES EN EXISTENCIA: %d   |   VALOR TOTAL: %s\n",
                        itemsTabla.size(), totalUnidades, df.format(valorTotalInventario))
            );
            tResumen.setFont(Font.font("Consolas", FontWeight.BOLD, 9));
            paginaActual.getChildren().add(tResumen);

            if (!paginaActual.getChildren().isEmpty()) {
                job.printPage(paginaActual);
            }
            job.endJob();
        }
    }

    private TextFlow crearPaginaBase(double anchoUtil) {
        TextFlow tf = new TextFlow();
        tf.setPrefWidth(anchoUtil);
        tf.setMaxWidth(anchoUtil);
        tf.setLineSpacing(2.5);
        return tf;
    }

    public void recargarInventario() throws Exception {
        try {
            servicioInventario.cargarDesdeAccess();
        } catch (SQLException e) {
            System.err.println("Error al cargar desde Access: " + e.getMessage());
        }
    }

    private void configurarBusqueda() {
        txtBuscarInventario.textProperty().addListener((observable, valorAntiguo, valorNuevo) ->
                servicioInventario.aplicarFiltro(valorNuevo)
        );

        SortedList<MInventario> datosOrdenados = new SortedList<>(servicioInventario.getDatosFiltrados());
        datosOrdenados.comparatorProperty().bind(tablaInventario.comparatorProperty());
        tablaInventario.setItems(datosOrdenados);
    }

    public ObservableList<MInventario> getListaProductos() {
        return servicioInventario.getListaProductos();
    }
}