use crate::models::{MInventario, MItemCarrito};
use crate::reports::exportar_tabla_pdf;
use crate::services::analisis_ia::ServicioAnalisisIA;
use crate::services::inventario::ServicioInventario;
use crate::services::punto_venta::ServicioPuntoVenta;
use eframe::egui;
use self::vista_inventario_xml::{
    acciones_por_defecto, cargar_definicion_vista_xml, DefinicionVistaInventario,
};
pub mod vista_inventario_xml;

pub enum Dialogo {
    Ninguno,
    Anadir,
    Modificar,
    ConfirmarEliminar,
    Aviso(String),
}

#[derive(Default)]
pub struct FormProducto {
    pub id: String,
    pub proveedor: String,
    pub producto: String,
    pub categoria: String,
    pub presentacion: String,
    pub existencia: String,
    pub costo: String,
    pub error: String,
}

#[derive(Default)]
pub struct FormEdicion {
    pub existencias: String,
    pub costo: String,
    pub error: String,
}

fn color_hex(hex: &str) -> egui::Color32 {
    let h = hex.trim_start_matches('#');
    match u32::from_str_radix(h, 16) {
        Ok(v) if h.len() == 6 => {
            egui::Color32::from_rgb((v >> 16) as u8, (v >> 8) as u8, v as u8)
        }
        _ => egui::Color32::GRAY,
    }
}

fn texto_celda(item: &MInventario, campo: &str) -> String {
    match campo {
        "id" => item.id.to_string(),
        "producto" => item.producto.clone(),
        "stock_actual" => item.stock_actual.to_string(),
        "categoria" => item.categoria.clone(),
        "presentacion" => item.presentacion.clone(),
        "costo" => format!("${:.2}", item.costo),
        _ => String::new(),
    }
}

fn ventana(titulo: &str) -> egui::Window<'static> {
    egui::Window::new(titulo)
        .collapsible(false)
        .resizable(false)
        .anchor(egui::Align2::CENTER_CENTER, [0.0, 0.0])
}

fn campo(ui: &mut egui::Ui, valor: &mut String, hint: &str) {
    ui.add(
        egui::TextEdit::singleline(valor)
            .hint_text(hint)
            .desired_width(220.0),
    );
}

#[derive(PartialEq)]
pub enum TabPestaña {
    PuntoVenta,
    Inventario,
    AnalisisIA,
}

pub struct AppPuntoVenta {
    pub servicio_pv: ServicioPuntoVenta,
    pub carrito: Vec<MItemCarrito>,
    pub inventario: Vec<MInventario>,
    pub vista_inventario: DefinicionVistaInventario,
    pub texto_busqueda: String,
    pub texto_busqueda_inventario: String,
    pub efectivo_ingresado: String,
    pub log_ticket: String,
    pub estado_ia: String,
    pub respuesta_ia: String,
    pub modelo_ollama: String,
    pub tab_activa: TabPestaña,
    pub seleccionado: Option<MInventario>,
    pub dialogo: Dialogo,
    pub form_nuevo: FormProducto,
    pub form_edicion: FormEdicion,
}

impl AppPuntoVenta {
    pub fn new(_cc: &eframe::CreationContext<'_>) -> Self {
        let vista_inventario =
            cargar_definicion_vista_xml().unwrap_or_else(|_| DefinicionVistaInventario {
                titulo: "Gestión de Inventario".to_string(),
                placeholder_busqueda: "Buscar en inventario...".to_string(),
                columnas: vec![
                    ("id".to_string(), "ID".to_string()),
                    ("producto".to_string(), "PRODUCTO".to_string()),
                    ("stock_actual".to_string(), "EXISTENCIAS".to_string()),
                    ("categoria".to_string(), "CATEGORIA".to_string()),
                    ("presentacion".to_string(), "PRESENTACION".to_string()),
                    ("costo".to_string(), "COSTO (U)".to_string()),
                ],
                acciones: acciones_por_defecto(),
            });

        let ruta_accdb = ServicioInventario::ruta_accdb_por_defecto();
        let inventario = ServicioInventario::cargar_inventario(&ruta_accdb);

        Self {
            servicio_pv: ServicioPuntoVenta::new(inventario.clone()),
            carrito: Vec::new(),
            inventario,
            vista_inventario,
            texto_busqueda: String::new(),
            texto_busqueda_inventario: String::new(),
            efectivo_ingresado: String::new(),
            log_ticket: String::new(),
            estado_ia: String::new(),
            respuesta_ia: String::new(),
            modelo_ollama: "llama3.2".to_string(),
            tab_activa: TabPestaña::PuntoVenta,
            seleccionado: None,
            dialogo: Dialogo::Ninguno,
            form_nuevo: FormProducto::default(),
            form_edicion: FormEdicion::default(),
        }
    }

