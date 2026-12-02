package aplication.aplicacionpuntoventa.Modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ServicioCategoria {

    public List<Mcategoria> listarCategoriasConConteo(Connection conn) throws SQLException {
        String sql = """
                SELECT c.ID_CATEGORIA,
                       c.NOMBRE,
                       COUNT(p.Id) AS TotalProductos
                FROM CATEGORIA c
                LEFT JOIN PRODUCTO p ON c.ID_CATEGORIA = p.ID_CATEGORIA
                GROUP BY c.ID_CATEGORIA, c.NOMBRE
                ORDER BY c.NOMBRE ASC
                """;

        List<Mcategoria> lista = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Mcategoria(
                        rs.getInt("ID_CATEGORIA"),
                        rs.getString("NOMBRE"),
                        rs.getInt("TotalProductos")
                ));
            }
        }
        return lista;
    }

    public void agregarCategoria(Connection conn, String nombre) throws SQLException {
        String sql = "INSERT INTO CATEGORIA (NOMBRE) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nombre.trim());
            ps.executeUpdate();
        }
    }

    public void modificarCategoria(Connection conn, int idCategoria, String nuevoNombre) throws SQLException {
        String sql = "UPDATE CATEGORIA SET NOMBRE = ? WHERE ID_CATEGORIA = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoNombre.trim());
            ps.setInt(2, idCategoria);
            ps.executeUpdate();
        }
    }

    public void eliminarCategoria(Connection conn, int idCategoria) throws SQLException {
        String sql = "DELETE FROM CATEGORIA WHERE ID_CATEGORIA = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCategoria);
            ps.executeUpdate();
        }
    }
}