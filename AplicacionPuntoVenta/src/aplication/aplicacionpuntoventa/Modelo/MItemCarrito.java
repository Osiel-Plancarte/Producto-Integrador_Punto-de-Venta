package aplication.aplicacionpuntoventa.Modelo;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */


import javafx.beans.property.*;

public class MItemCarrito {
    private final StringProperty codigo;
    private final StringProperty descripcion;
    private final DoubleProperty precio;
    private final IntegerProperty cantidad;
    private final DoubleProperty subtotal;

    public MItemCarrito(String codigo, String descripcion, double precio, int cantidad) {
        this.codigo = new SimpleStringProperty(codigo);
        this.descripcion = new SimpleStringProperty(descripcion);
        this.precio = new SimpleDoubleProperty(precio);
        this.cantidad = new SimpleIntegerProperty(cantidad);
        this.subtotal = new SimpleDoubleProperty(precio * cantidad);
    }

    // Métodos de la lógica del modelo
    public void incrementarCantidad(int cant) {
        this.cantidad.set(this.cantidad.get() + cant);
        actualizarSubtotal();
    }

    public void actualizarSubtotal() {
        this.subtotal.set(this.precio.get() * this.cantidad.get());
    }

    // Getters para PropertyValueFactory
    public String getCodigo() { return codigo.get(); }
    public String getDescripcion() { return descripcion.get(); }
    public double getPrecio() { return precio.get(); }
    public int getCantidad() { return cantidad.get(); }
    public double getSubtotal() { return subtotal.get(); }
}