    pub fn refrescar_inventario(&mut self) {
        let ruta_accdb = ServicioInventario::ruta_accdb_por_defecto();
        self.inventario = ServicioInventario::cargar_inventario(&ruta_accdb);
        self.sincronizar_servicio();
        self.seleccionado = None;
    }

    fn sincronizar_servicio(&mut self) {
        self.servicio_pv = ServicioPuntoVenta::new(self.inventario.clone());
    }

    fn aviso(&mut self, msg: &str) {
        self.dialogo = Dialogo::Aviso(msg.to_string());
    }

    fn ejecutar_accion(&mut self, id: &str, filas: Vec<Vec<String>>) {
        match id {
            "btnAnadir" => {
                self.form_nuevo = FormProducto::default();
                self.dialogo = Dialogo::Anadir;
            }
            "btnEliminar" => {
                if self.seleccionado.is_some() {
                    self.dialogo = Dialogo::ConfirmarEliminar;
                } else {
                    self.aviso("Haz clic en un producto de la tabla para eliminarlo.");
                }
            }
            "btnModificar" => match &self.seleccionado {
                Some(s) => {
                    self.form_edicion = FormEdicion {
                        existencias: s.stock_actual.to_string(),
                        costo: format!("{:.2}", s.costo),
                        error: String::new(),
                    };
                    self.dialogo = Dialogo::Modificar;
                }
                None => self.aviso("Haz clic en un producto de la tabla para modificarlo."),
            },
            "btnImprimir" => {
                if let Some(ruta) = rfd::FileDialog::new()
                    .add_filter("PDF", &["pdf"])
                    .set_file_name("inventario.pdf")
                    .save_file()
                {
                    let msg = match exportar_tabla_pdf(
                        &self.vista_inventario.titulo,
                        &self.vista_inventario.columnas,
                        &filas,
                        &ruta,
                    ) {
                        Ok(()) => format!("PDF guardado en:\n{}", ruta.display()),
                        Err(e) => format!("No se pudo exportar el PDF: {}", e),
                    };
                    self.dialogo = Dialogo::Aviso(msg);
                }
            }
            _ => {}
        }
    }

    fn mostrar_dialogos(&mut self, ctx: &egui::Context) {
        match self.dialogo {
            Dialogo::Ninguno => {}
            Dialogo::Anadir => self.dialogo_anadir(ctx),
            Dialogo::Modificar => self.dialogo_modificar(ctx),
            Dialogo::ConfirmarEliminar => self.dialogo_eliminar(ctx),
            Dialogo::Aviso(_) => self.dialogo_aviso(ctx),
        }
    }

    fn dialogo_aviso(&mut self, ctx: &egui::Context) {
        let msg = match &self.dialogo {
            Dialogo::Aviso(m) => m.clone(),
            _ => String::new(),
        };
        let mut cerrar = false;
        ventana("Aviso").show(ctx, |ui| {
            ui.label(&msg);
            ui.add_space(8.0);
            if ui.button("Aceptar").clicked() {
                cerrar = true;
            }
        });
        if cerrar {
            self.dialogo = Dialogo::Ninguno;
        }
    }

