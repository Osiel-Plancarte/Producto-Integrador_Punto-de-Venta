package aplication.aplicacionpuntoventa.Modelo;

public class MInventario {
    private int id;
    private String codigo;
    private String producto;
    private int stockActual;
    private String categoria;
    private String presentacion;
    private double costo;
    private String imagen;

    public MInventario(int id, String producto, int stockActual, String categoria, String presentacion, double costo) {
        this(id, producto, stockActual, categoria, presentacion, costo, "sin_imagen.png");
    }

    public MInventario(int id, String producto, int stockActual, String categoria, String presentacion, double costo, String imagen) {
        this.id = id;
        this.producto = producto;
        this.stockActual = stockActual;
        this.categoria = categoria;
        this.presentacion = presentacion;
        this.costo = costo;
        this.imagen = (imagen == null || imagen.isBlank()) ? "sin_imagen.png" : imagen;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public double getCosto() { return costo; }
    public void setCosto(double costo) { this.costo = costo; }

    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
}