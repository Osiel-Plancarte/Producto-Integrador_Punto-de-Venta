package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import java.net.URL;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.stage.Modality;
import javafx.stage.Stage;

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
    @FXML private Button btnAnadir;
    @FXML private Button btnEliminar;
    @FXML private Button btnModificar;

    private ServicioInventario servicioInventario;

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
    private void modificarProducto() {
        MInventario seleccionado = tablaInventario.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Alert alerta = new Alert(Alert.AlertType.WARNING);
            alerta.setTitle("Sin selección");
            alerta.setHeaderText(null);
            alerta.setContentText("Selecciona un producto de la tabla para modificarlo.");
            alerta.showAndWait();
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Modificar Producto");
        dialog.setHeaderText("Editando: " + seleccionado.getProducto() + " (ID: " + seleccionado.getId() + ")");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField txtExistencia = new TextField(String.valueOf(seleccionado.getStockActual()));
        TextField txtCosto = new TextField(String.valueOf(seleccionado.getCosto()));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.add(new Label("Existencias:"), 0, 0);
        grid.add(txtExistencia, 1, 0);
        grid.add(new Label("Costo (U):"), 0, 1);
        grid.add(txtCosto, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> resultado = dialog.showAndWait();
        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            try {
                int nuevaExistencia = Integer.parseInt(txtExistencia.getText().trim());
                double nuevoCosto = Double.parseDouble(txtCosto.getText().trim().replace(",", "."));

                if (nuevaExistencia < 0 || nuevoCosto < 0) {
                    throw new NumberFormatException("Valores negativos no permitidos");
                }

                servicioInventario.actualizarProductoEnAccess(
                        seleccionado.getId(),
                        nuevaExistencia,
                        nuevoCosto
                );

                recargarInventario();
                tablaInventario.refresh();

                Alert ok = new Alert(Alert.AlertType.INFORMATION);
                ok.setTitle("Actualizado");
                ok.setHeaderText(null);
                ok.setContentText("Producto actualizado correctamente.");
                ok.showAndWait();
            } catch (NumberFormatException ex) {
                Alert error = new Alert(Alert.AlertType.ERROR);
                error.setTitle("Datos inválidos");
                error.setHeaderText(null);
                error.setContentText("Ingresa números válidos (existencia entera y costo numérico).");
                error.showAndWait();
            } catch (Exception e) {
                e.printStackTrace();
                Alert error = new Alert(Alert.AlertType.ERROR);
                error.setTitle("Error al actualizar");
                error.setHeaderText(null);
                error.setContentText("No se pudo actualizar en Access: " + e.getMessage());
                error.showAndWait();
            }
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

        if (tablaInventario != null) {
            tablaInventario.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && tablaInventario.getSelectionModel().getSelectedItem() != null) {
                    modificarProducto();
                }
            });
        }

        try {
            servicioInventario = new ServicioInventario();
            configurarBusqueda();
            recargarInventario();
        } catch (SQLException e) {
            System.err.println("Error al inicializar ServicioInventario: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void imprimir() {
        try {
            java.util.List<String> opciones = new java.util.ArrayList<>();
            opciones.add("TODAS (Inventario General)");
            servicioInventario.getListaProductos().stream()
                    .map(MInventario::getCategoria)
                    .filter(c -> c != null && !c.isBlank())
                    .distinct()
                    .sorted()
                    .forEach(opciones::add);

            javafx.scene.control.ChoiceDialog<String> dialogo = new javafx.scene.control.ChoiceDialog<>(opciones.get(0), opciones);
            dialogo.setTitle("Filtro de Consulta - JasperReports");
            dialogo.setHeaderText("Seleccione el tipo de reporte de inventario");
            dialogo.setContentText("Reporte:");

            java.util.Optional<String> seleccion = dialogo.showAndWait();
            if (seleccion.isEmpty()) return;

            String categoriaParam = seleccion.get().startsWith("TODAS") ? "TODAS" : seleccion.get();

            javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
            fileChooser.setTitle("Guardar Reporte de Inventario en PDF");
            fileChooser.setInitialFileName("Reporte_Inventario_" + categoriaParam.replaceAll("\\s+", "_") + ".pdf");
            fileChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Archivo PDF (*.pdf)", "*.pdf"));

            java.io.File archivoPdf = fileChooser.showSaveDialog(tablaInventario.getScene().getWindow());
            String rutaPdf = (archivoPdf != null) ? archivoPdf.getAbsolutePath() : null;

            servicioInventario.generarReporteInventario(categoriaParam, rutaPdf);

            if (archivoPdf != null) {
                Alert ok = new Alert(Alert.AlertType.INFORMATION);
                ok.setTitle("PDF Generado");
                ok.setHeaderText(null);
                ok.setContentText("Reporte exportado correctamente a:\n" + archivoPdf.getAbsolutePath());
                ok.showAndWait();
            }
        } catch (Throwable t) {
            Throwable raiz = t;
            while (raiz.getCause() != null) {
                raiz = raiz.getCause();
            }
            raiz.printStackTrace();
            Alert err = new Alert(Alert.AlertType.ERROR);
            err.setTitle("Error en JasperReports");
            err.setHeaderText("Causa real del error");
            err.setContentText(raiz.toString());
            err.showAndWait();
        }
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