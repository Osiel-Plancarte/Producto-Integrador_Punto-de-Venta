use roxmltree::Document;
use std::fs;
use std::path::PathBuf;
pub struct AccionVista {
    pub id: String,
    pub texto: String,
    pub color: String,
}
pub struct DefinicionVistaInventario {
    pub titulo: String,
    pub placeholder_busqueda: String,
    pub columnas: Vec<(String, String)>,
    pub acciones: Vec<AccionVista>,
}
pub fn acciones_por_defecto() -> Vec<AccionVista> {
    [
        ("btnAnadir", "A\u{f1}adir", "#5C4033"),
        ("btnEliminar", "Eliminar", "#A61C1E"),
        ("btnModificar", "Modificar", "#8C7A6B"),
        ("btnImprimir", "Imprimir", "#8C7A6B"),
    ]
    .iter()
    .map(|(id, texto, color)| AccionVista {
        id: id.to_string(),
        texto: texto.to_string(),
        color: color.to_string(),
    })
    .collect()
}

pub fn cargar_definicion_vista_xml() -> Result<DefinicionVistaInventario, String> {
    let ruta = PathBuf::from(env!("CARGO_MANIFEST_DIR"))
        .join("assets")
        .join("inventario_vista.xml");
    let xml_texto = fs::read_to_string(&ruta).map_err(|e| e.to_string())?;
    let doc = Document::parse(&xml_texto).map_err(|e| e.to_string())?;

    let root = doc.root_element();
    let titulo = root
        .attribute("titulo")
        .unwrap_or("Gesti\u{f3}n de Inventario")
        .to_string();

    let mut placeholder_busqueda = "Buscar en inventario...".to_string();
    let mut columnas = Vec::new();
    let mut acciones = Vec::new();

    for nodo in root.descendants() {
        if nodo.has_tag_name("BarraBusqueda") {
            if let Some(p) = nodo.attribute("placeholder") {
                placeholder_busqueda = p.to_string();
            }
        } else if nodo.has_tag_name("Columna") {
            columnas.push((
                nodo.attribute("campo").unwrap_or("").to_string(),
                nodo.attribute("titulo").unwrap_or("").to_string(),
            ));
        } else if nodo.has_tag_name("Boton") {
            acciones.push(AccionVista {
                id: nodo.attribute("id").unwrap_or("").to_string(),
                texto: nodo.attribute("texto").unwrap_or("").to_string(),
                color: nodo.attribute("color").unwrap_or("#8C7A6B").to_string(),
            });
        }
    }

    if acciones.is_empty() {
        acciones = acciones_por_defecto();
    }

    Ok(DefinicionVistaInventario { titulo, placeholder_busqueda, columnas, acciones })
}