package com.camiones.db;

import com.camiones.model.Camion;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class CamionRepo {

    public List<Camion> todos() {
        List<Camion> out = new ArrayList<>();
        try (Statement st = Database.get().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM camion ORDER BY placas")) {
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
        return out;
    }

    public void guardar(Camion c) {
        Object[] vals = {c.placas().trim().toUpperCase(), c.marca(), c.modelo(), c.anio(), c.color(), c.kmActual(),
                c.intervaloServicio(), c.kmUltimoServicio(), c.venceSeguro(), c.venceVerificacion()};
        String sql = c.id() == null
                ? "INSERT INTO camion (placas, marca, modelo, anio, color, km_actual, intervalo_servicio, km_ultimo_servicio, vence_seguro, vence_verificacion) VALUES (?,?,?,?,?,?,?,?,?,?)"
                : "UPDATE camion SET placas=?, marca=?, modelo=?, anio=?, color=?, km_actual=?, intervalo_servicio=?, km_ultimo_servicio=?, vence_seguro=?, vence_verificacion=? WHERE id=?";
        if (c.id() != null) {
            vals = java.util.Arrays.copyOf(vals, vals.length + 1);
            vals[vals.length - 1] = c.id();
        }
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            Jdbc.bind(ps, vals);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public void actualizarKm(long id, double km) {
        try (PreparedStatement ps = Database.get().prepareStatement("UPDATE camion SET km_actual=? WHERE id=?")) {
            Jdbc.bind(ps, km, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public void sumarKm(long id, double km) {
        try (PreparedStatement ps = Database.get().prepareStatement("UPDATE camion SET km_actual = km_actual + ? WHERE id=?")) {
            Jdbc.bind(ps, km, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public void eliminar(long id) {
        try (PreparedStatement ps = Database.get().prepareStatement("DELETE FROM camion WHERE id=?")) {
            Jdbc.bind(ps, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    private static Camion map(ResultSet rs) throws SQLException {
        return new Camion(rs.getLong("id"), rs.getString("placas"), rs.getString("marca"), rs.getString("modelo"),
                Jdbc.intOrNull(rs, "anio"), rs.getString("color"), rs.getDouble("km_actual"),
                rs.getDouble("intervalo_servicio"), rs.getDouble("km_ultimo_servicio"),
                Jdbc.date(rs, "vence_seguro"), Jdbc.date(rs, "vence_verificacion"));
    }
}
