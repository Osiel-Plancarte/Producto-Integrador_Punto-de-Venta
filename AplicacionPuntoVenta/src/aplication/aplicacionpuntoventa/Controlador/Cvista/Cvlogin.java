package aplication.aplicacionpuntoventa.Controlador.Cvista;

import aplication.aplicacionpuntoventa.Controlador.ControladorPuntoVenta;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class Cvlogin {

    @FXML
    private TextField txtUsuario;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private Label lblError;

    @FXML
    private Button btnIngresar;

    @FXML
    private void handleIngresar(ActionEvent event) {
        String usuarioIngresado = txtUsuario.getText().trim();
        String passwordIngresado = txtPassword.getText().trim();

        if (usuarioIngresado.isEmpty() || passwordIngresado.isEmpty()) {
            lblError.setText("Por favor complete todos los campos.");
            return;
        }

        if (validarUsuarioCSV(usuarioIngresado, passwordIngresado)) {
            abrirPantallaPrincipal();
        } else {
            lblError.setText("Usuario o contraseña incorrectos.");
        }
    }

    private boolean validarUsuarioCSV(String usuario, String password) {
        // Ruta absoluta desde la raíz de resources (src)
        String rutaCSV = "/aplication/aplicacionpuntoventa/Resource/usuarios.csv";

        try (InputStream inputStream = getClass().getResourceAsStream(rutaCSV)) {
            if (inputStream == null) {
                System.err.println("❌ ERROR: No se encontró el CSV en: " + rutaCSV);
                lblError.setText("Error: No se encontró el archivo usuarios.csv");
                return false;
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"));
            String linea;
            boolean primeraLinea = true;

            while ((linea = reader.readLine()) != null) {
                linea = linea.replace("\uFEFF", "").trim();
                if (linea.isEmpty()) {
                    continue;
                }

                // Omitir fila de encabezados si contiene "usuario"
                if (primeraLinea) {
                    primeraLinea = false;
                    if (linea.toLowerCase().contains("usuario")) {
                        continue;
                    }
                }

                // Soporta delimitador por coma (,) o punto y coma (;)
                String[] datos = linea.split("[,;]");
                if (datos.length >= 2) {
                    String userCSV = datos[0].trim();
                    String passCSV = datos[1].trim();

                    if (userCSV.equalsIgnoreCase(usuario) && passCSV.equals(password)) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            lblError.setText("Error al leer el archivo de usuarios.");
            e.printStackTrace();
        }
        return false;
    }

    private void abrirPantallaPrincipal() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/aplication/aplicacionpuntoventa/Vista/Vprincipal.fxml")
            );
            Parent root = loader.load();
            Cvprincipal vista = loader.getController();

            new ControladorPuntoVenta(vista);

            Stage stagePrincipal = new Stage();
            stagePrincipal.setTitle("Sistema Punto de Venta - La Rosita");
            stagePrincipal.setScene(new Scene(root));
            stagePrincipal.setMaximized(true);
            stagePrincipal.show();

            Stage stageLogin = (Stage) btnIngresar.getScene().getWindow();
            stageLogin.close();

        } catch (Exception e) {
            lblError.setText("Error al cargar la pantalla principal.");
            e.printStackTrace();
        }
    }
}