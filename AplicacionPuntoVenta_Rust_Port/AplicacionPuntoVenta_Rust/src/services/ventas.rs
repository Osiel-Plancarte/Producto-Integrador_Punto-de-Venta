use crate::models::{MVenta, MItemCarrito};
use chrono::Local;

pub struct ServicioVentas;

impl ServicioVentas {
    pub fn procesar_venta(items: &[MItemCarrito], pago: f64, tasa_iva: f64) -> Result<MVenta, String> {
        if items.is_empty() {
            return Err("El carrito está vacío.".to_string());
        }

        let mut total_articulos = 0;
        let mut subtotal = 0.0;

        for item in items {
            total_articulos += item.cantidad;
            subtotal += item.get_subtotal();
        }

        let impuesto = subtotal * tasa_iva;
        let total = subtotal + impuesto;
        let cambio = pago - total;
        let ganancia_estimada = subtotal * 0.25;

        Ok(MVenta {
            folio: Local::now().timestamp().to_string(),
            fecha_hora: Local::now().naive_local(),
            total_articulos,
            subtotal,
            impuesto,
            total,
            pago,
            cambio,
            ganancia_estimada,
        })
    }
}
