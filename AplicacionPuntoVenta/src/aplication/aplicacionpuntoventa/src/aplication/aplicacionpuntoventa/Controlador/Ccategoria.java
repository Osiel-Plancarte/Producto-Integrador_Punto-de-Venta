
package aplication.aplicacionpuntoventa.Controlador;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvagregar;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvcategoria;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvprincipal;
import java.io.File;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;

public class Ccategoria {
    private Cvcategoria vista;
    private Cvprincipal nuevo;
        public Ccategoria (Cvcategoria vista2, Cvprincipal nuevo){
        this.vista = vista2;
        this.nuevo=nuevo;
        vista.getagregar().setOnAction(e -> MostrarAgregar());
    }
    private void MostrarAgregar() {
			File archivo = new File("/aplicacionpuntoventa/Vista/Agregar.fxml");
			if (archivo.exists() )
					System.out.println("El archivo existe");
			try {				   
                                FXMLLoader loader = new FXMLLoader(getClass().getResource("/aplicacionpuntoventa/Vista/Agregar.fxml"));
				Parent vistaAgregare =  loader.load();
                                Cvagregar vistagregar = loader.getController();
				CAgregar controlador = new CAgregar(vistagregar ,nuevo,vista);
                                nuevo.getPanelhijo().setCenter(vistaAgregare);
			} catch (IOException e) {
				e.printStackTrace();
                        }
		}
        
        
    
    
}