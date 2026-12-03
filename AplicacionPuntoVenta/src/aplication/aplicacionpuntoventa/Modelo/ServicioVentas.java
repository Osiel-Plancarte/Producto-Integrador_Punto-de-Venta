package aplication.aplicacionpuntoventa.Modelo;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JRDesignBand;
import net.sf.jasperreports.engine.design.JRDesignExpression;
import net.sf.jasperreports.engine.design.JRDesignField;
import net.sf.jasperreports.engine.design.JRDesignImage;
import net.sf.jasperreports.engine.design.JRDesignParameter;
import net.sf.jasperreports.engine.design.JRDesignStaticText;
import net.sf.jasperreports.engine.design.JRDesignTextField;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.type.HorizontalTextAlignEnum;
import net.sf.jasperreports.engine.type.ScaleImageEnum;
import net.sf.jasperreports.engine.type.VerticalTextAlignEnum;

public class ServicioVentas {

    private static final Path RUTA_BD_DISCO = Paths.get(
            System.getProperty("user.home"),
            "AplicacionPuntoVenta",
            "INVENTARIO.accdb"
    ).toAbsolutePath().normalize();

    private String obtenerUrlJdbc() throws Exception {
        if (Files.notExists(RUTA_BD_DISCO)) {
            if (RUTA_BD_DISCO.getParent() != null) {
                Files.createDirectories(RUTA_BD_DISCO.getParent());
            }
            try (var in = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/INVENTARIO.accdb")) {
                if (in == null) {
                    throw new IllegalStateException("No se encontro INVENTARIO.accdb en " + RUTA_BD_DISCO.toAbsolutePath());
                }
                Files.copy(in, RUTA_BD_DISCO);
            }
        }
        return "jdbc:ucanaccess://" + RUTA_BD_DISCO.toAbsolutePath();
    }

