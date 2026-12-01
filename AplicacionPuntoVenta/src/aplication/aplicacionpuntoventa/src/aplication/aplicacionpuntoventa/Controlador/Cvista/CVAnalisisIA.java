package aplication.aplicacionpuntoventa.Controlador.Cvista;

import aplication.aplicacionpuntoventa.Modelo.MInventario;
import aplication.aplicacionpuntoventa.Modelo.ServicioAnalisisIA;
import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class CVAnalisisIA implements Initializable {

    @FXML private TextField txtModeloOllama;
    @FXML private Button btnAnalizarIA;
    @FXML private ProgressIndicator progresoIA;
    @FXML private Label lblEstadoIA;
    @FXML private Label lblAlertaStock;

    @FXML private TableView<MInventario> tablaStockCritico;
    @FXML private TableColumn<MInventario, Integer> colCritId;
    @FXML private TableColumn<MInventario, String> colCritProducto;
    @FXML private TableColumn<MInventario, Integer> colCritStock;

    @FXML private TextArea txtResultadoIA;

    private ServicioInventario servicioInventario;
    private ServicioAnalisisIA servicioAnalisisIA;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colCritId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colCritProducto.setCellValueFactory(new PropertyValueFactory<>("producto"));
        colCritStock.setCellValueFactory(new PropertyValueFactory<>("stockActual"));

        servicioAnalisisIA = new ServicioAnalisisIA();
        cargarInventarioCritico();
    }

    private void cargarInventarioCritico() {
        try {
            servicioInventario = new ServicioInventario();
            servicioInventario.cargarDesdeAccess();

            List<MInventario> criticos = servicioInventario.getListaProductos().stream()
                    .filter(p -> p.getStockActual() <= 5)
                    .collect(Collectors.toList());

            tablaStockCritico.setItems(FXCollections.observableArrayList(criticos));
            lblAlertaStock.setText("Productos con stock bajo (≤5): " + criticos.size());
        } catch (Exception e) {
            lblEstadoIA.setText("Error al leer inventario de Access: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void ejecutarAnalisis() {
        cargarInventarioCritico();

        String modelo = (txtModeloOllama.getText() != null && !txtModeloOllama.getText().trim().isEmpty())
                ? txtModeloOllama.getText().trim()
                : "llama3.2";
        String endpoint = "http://localhost:11434/api/chat";

        btnAnalizarIA.setDisable(true);
        progresoIA.setVisible(true);
        lblEstadoIA.setText("Analizando inventario y ventas con Ollama (" + modelo + ")...");
        txtResultadoIA.setText("Procesando datos de Access con el modelo local...\n");

        Task<String> tareaIA = new Task<>() {
            @Override
            protected String call() throws Exception {
                String contextoDatos = servicioAnalisisIA.recopilarResumenDatosAccess(
                        servicioInventario.getListaProductos()
                );
                return servicioAnalisisIA.consultarOllama(endpoint, modelo, contextoDatos);
            }
        };

        tareaIA.setOnSucceeded(e -> {
            progresoIA.setVisible(false);
            btnAnalizarIA.setDisable(false);
            lblEstadoIA.setText("Análisis completado correctamente.");
            txtResultadoIA.setText(tareaIA.getValue());
        });

        tareaIA.setOnFailed(e -> {
            progresoIA.setVisible(false);
            btnAnalizarIA.setDisable(false);
            Throwable ex = tareaIA.getException();
            lblEstadoIA.setText("No se pudo conectar con Ollama.");
            txtResultadoIA.setText(
                    "Error al ejecutar el análisis con Ollama:\n" +
                    (ex != null ? ex.getMessage() : "Error desconocido") + "\n\n" +
                    "Verifica que Ollama esté abierto en tu equipo y que el modelo '" + modelo + "' esté descargado."
            );
        });

        new Thread(tareaIA).start();
    }
}