    fn dialogo_anadir(&mut self, ctx: &egui::Context) {
        let (mut guardar, mut cancelar) = (false, false);
        ventana("Agregar Producto").show(ctx, |ui| {
            ui.heading("Agregar Producto al Inventario");
            ui.add_space(6.0);
            egui::Grid::new("form_anadir")
                .num_columns(2)
                .spacing([16.0, 8.0])
                .show(ui, |ui| {
                    ui.label("Proveedor:");
                    campo(ui, &mut self.form_nuevo.proveedor, "");
                    ui.end_row();
                    ui.label("Producto:");
                    campo(ui, &mut self.form_nuevo.producto, "Nombre del producto");
                    ui.end_row();
                    ui.label("Categoría:");
                    campo(
                        ui,
                        &mut self.form_nuevo.categoria,
                        "Ej. Materias Primas, Desechables",
                    );
                    ui.end_row();
                    ui.label("Presentación:");
                    campo(
                        ui,
                        &mut self.form_nuevo.presentacion,
                        "Ej. Caja 12 uds, 500ml",
                    );
                    ui.end_row();
                    ui.label("Existencia:");
                    campo(ui, &mut self.form_nuevo.existencia, "Cantidad disponible");
                    ui.end_row();
                    ui.label("Costo:");
                    campo(ui, &mut self.form_nuevo.costo, "0.00");
                    ui.end_row();
                });

            if !self.form_nuevo.error.is_empty() {
                ui.add_space(6.0);
                ui.colored_label(
                    egui::Color32::from_rgb(180, 30, 30),
                    &self.form_nuevo.error,
                );
            }

            ui.add_space(8.0);
            ui.horizontal(|ui| {
                if ui.button("Guardar").clicked() {
                    guardar = true;
                }
                if ui.button("Cancelar").clicked() {
                    cancelar = true;
                }
            });
        });
        if cancelar {
            self.dialogo = Dialogo::Ninguno;
        }
        if guardar {
            self.guardar_nuevo();
        }
    }

    fn guardar_nuevo(&mut self) {
        let producto = self.form_nuevo.producto.trim().to_string();
        if producto.is_empty() {
            self.form_nuevo.error = "El nombre del producto es obligatorio.".to_string();
            return;
        }

        // El tipo va en el parse (turbofish) para que el compilador conozca
        // el tipo ANTES de evaluar la condicion del "if" en cada brazo.
        let stock: i32 = match self.form_nuevo.existencia.trim().parse::<i32>() {
            Ok(v) if v >= 0 => v,
            Ok(_) => {
                self.form_nuevo.error = "La existencia no puede ser negativa.".to_string();
                return;
            }
            Err(_) => {
                self.form_nuevo.error = "Existencia inválida.".to_string();
                return;
            }
        };
        let costo: f64 = match self
            .form_nuevo
            .costo
            .trim()
            .replace(',', ".")
            .parse::<f64>()
        {
            Ok(v) if v.is_finite() && v >= 0.0 => v,
            _ => {
                self.form_nuevo.error =
                    "El costo debe ser un número mayor o igual a 0.".to_string();
                return;
            }
        };

        let proveedor = self.form_nuevo.proveedor.trim().to_string();
        let nuevo = MInventario {
            id: 0, // lo asigna Access (autonumerico)
            producto,
            stock_actual: stock,
            categoria: self.form_nuevo.categoria.trim().to_string(),
            presentacion: self.form_nuevo.presentacion.trim().to_string(),
            costo,
        };

        match ServicioInventario::agregar_producto(&nuevo, &proveedor) {
            Ok(()) => {
                self.form_nuevo = FormProducto::default();
                self.refrescar_inventario();
                self.aviso("Producto agregado.");
            }
            Err(e) => {
                self.form_nuevo.error = format!("No se pudo guardar en Access: {}", e);
            }
        }
    }

    fn dialogo_modificar(&mut self, ctx: &egui::Context) {
        let titulo = match &self.seleccionado {
            Some(s) => format!("Editando: {} (ID: {})", s.producto, s.id),
            None => String::new(),
        };
        let (mut aceptar, mut cancelar) = (false, false);
        ventana("Modificar Producto").show(ctx, |ui| {
            ui.label(&titulo);
            ui.add_space(6.0);
            egui::Grid::new("form_mod")
                .num_columns(2)
                .spacing([16.0, 8.0])
                .show(ui, |ui| {
                    ui.label("Existencias:");
                    campo(ui, &mut self.form_edicion.existencias, "");
                    ui.end_row();
                    ui.label("Costo (U):");
                    campo(ui, &mut self.form_edicion.costo, "");
                    ui.end_row();
                });

            if !self.form_edicion.error.is_empty() {
                ui.add_space(6.0);
                ui.colored_label(
                    egui::Color32::from_rgb(180, 30, 30),
                    &self.form_edicion.error,
                );
            }

            ui.add_space(8.0);
            ui.horizontal(|ui| {
                if ui.button("Aceptar").clicked() {
                    aceptar = true;
                }
                if ui.button("Cancelar").clicked() {
                    cancelar = true;
                }
            });
        });
        if cancelar {
            self.dialogo = Dialogo::Ninguno;
        }
        if aceptar {
            let stock: i32 = match self.form_edicion.existencias.trim().parse::<i32>() {
                Ok(v) if v >= 0 => v,
                Ok(_) => {
                    self.form_edicion.error = "La existencia no puede ser negativa.".to_string();
                    return;
                }
                Err(_) => {
                    self.form_edicion.error = "Existencias inválidas.".to_string();
                    return;
                }
            };
            let costo: f64 = match self
                .form_edicion
                .costo
                .trim()
                .replace(',', ".")
                .parse::<f64>()
            {
                Ok(v) if v.is_finite() && v >= 0.0 => v,
                _ => {
                    self.form_edicion.error =
                        "El costo debe ser un número mayor o igual a 0.".to_string();
                    return;
                }
            };
            let id = match &self.seleccionado {
                Some(s) => s.id,
                None => return,
            };
            let mut item = match self.inventario.iter().find(|i| i.id == id) {
                Some(i) => i.clone(),
                None => return,
            };
            item.stock_actual = stock;
            item.costo = costo;

            match ServicioInventario::actualizar_producto(&item) {
                Ok(()) => {
                    self.refrescar_inventario();
                    self.aviso("Producto actualizado.");
                }
                Err(e) => {
                    self.form_edicion.error = format!("No se pudo actualizar en Access: {}", e);
                }
            }
        }
    }

