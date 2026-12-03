use rusqlite::{params, Connection, Result};
use crate::models::MInventario;

pub struct GestorBaseDatos;

impl GestorBaseDatos {
    pub fn inicializar_sqlite(db_path: &str) -> Result<()> {
        let conn = Connection::open(db_path)?;

        conn.execute(
            "CREATE TABLE IF NOT EXISTS inventario (
                id INTEGER PRIMARY KEY,
                producto TEXT NOT NULL,
                stock_actual INTEGER NOT NULL,
                categoria TEXT,
                presentacion TEXT,
                costo REAL
            )",
            [],
        )?;

        conn.execute(
            "CREATE TABLE IF NOT EXISTS ventas (
                folio TEXT PRIMARY KEY,
                fecha_hora TEXT NOT NULL,
                total_articulos INTEGER,
                subtotal REAL,
                impuesto REAL,
                total REAL,
                pago REAL,
                cambio REAL,
                ganancia_estimada REAL
            )",
            [],
        )?;

        Ok(())
    }
}
