package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvagregar;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvcategoria;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvprincipal;
import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.Mcategoria;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class Ccategoria {

    private static final String[] COLORES_ENCABEZADO = {
        "#8C7A6B", "#3D2622", "#5C4033", "#735D4C"
    };

    private final Cvcategoria vista;
    private final Cvprincipal nuevo;
    private final List<Mcategoria> todasLasCategorias = new ArrayList<>();
    private Mcategoria categoriaSeleccionada;

    public Ccategoria(Cvcategoria vista2, Cvprincipal nuevo) {
        this.vista = vista2;
        this.nuevo = nuevo;

        configurarEventos();
        cargarCategoriasDesdeBD();
    }

    private void configurarEventos() {
        if (vista.getagregar() != null) {
            vista.getagregar().setOnAction(e -> MostrarAgregar());
        }
        if (vista.getModificar() != null) {
            vista.getModificar().setOnAction(e -> modificarCategoriaSeleccionada());
        }
        if (vista.getEliminar() != null) {
            vista.getEliminar().setOnAction(e -> eliminarCategoriaSeleccionada());
        }
        if (vista.getTxtBuscar() != null) {
            vista.getTxtBuscar().textProperty().addListener((obs, oldVal, newVal) -> filtrarTarjetas(newVal));
        }
    }

    private Connection conectarAccess() throws SQLException {
        File dbFile = new File("INVENTARIO.accdb");
        if (!dbFile.exists()) {
            dbFile = new File("src/aplication/aplicacionpuntoventa/Resource/INVENTARIO.accdb");
        }
        String url = "jdbc:ucanaccess://" + dbFile.getAbsolutePath();
        return DriverManager.getConnection(url);
    }

    public void cargarCategoriasDesdeBD() {
        todasLasCategorias.clear();
        categoriaSeleccionada = null;

        String sqlCategorias = "SELECT ID_CATEGORIA, NOMBRE FROM CATEGORIA ORDER BY NOMBRE ASC";
        String sqlRespaldoInventario = "SELECT DISTINCT Categoria FROM INVENTARIO WHERE Categoria IS NOT NULL AND TRIM(Categoria) <> '' ORDER BY Categoria ASC";

        try (Connection conn = conectarAccess()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlCategorias);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String nom = rs.getString("NOMBRE");
                    if (nom != null && !nom.trim().isEmpty()) {
                        todasLasCategorias.add(new Mcategoria(
                                rs.getInt("ID_CATEGORIA"),
                                nom.trim(),
                                0
                        ));
                    }
                }
            }

            if (todasLasCategorias.isEmpty()) {
                try (PreparedStatement ps2 = conn.prepareStatement(sqlRespaldoInventario);
                     ResultSet rs2 = ps2.executeQuery()) {
                    int fakeId = 1;
                    while (rs2.next()) {
                        todasLasCategorias.add(new Mcategoria(
                                fakeId++,
                                rs2.getString("Categoria").trim(),
                                0
                        ));
                    }
                }
            }

            for (Mcategoria cat : todasLasCategorias) {
                int total = contarProductosPorCategoria(conn, cat.getIdCategoria(), cat.getNombre());
                cat.setTotalProductos(total);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error de base de datos",
                    "No se pudieron cargar las categorías desde Access:\n" + e.getMessage());
        }

        String filtroActual = vista.getTxtBuscar() != null ? vista.getTxtBuscar().getText() : "";
        filtrarTarjetas(filtroActual);
    }

    private int contarProductosPorCategoria(Connection conn, int idCategoria, String nombreCategoria) {
        int total = 0;

        String sqlInv = "SELECT COUNT(*) AS Total FROM INVENTARIO WHERE UCASE(TRIM(Categoria)) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlInv)) {
            ps.setString(1, nombreCategoria.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    total = rs.getInt("Total");
                }
            }
        } catch (SQLException ignored) {
        }

        if (total == 0) {
            String sqlProd = "SELECT COUNT(*) AS Total FROM PRODUCTO WHERE ID_CATEGORIA = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlProd)) {
                ps.setInt(1, idCategoria);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        total = rs.getInt("Total");
                    }
                }
            } catch (SQLException ignored) {
            }
        }

        return total;
    }

    private List<MInventario> obtenerProductosDeCategoria(String nombreCategoria) throws SQLException {
        List<MInventario> lista = new ArrayList<>();
        String sql = "SELECT Id, Producto, Existencia, Categoria, Presentacion, Costo FROM INVENTARIO WHERE UCASE(TRIM(Categoria)) = ? ORDER BY Producto ASC";

        try (Connection conn = conectarAccess();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nombreCategoria.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new MInventario(
                            rs.getInt("Id"),
                            rs.getString("Producto"),
                            rs.getInt("Existencia"),
                            rs.getString("Categoria"),
                            rs.getString("Presentacion"),
                            rs.getDouble("Costo")
                    ));
                }
            }
        }
        return lista;
    }

    private void mostrarProductosDeCategoria(Mcategoria categoria) {
        if (categoria == null) {
            return;
        }

        try {
            List<MInventario> productos = obtenerProductosDeCategoria(categoria.getNombre());

            Stage ventana = new Stage();
            ventana.setTitle("Productos - " + categoria.getNombre());
            ventana.initModality(Modality.APPLICATION_MODAL);
            if (vista.getGridCategorias() != null && vista.getGridCategorias().getScene() != null) {
                ventana.initOwner(vista.getGridCategorias().getScene().getWindow());
            }

            VBox root = new VBox(12);
            root.setPadding(new Insets(18));
            root.setStyle("-fx-background-color: #F6F1EA;");

            Label lblTitulo = new Label("📁 " + categoria.getNombre());
            lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 20));
            lblTitulo.setTextFill(Color.web("#3D2622"));

            Label lblSubtitulo = new Label("Total de productos encontrados: " + productos.size());
            lblSubtitulo.setFont(Font.font("System", 13));
            lblSubtitulo.setTextFill(Color.web("#8C7A6B"));

            TextField txtFiltroModal = new TextField();
            txtFiltroModal.setPromptText("🔍 Filtrar producto en " + categoria.getNombre() + "...");
            txtFiltroModal.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #8C7A6B; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 6 10;");

            ObservableList<MInventario> observable = FXCollections.observableArrayList(productos);
            FilteredList<MInventario> filtrados = new FilteredList<>(observable, p -> true);

            txtFiltroModal.textProperty().addListener((obs, oldV, newV) -> {
                String q = newV == null ? "" : newV.trim().toLowerCase();
                filtrados.setPredicate(item -> {
                    if (q.isEmpty()) {
                        return true;
                    }
                    String nom = item.getProducto() != null ? item.getProducto().toLowerCase() : "";
                    String pres = item.getPresentacion() != null ? item.getPresentacion().toLowerCase() : "";
                    String idStr = String.valueOf(item.getId());
                    return nom.contains(q) || pres.contains(q) || idStr.contains(q);
                });
            });

            TableView<MInventario> tabla = new TableView<>(filtrados);
            tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            VBox.setVgrow(tabla, Priority.ALWAYS);

            TableColumn<MInventario, Integer> colId = new TableColumn<>("ID");
            colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()).asObject());

            TableColumn<MInventario, String> colNombre = new TableColumn<>("PRODUCTO");
            colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProducto()));

            TableColumn<MInventario, Integer> colStock = new TableColumn<>("EXISTENCIAS");
            colStock.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getStockActual()).asObject());

            TableColumn<MInventario, String> colPres = new TableColumn<>("PRESENTACIÓN");
            colPres.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPresentacion()));

            TableColumn<MInventario, Double> colCosto = new TableColumn<>("COSTO (U)");
            colCosto.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCosto()).asObject());

            tabla.getColumns().addAll(colId, colNombre, colStock, colPres, colCosto);

            root.getChildren().addAll(lblTitulo, lblSubtitulo, txtFiltroModal, tabla);
            ventana.setScene(new Scene(root, 760, 480));
            ventana.showAndWait();

        } catch (SQLException e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al consultar productos",
                    "No se pudieron cargar los productos de " + categoria.getNombre() + ":\n" + e.getMessage());
        }
    }

    private void filtrarTarjetas(String texto) {
        String filtro = texto == null ? "" : texto.trim().toLowerCase();
        List<Mcategoria> filtradas = new ArrayList<>();

        for (Mcategoria cat : todasLasCategorias) {
            String nombre = cat.getNombre() == null ? "" : cat.getNombre().toLowerCase();
            if (filtro.isEmpty() || nombre.contains(filtro)) {
                filtradas.add(cat);
            }
        }

        renderizarTarjetas(filtradas);
    }

    private void renderizarTarjetas(List<Mcategoria> categorias) {
        GridPane grid = vista.getGridCategorias();
        if (grid == null) {
            return;
        }

        grid.getChildren().clear();

        if (categorias.isEmpty()) {
            Label vacio = new Label("No hay categorías registradas que coincidan.");
            vacio.setTextFill(Color.web("#3D2622"));
            vacio.setFont(Font.font("System", FontWeight.BOLD, 15));
            grid.add(vacio, 0, 0);
            return;
        }

        int columnas = 2;
        for (int i = 0; i < categorias.size(); i++) {
            Mcategoria cat = categorias.get(i);
            String colorEncabezado = COLORES_ENCABEZADO[i % COLORES_ENCABEZADO.length];
            VBox tarjeta = crearTarjetaCategoria(cat, colorEncabezado);

            int col = i % columnas;
            int fila = i / columnas;
            grid.add(tarjeta, col, fila);
        }
    }

    private VBox crearTarjetaCategoria(Mcategoria categoria, String colorHeader) {
        VBox tarjeta = new VBox();
        tarjeta.setCursor(Cursor.HAND);
        boolean seleccionada = categoriaSeleccionada != null
                && categoriaSeleccionada.getIdCategoria() == categoria.getIdCategoria();

        tarjeta.setStyle(seleccionada
                ? "-fx-background-color: #FFFFFF; -fx-border-color: #3D2622; -fx-border-width: 2.5; -fx-border-radius: 12; -fx-background-radius: 12;"
                : "-fx-background-color: #FFFFFF; -fx-border-color: #E6DFD3; -fx-border-width: 1; -fx-border-radius: 12; -fx-background-radius: 12;");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPrefHeight(80.0);
        header.setPadding(new Insets(0, 20, 0, 20));
        header.setStyle("-fx-background-color: " + colorHeader + "; -fx-background-radius: 10 10 0 0;");

        Label lblNombre = new Label("📁 " + categoria.getNombre());
        lblNombre.setTextFill(Color.WHITE);
        lblNombre.setFont(Font.font("System", FontWeight.BOLD, 18));

        Region espaciador = new Region();
        HBox.setHgrow(espaciador, Priority.ALWAYS);

        VBox contadorBox = new VBox();
        contadorBox.setAlignment(Pos.CENTER_RIGHT);

        Label lblNumero = new Label(String.valueOf(categoria.getTotalProductos()));
        lblNumero.setTextFill(Color.WHITE);
        lblNumero.setFont(Font.font("System", FontWeight.BOLD, 20));

        Label lblSub = new Label("Productos");
        lblSub.setTextFill(Color.web("#EFE8DD"));
        lblSub.setFont(Font.font("System", 12));

        contadorBox.getChildren().addAll(lblNumero, lblSub);
        header.getChildren().addAll(lblNombre, espaciador, contadorBox);

        VBox cuerpo = new VBox(5);
        cuerpo.setPadding(new Insets(12, 16, 12, 16));
        Label lblId = new Label("ID Categoría: #" + categoria.getIdCategoria());
        lblId.setTextFill(Color.web("#3D2622"));
        lblId.setFont(Font.font("System", 13));
        cuerpo.getChildren().add(lblId);

        tarjeta.getChildren().addAll(header, cuerpo);

        tarjeta.setOnMouseClicked(e -> {
            categoriaSeleccionada = categoria;
            String filtroActual = vista.getTxtBuscar() != null ? vista.getTxtBuscar().getText() : "";
            filtrarTarjetas(filtroActual);
            mostrarProductosDeCategoria(categoria);
        });

        return tarjeta;
    }

    private void modificarCategoriaSeleccionada() {
        if (categoriaSeleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona una categoría",
                    "Haz clic sobre una tarjeta de categoría antes de modificarla.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog(categoriaSeleccionada.getNombre());
        dialog.setTitle("Modificar Categoría");
        dialog.setHeaderText("Editando categoría #" + categoriaSeleccionada.getIdCategoria());
        dialog.setContentText("Nuevo nombre:");

        Optional<String> resultado = dialog.showAndWait();
        if (resultado.isPresent() && !resultado.get().trim().isEmpty()) {
            String nuevoNombre = resultado.get().trim();
            String sql = "UPDATE CATEGORIA SET NOMBRE = ? WHERE ID_CATEGORIA = ?";

            try (Connection conn = conectarAccess();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, nuevoNombre);
                ps.setInt(2, categoriaSeleccionada.getIdCategoria());
                ps.executeUpdate();
                cargarCategoriasDesdeBD();
            } catch (SQLException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al modificar",
                        "No se pudo actualizar la categoría:\n" + e.getMessage());
            }
        }
    }

    private void eliminarCategoriaSeleccionada() {
        if (categoriaSeleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona una categoría",
                    "Haz clic sobre una tarjeta de categoría antes de eliminarla.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Eliminar Categoría");
        confirmacion.setHeaderText("¿Eliminar \"" + categoriaSeleccionada.getNombre() + "\"?");
        confirmacion.setContentText("Esta acción eliminará el registro de la tabla CATEGORIA.");

        Optional<ButtonType> opcion = confirmacion.showAndWait();
        if (opcion.isPresent() && opcion.get() == ButtonType.OK) {
            String sql = "DELETE FROM CATEGORIA WHERE ID_CATEGORIA = ?";
            try (Connection conn = conectarAccess();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, categoriaSeleccionada.getIdCategoria());
                ps.executeUpdate();
                cargarCategoriasDesdeBD();
            } catch (SQLException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar",
                        "No se pudo eliminar la categoría (verifica si tiene productos asociados):\n" + e.getMessage());
            }
        }
    }

    private void MostrarAgregar() {
        File archivo = new File("/aplicacionpuntoventa/Vista/Agregar.fxml");
        if (archivo.exists()) {
            System.out.println("El archivo existe");
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/aplicacionpuntoventa/Vista/Agregar.fxml"));
            Parent vistaAgregare = loader.load();
            Cvagregar vistagregar = loader.getController();
            CAgregar controlador = new CAgregar(vistagregar, nuevo, vista);
            nuevo.getPanelhijo().setCenter(vistaAgregare);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}