    fn dialogo_eliminar(&mut self, ctx: &egui::Context) {
        let nombre = self
            .seleccionado
            .as_ref()
            .map(|s| s.producto.clone())
            .unwrap_or_default();
        let (mut si, mut no) = (false, false);
        ventana("Confirmar eliminación").show(ctx, |ui| {
            ui.label(format!("¿Eliminar «{}» del inventario?", nombre));
            ui.label("Esta acción no se puede deshacer.");
            ui.add_space(8.0);
            ui.horizontal(|ui| {
                if ui.button("Sí, eliminar").clicked() {
                    si = true;
                }
                if ui.button("Cancelar").clicked() {
                    no = true;
                }
            });
        });
        if no {
            self.dialogo = Dialogo::Ninguno;
        }
        if si {
            if let Some(sel) = self.seleccionado.clone() {
                match ServicioInventario::eliminar_producto(&sel) {
                    Ok(()) => {
                        self.refrescar_inventario();
                        self.aviso("Producto eliminado.");
                    }
                    Err(e) => self.aviso(&format!("No se pudo eliminar en Access:\n{}", e)),
                }
            }
        }
    }
}

impl eframe::App for AppPuntoVenta {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        egui::TopBottomPanel::top("header").show(ctx, |ui| {
            ui.horizontal(|ui| {
                ui.heading("🛍️ LA ROSITA - Punto de Venta (Rust Edition)");
                ui.separator();
                if ui
                    .selectable_label(self.tab_activa == TabPestaña::PuntoVenta, "🛒 Venta")
                    .clicked()
                {
                    self.tab_activa = TabPestaña::PuntoVenta;
                }
                if ui
                    .selectable_label(self.tab_activa == TabPestaña::Inventario, "📦 Inventario")
                    .clicked()
                {
                    self.tab_activa = TabPestaña::Inventario;
                    self.refrescar_inventario();
                }
                if ui
                    .selectable_label(
                        self.tab_activa == TabPestaña::AnalisisIA,
                        "🤖 Análisis IA (Ollama)",
                    )
                    .clicked()
                {
                    self.tab_activa = TabPestaña::AnalisisIA;
                }
            });
        });

