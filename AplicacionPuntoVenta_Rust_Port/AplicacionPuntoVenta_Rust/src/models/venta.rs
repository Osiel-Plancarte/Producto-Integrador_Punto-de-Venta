use chrono::NaiveDateTime;
use serde::{Serialize, Deserialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MVenta {
    pub folio: String,
    pub fecha_hora: NaiveDateTime,
    pub total_articulos: i32,
    pub subtotal: f64,
    pub impuesto: f64,
    pub total: f64,
    pub pago: f64,
    pub cambio: f64,
    pub ganancia_estimada: f64,
}
