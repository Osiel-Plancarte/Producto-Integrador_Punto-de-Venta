use serde::{Serialize, Deserialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MCategoria {
    pub id_categoria: i32,
    pub nombre: String,
    pub total_productos: i32,
}
