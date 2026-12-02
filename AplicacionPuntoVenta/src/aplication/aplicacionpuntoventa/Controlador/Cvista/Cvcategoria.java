package aplication.aplicacionpuntoventa.Controlador.Cvista;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;

public class Cvcategoria {

    @FXML
    private BorderPane PanelPadre;

    @FXML
    private TextField txtBuscar;

    @FXML
    private GridPane gridCategorias;

    @FXML
    private Button btnAgregar;

    @FXML
    private Button btnModificar;

    @FXML
    private Button btnEliminar;

    public BorderPane getPanel() {
        return PanelPadre;
    }

    public TextField getTxtBuscar() {
        return txtBuscar;
    }

    public GridPane getGridCategorias() {
        return gridCategorias;
    }

    public Button getagregar() {
        return btnAgregar;
    }

    public Button getModificar() {
        return btnModificar;
    }

    public Button getEliminar() {
        return btnEliminar;
    }
}