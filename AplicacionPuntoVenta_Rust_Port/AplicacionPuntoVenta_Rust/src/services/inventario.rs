use crate::models::MInventario;
use odbc_api::{
    buffers::{AnySlice, BufferDesc, ColumnarAnyBuffer},
    Connection, ConnectionOptions, Cursor, Environment, IntoParameter,
};
use std::path::PathBuf;

pub struct ServicioInventario;

impl ServicioInventario {
    pub fn ruta_accdb_por_defecto() -> String {
        let manifest_path = PathBuf::from(env!("CARGO_MANIFEST_DIR"))
            .join("assets")
            .join("INVENTARIO.accdb");

        if manifest_path.exists() {
            return manifest_path.to_string_lossy().to_string();
        }

        PathBuf::from("assets")
            .join("INVENTARIO.accdb")
            .to_string_lossy()
            .to_string()
    }

    pub fn obtener_desde_access(ruta_accdb: &str) -> Result<Vec<MInventario>, String> {
        let env = Environment::new().map_err(|e| e.to_string())?;
        let conn_str = format!(
            "Driver={{Microsoft Access Driver (*.mdb, *.accdb)}};DBQ={};",
            ruta_accdb
        );
        let conn = env
            .connect_with_connection_string(&conn_str, ConnectionOptions::default())
            .map_err(|e| e.to_string())?;

        let sql = "SELECT Id, Producto, Existencia, Categoria, Presentacion, Costo FROM PRODUCTOS";
        let mut items = Vec::new();

        if let Some(cursor) = conn.execute(sql, ()).map_err(|e| e.to_string())? {
            let mut buffer = ColumnarAnyBuffer::from_descs(
                256,
                [
                    BufferDesc::Text { max_str_len: 32 },
                    BufferDesc::Text { max_str_len: 255 },
                    BufferDesc::Text { max_str_len: 32 },
                    BufferDesc::Text { max_str_len: 128 },
                    BufferDesc::Text { max_str_len: 128 },
                    BufferDesc::Text { max_str_len: 64 },
                ],
            );

            let mut row_set = cursor.bind_buffer(&mut buffer).map_err(|e| e.to_string())?;

            while let Some(batch) = row_set.fetch().map_err(|e| e.to_string())? {
                for row_idx in 0..batch.num_rows() {
                    let id = Self::leer_i32_col(&batch, 0, row_idx)?;
                    let producto = Self::leer_texto_col(&batch, 1, row_idx);
                    let stock_actual = Self::leer_i32_col(&batch, 2, row_idx)?;
                    let categoria = Self::leer_texto_col(&batch, 3, row_idx);
                    let presentacion = Self::leer_texto_col(&batch, 4, row_idx);
                    let costo = Self::leer_f64_col(&batch, 5, row_idx)?;

                    items.push(MInventario {
                        id,
                        producto,
                        stock_actual,
                        categoria,
                        presentacion,
                        costo,
                    });
                }
            }
        }

        Ok(items)
    }

    pub fn cargar_inventario(ruta_accdb: &str) -> Vec<MInventario> {
        Self::obtener_desde_access(ruta_accdb).unwrap_or_default()
    }

    pub fn filtrar_inventario(items: &[MInventario], texto_busqueda: &str) -> Vec<MInventario> {
        let filtro = texto_busqueda.trim().to_lowercase();
        if filtro.is_empty() {
            return items.to_vec();
        }

        items
            .iter()
            .filter(|item| {
                item.producto.to_lowercase().contains(&filtro)
                    || item.categoria.to_lowercase().contains(&filtro)
                    || item.presentacion.to_lowercase().contains(&filtro)
                    || item.id.to_string().contains(&filtro)
            })
            .cloned()
            .collect()
    }

