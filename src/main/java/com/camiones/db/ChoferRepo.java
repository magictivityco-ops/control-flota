package com.camiones.db;

import com.camiones.model.Chofer;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class ChoferRepo {

    public List<Chofer> todos() {
        List<Chofer> out = new ArrayList<>();
        try (Statement st = Database.get().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM chofer ORDER BY nombre")) {
            while (rs.next()) {
                out.add(new Chofer(rs.getLong("id"), rs.getString("nombre"), rs.getString("telefono"),
                        rs.getString("licencia"), Jdbc.date(rs, "vence_licencia")));
            }
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
        return out;
    }

    public void guardar(Chofer c) {
        String sql = c.id() == null
                ? "INSERT INTO chofer (nombre, telefono, licencia, vence_licencia) VALUES (?,?,?,?)"
                : "UPDATE chofer SET nombre=?, telefono=?, licencia=?, vence_licencia=? WHERE id=?";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            if (c.id() == null) Jdbc.bind(ps, c.nombre().trim(), c.telefono(), c.licencia(), c.venceLicencia());
            else Jdbc.bind(ps, c.nombre().trim(), c.telefono(), c.licencia(), c.venceLicencia(), c.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public void eliminar(long id) {
        try (PreparedStatement ps = Database.get().prepareStatement("DELETE FROM chofer WHERE id=?")) {
            Jdbc.bind(ps, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }
}
