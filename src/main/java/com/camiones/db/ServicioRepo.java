package com.camiones.db;

import com.camiones.model.Servicio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class ServicioRepo {

    public List<Servicio> todos() {
        List<Servicio> out = new ArrayList<>();
        try (Statement st = Database.get().createStatement();
             ResultSet rs = st.executeQuery("""
                     SELECT s.*, c.placas AS camion_placas FROM servicio s
                     JOIN camion c ON c.id = s.camion_id
                     ORDER BY s.fecha DESC, s.id DESC""")) {
            while (rs.next()) {
                out.add(new Servicio(rs.getLong("id"), rs.getLong("camion_id"), Jdbc.date(rs, "fecha"),
                        rs.getDouble("km"), rs.getString("descripcion"), rs.getDouble("costo"),
                        rs.getString("camion_placas")));
            }
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
        return out;
    }

    /**
     * Registra un servicio y reinicia el contador del camión: el próximo servicio se calcula desde este km.
     * Si el km del servicio es mayor que el odómetro registrado, también se actualiza el odómetro.
     */
    public void registrar(Servicio s) {
        Connection c = Database.get();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO servicio (camion_id, fecha, km, descripcion, costo) VALUES (?,?,?,?,?)")) {
                Jdbc.bind(ps, s.camionId(), s.fecha(), s.km(), s.descripcion(), s.costo());
                ps.executeUpdate();
            }
            recalcularUltimoServicio(c, s.camionId());
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE camion SET km_actual = MAX(km_actual, ?) WHERE id = ?")) {
                Jdbc.bind(ps, s.km(), s.camionId());
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            rollback(c);
            throw Jdbc.wrap(e);
        } finally {
            autoCommit(c);
        }
    }

    public void eliminar(Servicio s) {
        Connection c = Database.get();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM servicio WHERE id=?")) {
                Jdbc.bind(ps, s.id());
                ps.executeUpdate();
            }
            recalcularUltimoServicio(c, s.camionId());
            c.commit();
        } catch (SQLException e) {
            rollback(c);
            throw Jdbc.wrap(e);
        } finally {
            autoCommit(c);
        }
    }

    /** km_ultimo_servicio = el km más alto registrado en el historial (si hay historial). */
    private static void recalcularUltimoServicio(Connection c, long camionId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE camion SET km_ultimo_servicio = (SELECT MAX(km) FROM servicio WHERE camion_id = ?)
                WHERE id = ? AND EXISTS (SELECT 1 FROM servicio WHERE camion_id = ?)""")) {
            Jdbc.bind(ps, camionId, camionId, camionId);
            ps.executeUpdate();
        }
    }

    private static void rollback(Connection c) {
        try { c.rollback(); } catch (SQLException ignored) { }
    }

    private static void autoCommit(Connection c) {
        try { c.setAutoCommit(true); } catch (SQLException ignored) { }
    }
}
