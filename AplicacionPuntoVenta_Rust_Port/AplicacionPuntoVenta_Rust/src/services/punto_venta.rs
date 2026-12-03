use crate::models::{MInventario, MItemCarrito};
use chrono::Local;

pub struct ServicioPuntoVenta {
    pub lista_productos: Vec<MInventario>,
}

impl ServicioPuntoVenta {
    pub fn new(lista_productos: Vec<MInventario>) -> Self {
        Self { lista_productos }
    }

    pub fn descontar_existencias(&mut self, carrito: &[MItemCarrito]) {
        for item in carrito {
            for inv in &mut self.lista_productos {
                if inv.id.to_string() == item.codigo || inv.producto.eq_ignore_ascii_case(&item.descripcion) {
                    let nuevo_stock = (inv.stock_actual - item.cantidad).max(0);
                    inv.stock_actual = nuevo_stock;
                    break;
                }
            }
        }
    }

    pub fn agregar_producto_a_carrito(&self, carrito: &mut Vec<MItemCarrito>, producto: &MInventario, cantidad: i32) {
        for item in carrito.iter_mut() {
            if item.descripcion.eq_ignore_ascii_case(&producto.producto) {
                item.cantidad += cantidad;
                return;
            }
        }

        carrito.push(MItemCarrito {
            codigo: producto.id.to_string(),
            descripcion: producto.producto.clone(),
            precio: producto.costo,
            cantidad,
        });
    }

    pub fn construir_ticket(&self, carrito: &[MItemCarrito], total: f64, efectivo: f64) -> String {
        let mut ticket = String::new();
        ticket.push_str("========================================\n");
        ticket.push_str("           PUNTO DE VENTA - TICKET      \n");
        ticket.push_str("========================================\n");
        ticket.push_str(&format!("Fecha: {}\n", Local::now().format("%Y-%m-%d %H:%M:%S")));
        ticket.push_str("Caja: Activa #1 - Turno Matutino\n");
        ticket.push_str("----------------------------------------\n");
        ticket.push_str(&format!("{:<20} {:<5} {:>10}\n", "PRODUCTO", "CANT", "SUBTOTAL"));
        ticket.push_str("----------------------------------------\n");

        for item in carrito {
            let desc_corta = if item.descripcion.len() > 20 {
                format!("{}...", &item.descripcion[..17])
            } else {
                item.descripcion.clone()
            };
            ticket.push_str(&format!("{:<20} x{:<4} ${:>10.2}\n", desc_corta, item.cantidad, item.get_subtotal()));
        }

        ticket.push_str("----------------------------------------\n");
        ticket.push_str(&format!("TOTAL: ${:>10.2}\n", total));
        ticket.push_str(&format!("EFECTIVO: ${:>10.2}\n", efectivo));
        ticket.push_str(&format!("CAMBIO: ${:>10.2}\n", efectivo - total));
        ticket.push_str("========================================\n");
        ticket.push_str("       ¡GRACIAS POR SU COMPRA!          \n");
        ticket.push_str("========================================\n");

        ticket
    }
}