    pub fn actualizar_producto_en_access(
        ruta_accdb: &str,
        id_producto: i32,
        nueva_existencia: i32,
        nuevo_costo: f64,
    ) -> Result<(), String> {
        let env = Environment::new().map_err(|e| e.to_string())?;
        let conn_str = format!(
            "Driver={{Microsoft Access Driver (*.mdb, *.accdb)}};DBQ={};",
            ruta_accdb
        );
        let conn = env
            .connect_with_connection_string(&conn_str, ConnectionOptions::default())
            .map_err(|e| e.to_string())?;

        let sql = format!(
            "UPDATE PRODUCTOS SET Existencia = {}, Costo = {} WHERE Id = {}",
            nueva_existencia, nuevo_costo, id_producto
        );
        conn.execute(&sql, ()).map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn eliminar_producto_en_access(ruta_accdb: &str, id_producto: i32) -> Result<(), String> {
        let env = Environment::new().map_err(|e| e.to_string())?;
        let conn_str = format!(
            "Driver={{Microsoft Access Driver (*.mdb, *.accdb)}};DBQ={};",
            ruta_accdb
        );
        let conn = env
            .connect_with_connection_string(&conn_str, ConnectionOptions::default())
            .map_err(|e| e.to_string())?;

        let sql = format!("DELETE FROM PRODUCTOS WHERE Id = {}", id_producto);
        conn.execute(&sql, ()).map_err(|e| e.to_string())?;
        Ok(())
    }

    fn leer_texto_col(batch: &ColumnarAnyBuffer, col_idx: usize, row_idx: usize) -> String {
        match batch.column(col_idx) {
            AnySlice::Text(col) => match col.get(row_idx) {
                Some(bytes) => String::from_utf8_lossy(bytes).trim().to_string(),
                None => String::new(),
            },
            _ => String::new(),
        }
    }

    fn leer_i32_col(
        batch: &ColumnarAnyBuffer,
        col_idx: usize,
        row_idx: usize,
    ) -> Result<i32, String> {
        let texto = Self::leer_texto_col(batch, col_idx, row_idx);
        if texto.is_empty() {
            return Ok(0);
        }
        texto
            .parse::<i32>()
            .or_else(|_| texto.parse::<f64>().map(|v| v as i32))
            .map_err(|e| e.to_string())
    }

    fn leer_f64_col(
        batch: &ColumnarAnyBuffer,
        col_idx: usize,
        row_idx: usize,
    ) -> Result<f64, String> {
        let texto = Self::leer_texto_col(batch, col_idx, row_idx);
        if texto.is_empty() {
            return Ok(0.0);
        }
        let limpio = texto.replace('$', "").replace(',', "").trim().to_string();
        limpio.parse::<f64>().map_err(|e| e.to_string())
    }
        fn con_accdb<T>(
        f: impl FnOnce(&Connection<'_>) -> Result<T, String>,
    ) -> Result<T, String> {
        // Si tu ruta_accdb_por_defecto() devuelve una ruta, puedes usarla aqui.
        let ruta = PathBuf::from(env!("CARGO_MANIFEST_DIR"))
            .join("assets")
            .join("INVENTARIO.accdb");
        let entorno = Environment::new().map_err(|e| e.to_string())?;
        let cadena = format!(
            "Driver={{Microsoft Access Driver (*.mdb, *.accdb)}};DBQ={};",
            ruta.display()
        );
        let conn = entorno
            .connect_with_connection_string(&cadena, ConnectionOptions::default())
            .map_err(|e| e.to_string())?;
        f(&conn)
    }

    pub fn agregar_producto(p: &MInventario, proveedor: &str) -> Result<(), String> {
        Self::validar(p.stock_actual, p.costo)?;
        Self::con_accdb(|conn| {
            conn.execute(
                "INSERT INTO INVENTARIO (Proveedor, Producto, Categoria, Presentacion, Existencia, Costo) \
                 VALUES (?, ?, ?, ?, ?, ?)",
                (
                    &proveedor.into_parameter(),
                    &p.producto.as_str().into_parameter(),
                    &p.categoria.as_str().into_parameter(),
                    &p.presentacion.as_str().into_parameter(),
                    &(p.stock_actual as i32),
                    &(p.costo as f64),
                ),
            )
            .map_err(|e| e.to_string())?;
            Ok(())
        })
    }

    pub fn actualizar_producto(p: &MInventario) -> Result<(), String> {
        Self::validar(p.stock_actual, p.costo)?;
        Self::con_accdb(|conn| {
            conn.execute(
                "UPDATE INVENTARIO SET Existencia = ?, Costo = ? WHERE Id = ?",
                (&(p.stock_actual as i32), &(p.costo as f64), &(p.id as i32)),
            )
            .map_err(|e| e.to_string())?;
            Ok(())
        })
    }

    pub fn eliminar_producto(p: &MInventario) -> Result<(), String> {
        Self::con_accdb(|conn| {
            conn.execute("DELETE FROM INVENTARIO WHERE Id = ?", &(p.id as i32))
                .map_err(|e| e.to_string())?;
            Ok(())
        })
    }
    fn validar(stock: i32, costo: f64) -> Result<(), String> {
        if stock < 0 {
            return Err("La existencia no puede ser negativa.".to_string());
        }
        if !costo.is_finite() || costo < 0.0 {
            return Err("El costo debe ser un numero mayor o igual a 0.".to_string());
        }
    Ok(())
    }
}