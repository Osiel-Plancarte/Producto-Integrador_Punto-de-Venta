
package aplication.aplicacionpuntoventa.Controlador;

import aplication.aplicacionpuntoventa.Controlador.Cvista.CVentaReporte;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvcategoria;
import aplication.aplicacionpuntoventa.Controlador.Cvista.Cvprincipal;
import aplication.aplicacionpuntoventa.Modelo.ServicioVentas;
import java.io.File;
import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;

public class ControladorPuntoVenta {
    private Cvprincipal vista;
     private Stage stagePrincipal;
     public ControladorPuntoVenta(Cvprincipal vista2) {
         this.vista = vista2;
		if (vista != null) {
                    this.vista.getCategorias().setOnAction(e ->MostrarCategorias());
                    this.vista.getInventario().setOnAction(e ->MostrarInventario());
                     this.vista.getRventas().setOnAction(e ->MostrarRventas());
                     this.vista.getAnalisisIA().setOnAction(e -> MostrarAnalisisIA());	
                    this.vista.getPVenta().setOnAction(e ->MostrarPventa());
                    this.vista.getSalir().setOnAction(e ->salir());
                }
     }
     private void MostrarCategorias() {
    File archivo = new File("/aplication/aplicacionpuntoventa/Vista/VsubmenuCategorial.fxml");
			if (archivo.exists() )
					System.out.println("El archivo existe");
			try {				    
                                FXMLLoader loader = new FXMLLoader(getClass().getResource("/aplication/aplicacionpuntoventa/Vista/VsubmenuCategorial.fxml"));
				Parent vistacategorias =  loader.load();
                                Cvcategoria vistaCategoria = loader.getController();
				Ccategoria controladorcronometro = new Ccategoria(vistaCategoria,vista);
				vista.getPanelhijo().setCenter(vistacategorias);
			} catch (IOException e) {
				e.printStackTrace();
                        }
}
     private void MostrarInventario(){   
         //"/aplicacionpuntoventa/Vista/Vprincipal.fxml"
                    File archivo = new File("/aplication/aplicacionpuntoventa/Vista/VsubmenuInventariol.fxml");
			if (archivo.exists() )
					System.out.println("El archivo existe");
			try {	
                            //"/aplicacion/aplicacionpuntoventa/Vista/VsubmenuCategorias.fxml"
			Parent vistaCaja =  FXMLLoader.load(getClass().getResource("/aplication/aplicacionpuntoventa/Vista/VsubmenuInventariol.fxml"));
			System.out.println("Mostrar Gestor de Inpuestos"+ vistaCaja);
                        
                        
			vista.getPanelhijo().setCenter(vistaCaja);
                        } catch (IOException e) {
				e.printStackTrace();
			}		
		}

     private void MostrarPventa(){   
                    File archivo = new File("/aplication/aplicacionpuntoventa/Vista/VsubmenuPuntoVentas.fxml");
			if (archivo.exists() )
					System.out.println("El archivo existe");
			try {	
                            //"/aplicacion/aplicacionpuntoventa/Vista/VsubmenuCategorias.fxml"
			Parent vistaCaja =  FXMLLoader.load(getClass().getResource("/aplication/aplicacionpuntoventa/Vista/VsubmenuPuntoVentas.fxml"));
			System.out.println("Mostrar Gestor de Inpuestos"+ vistaCaja);
			vista.getPanelhijo().setCenter(vistaCaja);
                        } catch (IOException e) {
				e.printStackTrace();
			}		
		}
     private void MostrarRventas() {
    	    try {
    	        FXMLLoader loader = new FXMLLoader(getClass().getResource("/aplication/aplicacionpuntoventa/Vista/ReporteVentas.fxml"));
    	        Parent vistaCaja = loader.load();
    	        CVentaReporte controller = loader.getController();
    	        if (controller != null) {
    	            controller.cargarVentasDesdeBd();
    	        }
    	        vista.getPanelhijo().setCenter(vistaCaja);
    	    } catch (Exception e) {
    	        e.printStackTrace();
    	    }
    	}
     
     private void MostrarAnalisisIA() {
    	    try {
    	        Parent vistaIA = FXMLLoader.load(getClass().getResource("/aplication/aplicacionpuntoventa/Vista/VsubmenuAnalisisIA.fxml"));
    	        vista.getPanelhijo().setCenter(vistaIA);
    	    } catch (IOException e) {
    	        e.printStackTrace();
    	    }
    	}
     
     private void salir(){
         System.exit(0);
     }
}
