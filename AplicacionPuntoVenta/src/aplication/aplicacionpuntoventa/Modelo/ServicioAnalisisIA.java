package aplication.aplicacionpuntoventa.Modelo;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.util.List;

public class ServicioAnalisisIA {

    private static final Path RUTA_BD_DISCO = Paths.get(
            System.getProperty("user.home"),
            "AplicacionPuntoVenta",
            "INVENTARIO.accdb"
    ).toAbsolutePath().normalize();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private String obtenerUrlJdbc() throws Exception {
        if (Files.notExists(RUTA_BD_DISCO)) {
            if (RUTA_BD_DISCO.getParent() != null) {
                Files.createDirectories(RUTA_BD_DISCO.getParent());
            }
            try (var in = getClass().getResourceAsStream("/aplication/aplicacionpuntoventa/Resource/INVENTARIO.accdb")) {
                if (in == null) {
                    throw new IllegalStateException("No se encontró INVENTARIO.accdb");
                }
                Files.copy(in, RUTA_BD_DISCO);
            }
        }
        return "jdbc:ucanaccess://" + RUTA_BD_DISCO.toAbsolutePath();
    }

    public String recopilarResumenDatosAccess(List<MInventario> inventario) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== INVENTARIO ACTUAL EN ACCESS ===\n");

        int totalProductos = 0;
        int stockCritico = 0;
        double valorInventario = 0.0;

        for (MInventario p : inventario) {
            totalProductos++;
            int stock = p.getStockActual();
            double costo = p.getCosto();
            valorInventario += (stock * costo);
            if (stock <= 5) {
                stockCritico++;
            }
            sb.append(String.format("- ID:%d | %s | Existencias: %d | Cat: %s | Pres: %s | Costo: $%.2f\n",
                    p.getId(), p.getProducto(), stock, p.getCategoria(), p.getPresentacion(), costo));
        }
        sb.append(String.format("Resumen Inventario -> Total productos: %d, Con stock bajo (<=5): %d, Valor total: $%.2f\n\n",
                totalProductos, stockCritico, valorInventario));

        sb.append("=== HISTORIAL DE VENTAS EN ACCESS ===\n");
        try (Connection conn = DriverManager.getConnection(obtenerUrlJdbc())) {
            String sqlVentas = "SELECT COUNT(*) AS TOTAL_VENTAS, COALESCE(SUM(TOTAL), 0) AS INGRESO_TOTAL, COALESCE(SUM(TARTICULOS), 0) AS UNIDADES FROM VENTAS";
            try (PreparedStatement ps = conn.prepareStatement(sqlVentas);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    sb.append(String.format("Ventas registradas: %d | Ingresos acumulados: $%.2f | Artículos vendidos: %d\n",
                            rs.getInt("TOTAL_VENTAS"), rs.getDouble("INGRESO_TOTAL"), rs.getInt("UNIDADES")));
                }
            }

            String sqlTop = "SELECT Producto, SUM(Cantidad) AS VENDIDOS, SUM(Cantidad * Costo) AS MONTO " +
                            "FROM VENTADETALLE GROUP BY Producto ORDER BY SUM(Cantidad) DESC";
            try (PreparedStatement ps = conn.prepareStatement(sqlTop);
                 ResultSet rs = ps.executeQuery()) {
                sb.append("Productos con movimiento en ventas:\n");
                boolean hayDetalle = false;
                while (rs.next()) {
                    hayDetalle = true;
                    sb.append(String.format("- %s: %d unidades vendidas ($%.2f)\n",
                            rs.getString("Producto"), rs.getInt("VENDIDOS"), rs.getDouble("MONTO")));
                }
                if (!hayDetalle) {
                    sb.append("- (Aún no hay registros en VENTADETALLE; basar recomendaciones en las existencias y costos actuales).\n");
                }
            }
        } catch (Exception e) {
            sb.append("Nota: No se pudieron leer tablas de ventas (").append(e.getMessage()).append(").\n");
        }

        return sb.toString();
    }

    public String consultarOllama(String endpoint, String modelo, String contextoDatos) throws Exception {
        String promptSistema =
                "Eres un analista experto en retail y gestión de inventarios para la tienda de abarrotes y materias primas 'La Rosita'. " +
                "Analiza los datos reales proporcionados de Access y responde exclusivamente en español, de forma clara, ejecutiva y directa, " +
                "dividiendo tu respuesta exactamente en dos secciones:\n\n" +
                "1. ANÁLISIS DE VENTAS:\n" +
                "- Evalúa el comportamiento de ventas, ingresos, rotación por categoría y productos estrella o sin movimiento.\n\n" +
                "2. REABASTECIMIENTO SUGERIDO:\n" +
                "- Lista de productos prioritarios a resurtir (especialmente los que tienen existencias bajas <= 5 o alta demanda), " +
                "indicando cantidad sugerida de compra y justificación breve.";

        String jsonBody = "{"
                + "\"model\":\"" + escaparJson(modelo) + "\","
                + "\"stream\":false,"
                + "\"options\":{\"temperature\":0.3},"
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escaparJson(promptSistema) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escaparJson(contextoDatos) + "\"}"
                + "]"
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new RuntimeException("Error HTTP " + response.statusCode() + " al conectar con Ollama.");
        }

        return extraerContenidoRespuesta(response.body());
    }

    private String extraerContenidoRespuesta(String json) {
        String clave = "\"content\":\"";
        int inicio = json.indexOf(clave);
        if (inicio == -1) {
            return "No se recibió respuesta válida de Ollama.";
        }
        inicio += clave.length();
        StringBuilder resultado = new StringBuilder();
        boolean escapado = false;

        for (int i = inicio; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escapado) {
                switch (c) {
                    case 'n': resultado.append('\n'); break;
                    case 'r': resultado.append('\r'); break;
                    case 't': resultado.append('\t'); break;
                    case '"': resultado.append('"'); break;
                    case '\\': resultado.append('\\'); break;
                    default: resultado.append(c); break;
                }
                escapado = false;
            } else if (c == '\\') {
                escapado = true;
            } else if (c == '"') {
                break;
            } else {
                resultado.append(c);
            }
        }
        return resultado.toString().trim();
    }

    private String escaparJson(String texto) {
        if (texto == null) return "";
        return texto.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}