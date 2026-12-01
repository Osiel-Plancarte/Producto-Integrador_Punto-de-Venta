package aplication.aplicacionpuntoventa;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class AplicacionPuntoVenta extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/aplication/aplicacionpuntoventa/Vista/Login.fxml")
        );
        Parent root = loader.load();

        stage.setTitle("Acceso al Sistema - La Rosita");
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
    	
        launch(args);
    }
}