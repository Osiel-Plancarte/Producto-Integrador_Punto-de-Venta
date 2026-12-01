package aplication.aplicacionpuntoventa.Controlador.Cvista;

import aplication.aplicacionpuntoventa.Modelo.MVenta;
import aplication.aplicacionpuntoventa.Modelo.RepositorioVentas;
import aplication.aplicacionpuntoventa.Modelo.ServicioVentas;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class CVentaReporte implements Initializable {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private DatePicker dpFiltroInicio;
    @FXML private DatePicker dpFiltroFin;
    @FXML private ComboBox<String> cmbCajero;
    @FXML private ComboBox<String> cmbMetodoPago;
    @FXML private Button btnFiltrar;
    @FXML private Button btnExportarPdf;

    @FXML private Label lblVentaBruta;
    @FXML private Label lblGanancia;
    @FXML private Label lblTicketPromedio;
    @FXML private Label lblNumTickets;

    @FXML private TableView<MVenta> tablaReporte;
    @FXML private TableColumn<MVenta, String> colRepFolio;
    @FXML private TableColumn<MVenta, String> colRepFecha;
    @FXML private TableColumn<MVenta, Integer> colTariculo;
    @FXML private TableColumn<MVenta, Double> colRepSubtotal;
    @FXML private TableColumn<MVenta, Double> colRepImpuesto;
    @FXML private TableColumn<MVenta, Double> colRepTotal;
    @FXML private TableColumn<MVenta, Double> colPago;
    @FXML private TableColumn<MVenta, Double> colCambio;

    private final ObservableList<MVenta> listaVentas = RepositorioVentas.getListaCompartida();
    private FilteredList<MVenta> ventasFiltradas;
    private final ServicioVentas servicioVentas = new ServicioVentas();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarColumnas();
        configurarCombos();
        configurarFiltros();
        cargarVentasDesdeBd();

        if (btnFiltrar != null) {
            btnFiltrar.setOnAction(event -> aplicarFiltros());
        }
        if (btnExportarPdf != null) {
            btnExportarPdf.setOnAction(event -> exportarPdf());
        }
    }


    private void configurarColumnas() {
        colRepFolio.setCellValueFactory(new PropertyValueFactory<>("folio"));
        colRepFecha.setCellValueFactory(cellData -> {
            MVenta venta = cellData.getValue();
            String texto = (venta != null && venta.getFechaHora() != null)
                    ? venta.getFechaHora().format(FORMATO_FECHA)
                    : "";
            return new SimpleStringProperty(texto);
        });
        colTariculo.setCellValueFactory(new PropertyValueFactory<>("numArticulos"));
        colRepSubtotal.setCellValueFactory(new PropertyValueFactory<>("subtotal"));
        colRepImpuesto.setCellValueFactory(new PropertyValueFactory<>("impuesto"));
        colRepTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colPago.setCellValueFactory(new PropertyValueFactory<>("pago"));
        colCambio.setCellValueFactory(new PropertyValueFactory<>("cambio"));
    }

    private void configurarCombos() {
        if (cmbCajero != null) {
            cmbCajero.setItems(FXCollections.observableArrayList("Todos", "Caja #1 - Matutino", "Caja #2 - Vespertino"));
            cmbCajero.getSelectionModel().selectFirst();
        }
        if (cmbMetodoPago != null) {
            cmbMetodoPago.setItems(FXCollections.observableArrayList("Todos", "Efectivo", "Tarjeta", "Transferencia"));
            cmbMetodoPago.getSelectionModel().selectFirst();
        }
    }

    public void cargarVentasDesdeBd() {
        try {
            servicioVentas.cargarVentasDesdeAccess();
        } catch (Exception e) {
            e.printStackTrace();
        }
        refrescarReporte();
    }

    public void refrescarReporte() {
        recalcularIndicadores();
        if (tablaReporte != null) {
            tablaReporte.refresh();
        }
    }

    private void configurarFiltros() {
        ventasFiltradas = new FilteredList<>(listaVentas, item -> true);
        SortedList<MVenta> ventasOrdenadas = new SortedList<>(ventasFiltradas);
        ventasOrdenadas.comparatorProperty().bind(tablaReporte.comparatorProperty());
        tablaReporte.setItems(ventasOrdenadas);
    }

    private void aplicarFiltros() {
        LocalDate inicio = (dpFiltroInicio != null) ? dpFiltroInicio.getValue() : null;
        LocalDate fin = (dpFiltroFin != null) ? dpFiltroFin.getValue() : null;

        ventasFiltradas.setPredicate(venta -> {
            if (venta == null) {
                return false;
            }
            if (venta.getFechaHora() != null) {
                LocalDate fechaVenta = venta.getFechaHora().toLocalDate();
                if (inicio != null && fechaVenta.isBefore(inicio)) {
                    return false;
                }
                if (fin != null && fechaVenta.isAfter(fin)) {
                    return false;
                }
            }
            return true;
        });

        recalcularIndicadores();
    }

    private void recalcularIndicadores() {
        double ventaBruta = 0.0;
        double gananciaTotal = 0.0;
        int numTickets = (ventasFiltradas != null) ? ventasFiltradas.size() : 0;

        if (ventasFiltradas != null) {
            for (MVenta venta : ventasFiltradas) {
                ventaBruta += venta.getTotal();
                gananciaTotal += venta.getGananciaEstimada();
            }
        }

        double ticketPromedio = (numTickets > 0) ? (ventaBruta / numTickets) : 0.0;

        if (lblVentaBruta != null) lblVentaBruta.setText(String.format("$ %.2f", ventaBruta));
        if (lblGanancia != null) lblGanancia.setText(String.format("$ %.2f", gananciaTotal));
        if (lblTicketPromedio != null) lblTicketPromedio.setText(String.format("$ %.2f", ticketPromedio));
        if (lblNumTickets != null) lblNumTickets.setText(String.valueOf(numTickets));
    }

    private void exportarPdf() {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Exportar PDF");
        alerta.setHeaderText(null);
        alerta.setContentText("Total de ventas en el reporte actual: " + (ventasFiltradas != null ? ventasFiltradas.size() : 0));
        alerta.showAndWait();
    }
}