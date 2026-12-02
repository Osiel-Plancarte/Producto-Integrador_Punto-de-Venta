package aplication.aplicacionpuntoventa.Modelo;

public class Mcategoria {
    private int idCategoria;
    private String nombre;
    private int totalProductos;

    public Mcategoria(int idCategoria, String nombre, int totalProductos) {
        this.idCategoria = idCategoria;
        this.nombre = nombre;
        this.totalProductos = totalProductos;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(int idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getTotalProductos() {
        return totalProductos;
    }

    public void setTotalProductos(int totalProductos) {
        this.totalProductos = totalProductos;
    }

    @Override
    public String toString() {
        return nombre;
    }
}