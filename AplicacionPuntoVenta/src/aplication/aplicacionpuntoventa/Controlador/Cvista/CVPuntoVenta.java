package aplication.aplicacionpuntoventa.Controlador.Cvista;

import aplication.aplicacionpuntoventa.Controlador.CVentaLogica;
import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.MItemCarrito;
import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import aplication.aplicacionpuntoventa.Modelo.ServicioPuntoVenta;
import aplication.aplicacionpuntoventa.Modelo.ServicioVentas;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.File;
import java.io.PrintWriter;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class CVPuntoVenta implements Initializable {

    @FXML private TextField txtEscaner;

    @FXML private TableView<MInventario> tablaCarrito;
    @FXML private TableColumn<MInventario, Integer> colIdInv;
    @FXML private TableColumn<MInventario, String> colProducto;
    @FXML private TableColumn<MInventario, Integer> colExistencias;
    @FXML private TableColumn<MInventario, String> colCategoria;
    @FXML private TableColumn<MInventario, String> colpresentacion;
    @FXML private TableColumn<MInventario, Double> colCosto;
    @FXML private Button btnCancelarVenta;
    @FXML private TextField txtId;
    @FXML private TextField txtCantidad;
    @FXML private Button Agregar;
    @FXML private ListView<MItemCarrito> panel;

    @FXML private Label lblGranTotal;
    @FXML private TextField txtEfectivo;
    @FXML private Label lblCambio;
    @FXML private Button btnCobrar;
    @FXML private Button btnModoDevolucion;
    private CVentaLogica ventaLogica;
    private ServicioPuntoVenta servicioPuntoVenta;
    private ObservableList<MInventario> listaProductos = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ventaLogica = new CVentaLogica();

        configurarColumnas();
        cargarDatos();
        configurarBusqueda();
        configurarListView();

        Agregar.setOnAction(event -> agregarPorIdYCantidad());
        btnCobrar.setOnAction(event -> {
			try {
				procesarCobro();
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		});
        txtEfectivo.textProperty().addListener((obs, viejoVal, nuevoVal) -> calcularCambio());
    }

    private void configurarColumnas() {
        colIdInv.setCellValueFactory(new PropertyValueFactory<>("id"));
        colProducto.setCellValueFactory(new PropertyValueFactory<>("producto"));
        colExistencias.setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        colpresentacion.setCellValueFactory(new PropertyValueFactory<>("presentacion"));
        colCosto.setCellValueFactory(new PropertyValueFactory<>("costo"));
    }

    private void cargarDatos() {
        try {
            ServicioInventario servicioInventario = new ServicioInventario();
            listaProductos = servicioInventario.getListaProductos();
            servicioPuntoVenta = new ServicioPuntoVenta(listaProductos, servicioInventario);
            tablaCarrito.setItems(listaProductos);
        } catch (Exception e) {
            servicioPuntoVenta = new ServicioPuntoVenta(listaProductos, null);
            mostrarAlerta("Error de base de datos", "No se pudo cargar el inventario desde Access: " + e.getMessage());
        }
    }

    private void configurarBusqueda() {
        txtEscaner.textProperty().addListener((observable, valorAntiguo, valorNuevo) ->
                servicioPuntoVenta.aplicarFiltro(valorNuevo)
        );

        SortedList<MInventario> datosOrdenados = new SortedList<>(servicioPuntoVenta.getDatosFiltrados());
        datosOrdenados.comparatorProperty().bind(tablaCarrito.comparatorProperty());
        tablaCarrito.setItems(datosOrdenados);
    }

    private void configurarListView() {
        panel.setItems(ventaLogica.getCarrito());
        panel.setCellFactory(param -> new ListCell<MItemCarrito>() {
            @Override
            protected void updateItem(MItemCarrito item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getDescripcion() + " (Cant: " + item.getCantidad() + ") - $" + item.getSubtotal());
                }
            }
        });
    }

    private void agregarPorIdYCantidad() {
        try {
            String textoId = txtId.getText().trim();
            String textoCantidad = txtCantidad.getText().trim();

            if (textoId.isEmpty()) {
                return;
            }

            int idBuscado = Integer.parseInt(textoId);
            int cantidadDeseada = textoCantidad.isEmpty() ? 1 : Integer.parseInt(textoCantidad);

            if (cantidadDeseada <= 0) {
                return;
            }

            MInventario productoEncontrado = servicioPuntoVenta.buscarProductoPorId(idBuscado);
            if (productoEncontrado == null) {
                mostrarAlerta("No encontrado", "No se encontró ningún producto con ese ID.");
                return;
            }

            ObservableList<MItemCarrito> carrito = ventaLogica.getCarrito();
            int cantidadEnCarritoActual = servicioPuntoVenta.obtenerCantidadEnCarrito(carrito, productoEncontrado);
            int cantidadTotalDeseada = cantidadEnCarritoActual + cantidadDeseada;

            if (productoEncontrado.getStockActual() >= cantidadTotalDeseada) {
                servicioPuntoVenta.agregarProductoACarrito(carrito, productoEncontrado, cantidadDeseada);
                panel.refresh();
                lblGranTotal.setText(String.format("$ %.2f", ventaLogica.calcularTotal()));
                txtId.clear();
                txtCantidad.clear();
            } else {
                mostrarAlerta("Stock insuficiente",
                        "No hay suficiente stock. Stock disponible: " + productoEncontrado.getStockActual()
                                + " (Ya tienes " + cantidadEnCarritoActual + " en el carrito).");
            }
        } catch (NumberFormatException e) {
            mostrarAlerta("Error de formato", "Por favor ingrese valores numéricos válidos en ID y Cantidad.");
        }
    }

    private void calcularCambio() {
        try {
            String textoEfectivo = txtEfectivo.getText().trim();
            if (textoEfectivo.isEmpty()) {
                lblCambio.setText("$ 0.00");
                return;
            }
            double efectivo = Double.parseDouble(textoEfectivo);
            double total = ventaLogica.calcularTotal();
            double cambio = efectivo - total;

            if (cambio >= 0) {
                lblCambio.setText(String.format("$ %.2f", cambio));
            } else {
                lblCambio.setText("$ 0.00 (Falta efectivo)");
            }
        } catch (NumberFormatException e) {
            lblCambio.setText("$ 0.00");
        }
    }
    private void procesarCobro() {
        ObservableList<MItemCarrito> carrito = ventaLogica.getCarrito();
        if (carrito.isEmpty()) {
            mostrarAlerta("Carrito vacío", "No hay productos en el resumen de venta para cobrar.");
            return;
        }

        double total;
        double efectivo;

        try {
            total = ventaLogica.calcularTotal();
            efectivo = Double.parseDouble(txtEfectivo.getText().trim());
        } catch (NumberFormatException e) {
            mostrarAlerta("Error en efectivo", "Por favor ingrese una cantidad de efectivo válida.");
            return;
        }

        if (efectivo < total) {
            mostrarAlerta("Efectivo insuficiente", "El monto recibido es menor al total a pagar.");
            return;
        }

        try {
        	servicioPuntoVenta.descontarExistencias(carrito);

            ServicioVentas servicioVentas = new ServicioVentas();
            servicioVentas.guardarVentaEnAccess(carrito, efectivo, 0.16);

            tablaCarrito.refresh();

            String textoTicketFinal = servicioPuntoVenta.construirTicket(carrito, total, efectivo);
            guardarTicketComoTxt(textoTicketFinal);

            carrito.clear();
            panel.refresh();
            lblGranTotal.setText("$ 0.00");
            txtEfectivo.clear();
            lblCambio.setText("$ 0.00");

            mostrarTicketDialogo(textoTicketFinal);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error en la transacción",
                    "No se pudo completar el cobro o guardar en Access:\n" + e.getMessage());
        }
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.WARNING);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    private void mostrarTicketDialogo(String contenidoTicket) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Ticket de Venta Generado");
        alerta.setHeaderText("¡Cobro exitoso!");

        TextArea textArea = new TextArea(contenidoTicket);
        textArea.setEditable(false);
        textArea.setWrapText(false);
        textArea.setStyle("-fx-font-family: monospace;");

        alerta.getDialogPane().setContent(textArea);
        alerta.setResizable(true);
        alerta.showAndWait();
    }
    @FXML
    private void abrirDevoluciones() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/aplication/aplicacionpuntoventa/Vista/VsubmenuDevolucion.fxml")
            );
            javafx.scene.Parent vistaDevolucion = loader.load();

            if (tablaCarrito != null && tablaCarrito.getScene() != null) {
                javafx.scene.Node nodoPadre = tablaCarrito.getScene().lookup("#PanelPadre");
                if (nodoPadre instanceof javafx.scene.layout.BorderPane panelPadre) {
                    panelPadre.setCenter(vistaDevolucion);
                    return;
                }
            }

            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("Gestión de Devoluciones");
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            if (tablaCarrito != null && tablaCarrito.getScene() != null) {
                stage.initOwner(tablaCarrito.getScene().getWindow());
            }
            stage.setScene(new javafx.scene.Scene(vistaDevolucion));
            stage.showAndWait();

            tablaCarrito.refresh();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error al abrir Devoluciones",
                    "No se pudo cargar VsubmenuDevolucion.fxml:\n" + e.getMessage());
        }
    }

    private void guardarTicketComoTxt(String contenidoTicket) {
        try {
            File directorio = new File("tickets");
            if (!directorio.exists()) {
                directorio.mkdir();
            }

            String nombreArchivo = "tickets/ticket_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";

            try (PrintWriter pw = new PrintWriter(new File(nombreArchivo))) {
                pw.write(contenidoTicket);
                System.out.println("Ticket guardado con éxito en: " + nombreArchivo);
            }
        } catch (Exception e) {
            System.out.println("Error al guardar el ticket en TXT: " + e.getMessage());
        }
    }
    
    @FXML
    private void cancelarVenta() {
        ObservableList<MItemCarrito> carrito = ventaLogica.getCarrito();
        if (carrito.isEmpty()
                && txtId.getText().trim().isEmpty()
                && txtCantidad.getText().trim().isEmpty()
                && txtEfectivo.getText().trim().isEmpty()) {
            return;
        }

        carrito.clear();
        if (panel != null) {
            panel.refresh();
        }
        if (txtId != null) {
            txtId.clear();
        }
        if (txtCantidad != null) {
            txtCantidad.clear();
        }
        if (txtEfectivo != null) {
            txtEfectivo.clear();
        }
        if (lblGranTotal != null) {
            lblGranTotal.setText("$ 0.00");
        }
        if (lblCambio != null) {
            lblCambio.setText("$ 0.00");
        }
    }
}