        egui::CentralPanel::default().show(ctx, |ui| match self.tab_activa {
            TabPestaña::PuntoVenta => {
    let mut aviso_pendiente: Option<String> = None;
    let ancho_total = ui.available_width();
    let ancho_col = ((ancho_total - 24.0) * 0.5).max(200.0);

    ui.horizontal_top(|ui| {
        ui.push_id("col_catalogo_venta", |ui| {
            ui.allocate_ui_with_layout(
                egui::vec2(ancho_col, ui.available_height()),
                egui::Layout::top_down(egui::Align::Min),
                |ui| {
                    ui.set_max_width(ancho_col);
                    ui.heading("Catálogo de Productos");
                    ui.add_space(4.0);
                    ui.add(
                        egui::TextEdit::singleline(&mut self.texto_busqueda)
                            .hint_text("🔍 Buscar producto...")
                            .desired_width((ancho_col - 16.0).max(120.0)),
                    );
                    ui.add_space(8.0);

                    egui::ScrollArea::both()
                        .id_source("scroll_catalogo_venta")
                        .max_width(ancho_col)
                        .show(ui, |ui| {
                            let filtro = self.texto_busqueda.to_lowercase();
                            let productos = self.servicio_pv.lista_productos.clone();

                            egui::Grid::new("grid_catalogo_venta")
                                .striped(true)
                                .spacing([10.0, 8.0])
                                .show(ui, |ui| {
                                    ui.strong("ID");
                                    ui.strong("PRODUCTO");
                                    ui.strong("PRECIO");
                                    ui.strong("STOCK");
                                    ui.strong("CATEGORIA");
                                    ui.strong("PRESENTACION");
                                    ui.strong("ACCIÓN");
                                    ui.end_row();

                                    for prod in &productos {
                                        if filtro.is_empty()
                                            || prod.producto.to_lowercase().contains(&filtro)
                                        {
                                            ui.label(prod.id.to_string());
                                            ui.add(
                                                egui::Label::new(&prod.producto).truncate(true),
                                            )
                                            .on_hover_text(&prod.producto);
                                            ui.label(format!("${:.2}", prod.costo));
                                            if prod.stock_actual <= 2 {
                                                ui.colored_label(
                                                    egui::Color32::from_rgb(180, 30, 30),
                                                    prod.stock_actual.to_string(),
                                                );
                                            } else {
                                                ui.label(prod.stock_actual.to_string());
                                            }
                                            ui.label(&prod.categoria);
                                            ui.label(&prod.presentacion);
                                            if ui.button("➕ Agregar").clicked() {
                                                self.servicio_pv.agregar_producto_a_carrito(
                                                    &mut self.carrito,
                                                    prod,
                                                    1,
                                                );
                                            }
                                            ui.end_row();
                                        }
                                    }
                                });
                        });
                },
            );
        });

        ui.separator();

        ui.push_id("col_carrito_venta", |ui| {
            ui.allocate_ui_with_layout(
                egui::vec2(ancho_col, ui.available_height()),
                egui::Layout::top_down(egui::Align::Min),
                |ui| {
                    ui.set_max_width(ancho_col);
                    ui.heading("Carrito de Compras");
                    ui.add_space(4.0);

                    let mut total: f64 = 0.0;
                    egui::ScrollArea::both()
                        .id_source("scroll_carrito_venta")
                        .max_width(ancho_col)
                        .max_height(240.0)
                        .show(ui, |ui| {
                            egui::Grid::new("grid_carrito_venta")
                                .striped(true)
                                .spacing([12.0, 6.0])
                                .show(ui, |ui| {
                                    ui.strong("DESCRIPCIÓN");
                                    ui.strong("CANT.");
                                    ui.strong("SUBTOTAL");
                                    ui.end_row();

                                    for item in &self.carrito {
                                        ui.label(&item.descripcion);
                                        ui.label(format!("x{}", item.cantidad));
                                        ui.label(format!("${:.2}", item.get_subtotal()));
                                        ui.end_row();
                                        total += item.get_subtotal();
                                    }
                                });
                        });

                    ui.separator();
                    ui.heading(format!("TOTAL: ${:.2}", total));
                    ui.add_space(6.0);

                    ui.horizontal(|ui| {
                        ui.label("Efectivo:");
                        ui.add(
                            egui::TextEdit::singleline(&mut self.efectivo_ingresado)
                                .hint_text("0.00")
                                .desired_width(120.0),
                        );
                    });
                    ui.add_space(8.0);

                    if ui.button("💳 Procesar Venta y Generar Ticket").clicked() {
                        if self.carrito.is_empty() {
                            aviso_pendiente = Some("El carrito está vacío.".to_string());
                        } else {
                            match self
                                .efectivo_ingresado
                                .trim()
                                .replace(',', ".")
                                .parse::<f64>()
                            {
                                Ok(efectivo) if efectivo.is_finite() && efectivo >= total => {
                                    self.log_ticket = self.servicio_pv.construir_ticket(
                                        &self.carrito,
                                        total,
                                        efectivo,
                                    );
                                    self.servicio_pv.descontar_existencias(&self.carrito);
                                    self.carrito.clear();
                                    self.efectivo_ingresado.clear();
                                }
                                _ => {
                                    aviso_pendiente = Some(
                                        "Ingresa un monto en efectivo válido y mayor o igual al total."
                                            .to_string(),
                                    );
                                }
                            }
                        }
                    }

                    if !self.log_ticket.is_empty() {
                        ui.separator();
                        ui.label("Vista previa del Ticket:");
                        egui::ScrollArea::both()
                            .id_source("scroll_ticket_venta")
                            .max_width(ancho_col)
                            .show(ui, |ui| {
                                ui.code(&self.log_ticket);
                            });
                    }
                },
            );
        });
    });

    if let Some(msg) = aviso_pendiente {
        self.aviso(&msg);
    }
}

            TabPestaña::Inventario => {
                ui.heading(&self.vista_inventario.titulo);

                let mut accion_clic: Option<String> = None;
                ui.horizontal(|ui| {
                    ui.add(
                        egui::TextEdit::singleline(&mut self.texto_busqueda_inventario)
                            .hint_text(&self.vista_inventario.placeholder_busqueda),
                    );
                    if ui.button("🔄 Recargar").clicked() {
                        self.refrescar_inventario();
                    }
                    ui.separator();
                    for a in &self.vista_inventario.acciones {
                        let boton = egui::Button::new(
                            egui::RichText::new(&a.texto).color(egui::Color32::WHITE),
                        )
                        .fill(color_hex(&a.color));
                        if ui.add(boton).clicked() {
                            accion_clic = Some(a.id.clone());
                        }
                    }
                });

                if let Some(s) = &self.seleccionado {
                    ui.label(format!("Seleccionado: {} (ID: {})", s.producto, s.id));
                }
                ui.separator();

                let filtrados = ServicioInventario::filtrar_inventario(
                    &self.inventario,
                    &self.texto_busqueda_inventario,
                );

                let mut nuevo_sel: Option<MInventario> = None;
                egui::ScrollArea::both().show(ui, |ui| {
                    egui::Grid::new("grid_inv").striped(true).show(ui, |ui| {
                        for (_campo, titulo_col) in &self.vista_inventario.columnas {
                            ui.strong(titulo_col);
                        }
                        ui.end_row();

                        for item in &filtrados {
                            let es_sel = self
                                .seleccionado
                                .as_ref()
                                .map_or(false, |s| s.id == item.id);
                            for (campo, _titulo_col) in &self.vista_inventario.columnas {
                                if ui
                                    .selectable_label(es_sel, texto_celda(item, campo))
                                    .clicked()
                                {
                                    nuevo_sel = Some(item.clone());
                                }
                            }
                            ui.end_row();
                        }
                    });
                });

                let filas: Vec<Vec<String>> = filtrados
                    .iter()
                    .map(|it| {
                        self.vista_inventario
                            .columnas
                            .iter()
                            .map(|(c, _)| texto_celda(it, c))
                            .collect()
                    })
                    .collect();

                if let Some(s) = nuevo_sel {
                    self.seleccionado = Some(s);
                }
                if let Some(id) = accion_clic {
                    self.ejecutar_accion(&id, filas);
                }
            }

            TabPestaña::AnalisisIA => {
                ui.heading("Asistente IA de Inventario (Ollama Local)");
                ui.horizontal(|ui| {
                    ui.label("Modelo Ollama:");
                    ui.text_edit_singleline(&mut self.modelo_ollama);
                });

                if ui.button("🚀 Ejecutar Análisis con Ollama").clicked() {
                    self.estado_ia = format!("Consultando Ollama ({}) ...", self.modelo_ollama);
                    let ctx_datos = format!(
                        "Inventario actual con {} ítems.",
                        self.inventario.len()
                    );
                    match ServicioAnalisisIA::consultar_ollama(
                        "http://localhost:11434/api/chat",
                        &self.modelo_ollama,
                        &ctx_datos,
                    ) {
                        Ok(res) => {
                            self.respuesta_ia = res;
                            self.estado_ia = "Análisis completado exitosamente.".to_string();
                        }
                        Err(err) => {
                            self.respuesta_ia =
                                format!("Error al conectar con Ollama:\n{}", err);
                            self.estado_ia = "Falló la llamada a Ollama.".to_string();
                        }
                    }
                }

                if !self.estado_ia.is_empty() {
                    ui.label(&self.estado_ia);
                }
                ui.separator();
                egui::ScrollArea::vertical().show(ui, |ui| {
                    ui.text_edit_multiline(&mut self.respuesta_ia);
                });
            }
        });

        self.mostrar_dialogos(ctx);
    }
}