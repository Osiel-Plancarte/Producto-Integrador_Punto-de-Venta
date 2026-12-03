mod models;
mod services;
mod db;
mod reports;
mod gui;

use eframe::egui;
use gui::AppPuntoVenta;

fn main() -> eframe::Result<()> {
    println!("Iniciando Punto de Venta La Rosita (Ported to Rust 2021 Edition)...");

    let native_options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_inner_size([1100.0, 750.0])
            .with_title("Punto de Venta - La Rosita (Rust Edition)"),
        ..Default::default()
    };

    eframe::run_native(
        "La Rosita POS",
        native_options,
        Box::new(|cc| Box::new(AppPuntoVenta::new(cc))),
    )
}
