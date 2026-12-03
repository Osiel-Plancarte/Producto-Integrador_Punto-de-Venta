use printpdf::{BuiltinFont, IndirectFontRef, Mm, PdfDocument, PdfLayerReference};
use std::fs::{self, File};
use std::io::BufWriter;
use std::path::Path;

pub struct ExportadorReportes;

impl ExportadorReportes {
    pub fn guardar_ticket_txt(contenido: &str, nombre_archivo: &str) -> std::io::Result<()> {
        fs::create_dir_all("tickets")?;
        let ruta = format!("tickets/{}", nombre_archivo);
        fs::write(ruta, contenido)
    }
}

fn escribir_fila(
    capa: &PdfLayerReference,
    textos: &[String],
    tam: f32,
    x0: f32,
    y: f32,
    ancho_col: f32,
    fuente: &IndirectFontRef,
) {
    let max_chars = (ancho_col / 1.8) as usize;
    for (i, t) in textos.iter().enumerate() {
        let recortado: String = t.chars().take(max_chars).collect();
        capa.use_text(recortado, tam, Mm(x0 + i as f32 * ancho_col), Mm(y), fuente);
    }
}

pub fn exportar_tabla_pdf(
    titulo: &str,
    columnas: &[(String, String)],
    filas: &[Vec<String>],
    ruta: &Path,
) -> Result<(), String> {
    let (ancho, alto, margen) = (297.0_f32, 210.0_f32, 12.0_f32); // A4 horizontal
    let (doc, pagina, capa_id) = PdfDocument::new(titulo, Mm(ancho), Mm(alto), "Capa 1");

    // Arial de Windows (soporta tildes y enes); si no existe, Helvetica integrada.
    let fuente = match File::open(r"C:\Windows\Fonts\arial.ttf") {
        Ok(f) => doc.add_external_font(f).map_err(|e| e.to_string())?,
        Err(_) => doc
            .add_builtin_font(BuiltinFont::Helvetica)
            .map_err(|e| e.to_string())?,
    };

    let ancho_col = (ancho - 2.0 * margen) / columnas.len().max(1) as f32;
    let encabezados: Vec<String> = columnas.iter().map(|(_, t)| t.clone()).collect();

    let mut capa = doc.get_page(pagina).get_layer(capa_id);
    let mut y = alto - margen - 4.0;
    capa.use_text(titulo, 16.0, Mm(margen), Mm(y), &fuente);
    y -= 10.0;
    escribir_fila(&capa, &encabezados, 10.0, margen, y, ancho_col, &fuente);
    y -= 7.0;

    for fila in filas {
        if y < margen + 5.0 {
            let (p, c) = doc.add_page(Mm(ancho), Mm(alto), "Capa");
            capa = doc.get_page(p).get_layer(c);
            y = alto - margen;
            escribir_fila(&capa, &encabezados, 10.0, margen, y, ancho_col, &fuente);
            y -= 7.0;
        }
        escribir_fila(&capa, fila, 9.0, margen, y, ancho_col, &fuente);
        y -= 6.0;
    }

    let archivo = File::create(ruta).map_err(|e| e.to_string())?;
    doc.save(&mut BufWriter::new(archivo)).map_err(|e| e.to_string())
}
