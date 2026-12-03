use serde::{Serialize, Deserialize};
use odbc_api::{Connection, ConnectionOptions, Environment, IntoParameter};
use std::path::PathBuf;
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MInventario {
    pub id: i32,
    pub producto: String,
    pub stock_actual: i32,
    pub categoria: String,
    pub presentacion: String,
    pub costo: f64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MItemCarrito {
    pub codigo: String,
    pub descripcion: String,
    pub precio: f64,
    pub cantidad: i32,
}

impl MItemCarrito {
    pub fn get_subtotal(&self) -> f64 {
        self.precio * (self.cantidad as f64)
    }
}
