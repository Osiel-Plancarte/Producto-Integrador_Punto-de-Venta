package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Modelo.ServicioInventario;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class CAgregarProducto {

    @FXML private TextField txtProveedor;
    @FXML private TextField txtProducto;
    @FXML private TextField txtCategoria;
    @FXML private TextField txtPresentacion;
    @FXML private TextField txtExistencia;
    @FXML private TextField txtCosto;
    @FXML private Button btnCancelar;
    @FXML private Button btnGuardar;

    private ServicioInventario servicioInventario;
    private boolean guardadoExitoso = false;

    public void setServicioInventario(ServicioInventario servicioInventario) {
        this.servicioInventario = servicioInventario;
    }

    public boolean isGuardadoExitoso() {
        return guardadoExitoso;
    }

    @FXML
    private void handleGuardar() {
        String proveedor = textoLimpio(txtProveedor);
        String producto = textoLimpio(txtProducto);
        String categoria = textoLimpio(txtCategoria);
        String presentacion = textoLimpio(txtPresentacion);
        String existenciaTexto = textoLimpio(txtExistencia);
        String costoTexto = textoLimpio(txtCosto);

        if (producto.isEmpty() || categoria.isEmpty() || presentacion.isEmpty()
                || existenciaTexto.isEmpty() || costoTexto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Completa Producto, Categoría, Presentación, Existencia y Costo.");
            return;
        }

        int existencia;
        double costo;
        try {
            existencia = Integer.parseInt(existenciaTexto);
            costo = Double.parseDouble(costoTexto.replace(",", "."));
            if (existencia < 0 || costo < 0) {
                mostrarAlerta(Alert.AlertType.WARNING, "Valores inválidos",
                        "La existencia y el costo no pueden ser negativos.");
                return;
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Formato numérico inválido",
                    "Existencia debe ser un número entero y Costo un número válido.");
            return;
        }

        try {
            if (servicioInventario == null) {
                servicioInventario = new ServicioInventario();
            }
            // Si en tu tabla PRODUCTOS también guardas Proveedor, agrega la columna en el INSERT de ServicioInventario
            servicioInventario.insertarProductoEnAccess(producto, existencia, categoria, presentacion, costo);
            guardadoExitoso = true;
            cerrarVentana();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar",
                    "No se pudo guardar el producto en Access: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancelar() {
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    private String textoLimpio(TextField campo) {
        return (campo != null && campo.getText() != null) ? campo.getText().trim() : "";
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}