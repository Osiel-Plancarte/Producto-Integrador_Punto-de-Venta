package aplication.aplicacionpuntoventa.Controlador.Cvista;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class Cvprincipal {
    @FXML 
    private Button btnCategorias;
    @FXML 
    private Button btnSalir;
    @FXML
    private Button btnInventario;
    @FXML
    private Button btnPuntoVenta;
    @FXML
    private Button btnReportes;
    @FXML
    private BorderPane PanelPadre;
    @FXML
    private Button btnAnalisisIA;
   
    @FXML
    private Label lblFecha;
    @FXML
    private Label lblHora;

    private List<Button> botonesMenu;

    @FXML
    public void initialize() {
        // Inicializar reloj y fecha en tiempo real
        iniciarReloj();

        botonesMenu = Arrays.asList(btnCategorias, btnInventario, btnPuntoVenta, btnReportes, btnAnalisisIA);

        for (Button btn : botonesMenu) {
            btn.setOnAction(e -> marcarBotonActivo(btn));
        }
    }

    private void iniciarReloj() {
        DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter formatoHora = DateTimeFormatter.ofPattern("hh:mm:ss a");

        Timeline reloj = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalDateTime ahora = LocalDateTime.now();
            lblFecha.setText(ahora.format(formatoFecha));
            lblHora.setText(ahora.format(formatoHora));
        }));
        reloj.setCycleCount(Animation.INDEFINITE);
        reloj.play();
    }

    public void marcarBotonActivo(Button botonSeleccionado) {
        for (Button btn : botonesMenu) {
            btn.getStyleClass().remove("boton-menu-activo");
        }
        if (botonSeleccionado != null && !botonSeleccionado.getStyleClass().contains("boton-menu-activo")) {
            botonSeleccionado.getStyleClass().add("boton-menu-activo");
        }
    }

    public Button getCategorias(){
        return btnCategorias;
    }
    public Button getRventas(){
        return btnReportes;
    }
    public Button getPVenta(){
        return btnPuntoVenta;
    }
    public Button getInventario(){
        return btnInventario;
    }
    
    public Button getSalir(){
        return btnSalir;
    }
    public BorderPane getPanelhijo() {
        return PanelPadre;
    }
    
    public Button getAnalisisIA() {
        return btnAnalisisIA;
    }
}