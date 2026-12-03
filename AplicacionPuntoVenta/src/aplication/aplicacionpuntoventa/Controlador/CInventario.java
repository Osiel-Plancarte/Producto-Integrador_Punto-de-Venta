package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class CInventario implements Initializable {

    @FXML private Button imprimir;
    @FXML private TextField txtBuscarInventario;
    @FXML private TableView<MInventario> tablaInventario;
    @FXML private TableColumn<MInventario, Integer> colIdInv;
    @FXML private TableColumn<MInventario, String> colImagen;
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
                    getClass().getResource("/aplication/aplicacionpuntoventa/Vista/Agregar.fxml")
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
            alert.setContentText("No se pudo abrir Agregar.fxml: " + e.getMessage());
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

        final String[] imagenElegida = { seleccionado.getImagen() };
        ImageView preview = new ImageView(cargarImagenProducto(imagenElegida[0], 56));
        preview.setFitWidth(56);
        preview.setFitHeight(56);
        preview.setPreserveRatio(true);

        Button btnCambiarImg = new Button("📷 Cambiar Imagen");
        btnCambiarImg.setStyle("-fx-background-color: #8C7A6B; -fx-text-fill: white; -fx-background-radius: 6; -fx-font-weight: bold;");
        btnCambiarImg.setOnAction(ev -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Seleccionar nueva imagen");
            fc.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Imágenes (*.png, *.jpg, *.jpeg)", "*.png", "*.jpg", "*.jpeg")
            );
            File archivo = fc.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (archivo != null) {
                try {
                    Path carpetaImg = Paths.get(System.getProperty("user.home"), "AplicacionPuntoVenta", "imagenes");
                    Files.createDirectories(carpetaImg);
                    String nombreUnico = System.currentTimeMillis() + "_" + archivo.getName().replaceAll("\\s+", "_");
                    Path destino = carpetaImg.resolve(nombreUnico);
                    Files.copy(archivo.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);

                    imagenElegida[0] = nombreUnico;
                    preview.setImage(new Image(destino.toUri().toString(), 56, 56, true, true));
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        HBox boxImagen = new HBox(10, btnCambiarImg, preview);
        boxImagen.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.add(new Label("Existencias:"), 0, 0);
        grid.add(txtExistencia, 1, 0);
        grid.add(new Label("Costo (U):"), 0, 1);
        grid.add(txtCosto, 1, 1);
        grid.add(new Label("Imagen:"), 0, 2);
        grid.add(boxImagen, 1, 2);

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
                servicioInventario.actualizarImagenProductoEnAccess(
                        seleccionado.getId(),
                        imagenElegida[0]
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

        if (colImagen != null) {
            colImagen.setCellValueFactory(new PropertyValueFactory<>("imagen"));
            colImagen.setCellFactory(col -> new TableCell<>() {
                private final ImageView iv = new ImageView();
                {
                    iv.setFitWidth(38);
                    iv.setFitHeight(38);
                    iv.setPreserveRatio(true);
                }

                @Override
                protected void updateItem(String nombreImg, boolean empty) {
                    super.updateItem(nombreImg, empty);
                    if (empty) {
                        setGraphic(null);
                        return;
                    }
                    Image img = cargarImagenProducto(nombreImg, 38);
                    if (img != null) {
                        iv.setImage(img);
                        setGraphic(iv);
                    } else {
                        setGraphic(null);
                    }
                }
            });
        }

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

    private Image cargarImagenProducto(String nombreImg, int size) {
        try {
            if (nombreImg != null && !nombreImg.isBlank() && !"sin_imagen.png".equalsIgnoreCase(nombreImg)) {
                Path ruta = Paths.get(System.getProperty("user.home"), "AplicacionPuntoVenta", "imagenes", nombreImg);
                if (Files.exists(ruta)) {
                    return new Image(ruta.toUri().toString(), size, size, true, true);
                }
            }
            InputStream def = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/sin_imagen.png");
            if (def != null) {
                return new Image(def, size, size, true, true);
            }
        } catch (Exception ignored) {
        }
        return null;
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