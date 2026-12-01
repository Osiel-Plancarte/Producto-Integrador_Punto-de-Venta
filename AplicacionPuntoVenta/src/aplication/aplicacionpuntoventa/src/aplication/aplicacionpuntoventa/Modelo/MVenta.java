package aplication.aplicacionpuntoventa.Modelo;

import java.time.LocalDateTime;

public class MVenta {

    private String folio;
    private LocalDateTime fechaHora;
    private int numArticulos;
    private double subtotal;
    private double impuesto;
    private double total;
    private double pago;
    private double cambio;
    private double gananciaEstimada;
    
    public MVenta(String folio, LocalDateTime fechaHora, int numArticulos,
                  double subtotal, double impuesto, double total,
                  double pago, double cambio, double gananciaEstimada) {
        this.folio = folio;
        this.fechaHora = fechaHora;
        this.numArticulos = numArticulos;
        this.subtotal = subtotal;
        this.impuesto = impuesto;
        this.total = total;
        this.pago = pago;
        this.cambio = cambio;
        this.gananciaEstimada = gananciaEstimada;
    }

    public String getFolio() {
        return folio;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public int getNumArticulos() {
        return numArticulos;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public double getImpuesto() {
        return impuesto;
    }

    public double getTotal() {
        return total;
    }

    public double getPago() {
        return pago;
    }

    public double getCambio() {
        return cambio;
    }

    public double getGananciaEstimada() {
        return gananciaEstimada;
    }
}