
package aplication.aplicacionpuntoventa.Controlador.Cvista;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
public class Cvcategoria {
    @FXML 
    private Button btnAgregar;
    @FXML 
    private Button btnModificar;
    private BorderPane PanelPadre;
    public Button getagregar(){
           return btnAgregar;
    }
    public Button getModificar(){
           return btnModificar;
    }

    public BorderPane getPanel() {
        return PanelPadre; // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }
}