    public void imprimirTablasDisponibles() throws Exception {
        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             ResultSet rs = conn.getMetaData().getTables(null, null, "%", new String[]{"TABLE"})) {
            System.out.println("=== TABLAS EN LA BD ===");
            while (rs.next()) {
                System.out.println("- " + rs.getString("TABLE_NAME"));
            }
        }
    }

    public MVenta guardarVentaEnAccess(List<MItemCarrito> items, double pago, double tasaIva) throws Exception {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("El carrito esta vacio.");
        }

        LocalDateTime ahora = LocalDateTime.now();

        int totalArticulos = 0;
        double subtotal = 0.0;
        for (MItemCarrito item : items) {
            totalArticulos += item.getCantidad();
            subtotal += item.getSubtotal();
        }

        double impuesto = subtotal * tasaIva;
        double total = subtotal + impuesto;
        double cambio = pago - total;
        double gananciaEstimada = subtotal * 0.25;

        String sqlVenta = "INSERT INTO VENTAS (FECHA, TARTICULOS, SUBTOTAL, IVA, TOTAL, CAMBIO, PAGO) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlUltimoFolio = "SELECT MAX(FOLIO) AS ULTIMO_FOLIO FROM VENTAS";
        String sqlDetalle = "INSERT INTO VENTADETALLE (FOLIO, Id, Producto, Cantidad, Costo) VALUES (?, ?, ?, ?, ?)";
        String sqlStock = "UPDATE INVENTARIO SET Existencia = Existencia - ? WHERE Id = ? AND Existencia >= ?";

        int folioGenerado = 0;

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc())) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psVenta = conn.prepareStatement(sqlVenta)) {
                    psVenta.setTimestamp(1, Timestamp.valueOf(ahora));
                    psVenta.setInt(2, totalArticulos);
                    psVenta.setDouble(3, subtotal);
                    psVenta.setDouble(4, impuesto);
                    psVenta.setDouble(5, total);
                    psVenta.setDouble(6, cambio);
                    psVenta.setDouble(7, pago);
                    psVenta.executeUpdate();
                }

                try (PreparedStatement psFolio = conn.prepareStatement(sqlUltimoFolio);
                     ResultSet rsFolio = psFolio.executeQuery()) {
                    if (rsFolio.next()) {
                        folioGenerado = rsFolio.getInt("ULTIMO_FOLIO");
                    }
                }

                if (folioGenerado <= 0) {
                    throw new IllegalStateException("No se pudo obtener el FOLIO generado en VENTAS.");
                }

                try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle);
                     PreparedStatement psStock = conn.prepareStatement(sqlStock)) {

                    for (MItemCarrito item : items) {
                        int idProducto;
                        try {
                            idProducto = Integer.parseInt(item.getCodigo());
                        } catch (NumberFormatException e) {
                            throw new IllegalArgumentException("Código inválido: " + item.getCodigo());
                        }

                        psStock.setInt(1, item.getCantidad());
                        psStock.setInt(2, idProducto);
                        psStock.setInt(3, item.getCantidad());
                        if (psStock.executeUpdate() != 1) {
                            throw new IllegalStateException("Existencia insuficiente para: " + item.getDescripcion());
                        }

                        psDetalle.setInt(1, folioGenerado);
                        psDetalle.setInt(2, idProducto);
                        psDetalle.setString(3, item.getDescripcion());
                        psDetalle.setInt(4, item.getCantidad());
                        psDetalle.setDouble(5, item.getPrecio());
                        psDetalle.executeUpdate();
                    }
                }

                conn.commit();
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        }

        MVenta ventaCreada = new MVenta(
                String.valueOf(folioGenerado),
                ahora,
                totalArticulos,
                subtotal,
                impuesto,
                total,
                pago,
                cambio,
                gananciaEstimada
        );
        RepositorioVentas.agregarVenta(ventaCreada);
        return ventaCreada;
    }

    public List<MVenta> cargarVentasDesdeAccess() throws Exception {
        List<MVenta> ventas = new ArrayList<>();
        String sql = "SELECT FOLIO, FECHA, PAGO, TARTICULOS, SUBTOTAL, IVA, TOTAL, CAMBIO FROM VENTAS ORDER BY FOLIO DESC";

        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc());
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String folio = String.valueOf(rs.getObject("FOLIO"));
                Timestamp ts = rs.getTimestamp("FECHA");
                LocalDateTime fechaHora = (ts != null) ? ts.toLocalDateTime() : LocalDateTime.now();
                double pago = rs.getDouble("PAGO");
                int numArticulos = rs.getInt("TARTICULOS");
                double subtotal = rs.getDouble("SUBTOTAL");
                double impuesto = rs.getDouble("IVA");
                double total = rs.getDouble("TOTAL");
                double cambio = rs.getDouble("CAMBIO");
                double gananciaEstimada = subtotal * 0.25;

                ventas.add(new MVenta(folio, fechaHora, numArticulos, subtotal, impuesto, total, pago, cambio, gananciaEstimada));
            }
        }

        System.out.println("Ventas cargadas desde Access: " + ventas.size());
        RepositorioVentas.establecerDatos(ventas);
        return ventas;
    }

    public static class FilaReporteVenta {
        private final String folio;
        private final String fechaHora;
        private final int numArticulos;
        private final double subtotal;
        private final double impuesto;
        private final double total;
        private final double pago;
        private final double cambio;

        public FilaReporteVenta(String folio, String fechaHora, int numArticulos,
                                double subtotal, double impuesto, double total,
                                double pago, double cambio) {
            this.folio = folio;
            this.fechaHora = fechaHora;
            this.numArticulos = numArticulos;
            this.subtotal = subtotal;
            this.impuesto = impuesto;
            this.total = total;
            this.pago = pago;
            this.cambio = cambio;
        }

        public String getFolio() { return folio; }
        public String getFechaHora() { return fechaHora; }
        public int getNumArticulos() { return numArticulos; }
        public double getSubtotal() { return subtotal; }
        public double getImpuesto() { return impuesto; }
        public double getTotal() { return total; }
        public double getPago() { return pago; }
        public double getCambio() { return cambio; }
    }

    public void exportarReporteVentasPdf(
            String rangoTexto,
            String ventaBruta,
            String gananciaEstimada,
            String ticketPromedio,
            String numTickets,
            List<MVenta> ventasVisibles,
            String rutaArchivoPdf
    ) throws Exception {
        JasperDesign design = new JasperDesign();
        design.setName("reporte_ventas");
        design.setPageWidth(792);
        design.setPageHeight(612);
        design.setColumnWidth(752);
        design.setLeftMargin(20);
        design.setRightMargin(20);
        design.setTopMargin(20);
        design.setBottomMargin(20);

        addParam(design, "P_LOGO", InputStream.class);
        addParam(design, "P_RANGO", String.class);
        addParam(design, "P_VENTA_BRUTA", String.class);
        addParam(design, "P_GANANCIA", String.class);
        addParam(design, "P_TICKET_PROMEDIO", String.class);
        addParam(design, "P_NUM_TICKETS", String.class);

        addField(design, "folio", String.class);
        addField(design, "fechaHora", String.class);
        addField(design, "numArticulos", Integer.class);
        addField(design, "subtotal", Double.class);
        addField(design, "impuesto", Double.class);
        addField(design, "total", Double.class);
        addField(design, "pago", Double.class);
        addField(design, "cambio", Double.class);

        // Banda Title
        JRDesignBand titleBand = new JRDesignBand();
        titleBand.setHeight(112);

        InputStream logoStream = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/logo.jpeg");
        if (logoStream != null) {
            JRDesignImage img = new JRDesignImage(design);
            img.setX(0);
            img.setY(0);
            img.setWidth(56);
            img.setHeight(56);
            img.setScaleImage(ScaleImageEnum.RETAIN_SHAPE);
            JRDesignExpression imgExpr = new JRDesignExpression();
            imgExpr.setText("$P{P_LOGO}");
            img.setExpression(imgExpr);
            titleBand.addElement(img);
        }

        JRDesignStaticText lblTitulo = new JRDesignStaticText(design);
        lblTitulo.setX(66);
        lblTitulo.setY(0);
        lblTitulo.setWidth(460);
        lblTitulo.setHeight(28);
        lblTitulo.setFontSize(18f);
        lblTitulo.setBold(true);
        lblTitulo.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
        lblTitulo.setText("Reporte General de Ventas - LA ROSITA");
        titleBand.addElement(lblTitulo);

        JRDesignTextField txtRango = new JRDesignTextField(design);
        txtRango.setX(66);
        txtRango.setY(28);
        txtRango.setWidth(460);
        txtRango.setHeight(20);
        txtRango.setFontSize(10f);
        txtRango.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
        JRDesignExpression exprRango = new JRDesignExpression();
        exprRango.setText("\"Periodo / Filtro: \" + ($P{P_RANGO} != null ? $P{P_RANGO} : \"Todos\")");
        txtRango.setExpression(exprRango);
        titleBand.addElement(txtRango);

        addKpiBox(design, titleBand, 0, 68, 180, 36, "\"VENTA BRUTA: \" + $P{P_VENTA_BRUTA}");
        addKpiBox(design, titleBand, 190, 68, 185, 36, "\"GANANCIA ESTIMADA: \" + $P{P_GANANCIA}");
        addKpiBox(design, titleBand, 385, 68, 185, 36, "\"TICKET PROMEDIO: \" + $P{P_TICKET_PROMEDIO}");
        addKpiBox(design, titleBand, 580, 68, 172, 36, "\"N° DE TICKETS: \" + $P{P_NUM_TICKETS}");

        design.setTitle(titleBand);

        // Columnas de la tabla
        String[] headers = {"FOLIO", "FECHA / HORA", "NUM. ARTICULOS", "SUBTOTAL", "IVA", "TOTAL", "PAGO", "CAMBIO"};
        String[] fields = {"folio", "fechaHora", "numArticulos", "subtotal", "impuesto", "total", "pago", "cambio"};
        int[] widths = {60, 150, 95, 90, 80, 90, 92, 95};

        JRDesignBand colHeader = new JRDesignBand();
        colHeader.setHeight(24);

        JRDesignBand detailBand = new JRDesignBand();
        detailBand.setHeight(22);

        int x = 0;
        for (int i = 0; i < headers.length; i++) {
            JRDesignStaticText st = new JRDesignStaticText(design);
            st.setX(x);
            st.setY(0);
            st.setWidth(widths[i]);
            st.setHeight(24);
            st.setBold(true);
            st.setFontSize(9.5f);
            st.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
            st.setHorizontalTextAlign(i >= 2 ? HorizontalTextAlignEnum.RIGHT : HorizontalTextAlignEnum.LEFT);
            st.getLineBox().getPen().setLineWidth(0.8f);
            st.setText(headers[i]);
            colHeader.addElement(st);

            JRDesignTextField tf = new JRDesignTextField(design);
            tf.setX(x);
            tf.setY(0);
            tf.setWidth(widths[i]);
            tf.setHeight(22);
            tf.setFontSize(9.5f);
            tf.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
            tf.setHorizontalTextAlign(i >= 2 ? HorizontalTextAlignEnum.RIGHT : HorizontalTextAlignEnum.LEFT);
            tf.getLineBox().getPen().setLineWidth(0.5f);
            JRDesignExpression exprField = new JRDesignExpression();
            exprField.setText("$F{" + fields[i] + "}");
            tf.setExpression(exprField);
            detailBand.addElement(tf);

            x += widths[i];
        }

        design.setColumnHeader(colHeader);
        ((net.sf.jasperreports.engine.design.JRDesignSection) design.getDetailSection()).addBand(detailBand);

        JasperReport jasperReport = JasperCompileManager.compileReport(design);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        List<FilaReporteVenta> filas = new ArrayList<>();
        if (ventasVisibles != null) {
            for (MVenta v : ventasVisibles) {
                String fechaStr = (v.getFechaHora() != null) ? v.getFechaHora().format(fmt) : "";
                filas.add(new FilaReporteVenta(
                        v.getFolio(),
                        fechaStr,
                        v.getNumArticulos(),
                        v.getSubtotal(),
                        v.getImpuesto(),
                        v.getTotal(),
                        v.getPago(),
                        v.getCambio()
                ));
            }
        }

        Map<String, Object> parametros = new HashMap<>();
        parametros.put("P_LOGO", logoStream);
        parametros.put("P_RANGO", rangoTexto);
        parametros.put("P_VENTA_BRUTA", ventaBruta);
        parametros.put("P_GANANCIA", gananciaEstimada);
        parametros.put("P_TICKET_PROMEDIO", ticketPromedio);
        parametros.put("P_NUM_TICKETS", numTickets);

        JRDataSource dataSource = new JRDataSource() {
            private int index = -1;

            @Override
            public boolean next() {
                index++;
                return index < filas.size();
            }

            @Override
            public Object getFieldValue(JRField jrField) {
                FilaReporteVenta fila = filas.get(index);
                return switch (jrField.getName()) {
                    case "folio" -> fila.getFolio();
                    case "fechaHora" -> fila.getFechaHora();
                    case "numArticulos" -> fila.getNumArticulos();
                    case "subtotal" -> fila.getSubtotal();
                    case "impuesto" -> fila.getImpuesto();
                    case "total" -> fila.getTotal();
                    case "pago" -> fila.getPago();
                    case "cambio" -> fila.getCambio();
                    default -> null;
                };
            }
        };

        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parametros, dataSource);
        JasperExportManager.exportReportToPdfFile(jasperPrint, rutaArchivoPdf);
    }

    private void addParam(JasperDesign design, String name, Class<?> clazz) throws Exception {
        JRDesignParameter param = new JRDesignParameter();
        param.setName(name);
        param.setValueClass(clazz);
        design.addParameter(param);
    }

    private void addField(JasperDesign design, String name, Class<?> clazz) throws Exception {
        JRDesignField field = new JRDesignField();
        field.setName(name);
        field.setValueClass(clazz);
        design.addField(field);
    }

    private void addKpiBox(JasperDesign design, JRDesignBand band, int x, int y, int w, int h, String exprText) {
        JRDesignTextField tf = new JRDesignTextField(design);
        tf.setX(x);
        tf.setY(y);
        tf.setWidth(w);
        tf.setHeight(h);
        tf.setBold(true);
        tf.setFontSize(9.5f);
        tf.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
        tf.getLineBox().getPen().setLineWidth(0.8f);
        JRDesignExpression expr = new JRDesignExpression();
        expr.setText(exprText);
        tf.setExpression(expr);
        band.addElement(tf);
    }
}