package com.camiones.db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

/** Utilerías pequeñas para JDBC. */
final class Jdbc {

    private Jdbc() {}

    static LocalDate date(ResultSet rs, String col) throws SQLException {
        String s = rs.getString(col);
        return s == null || s.isBlank() ? null : LocalDate.parse(s);
    }

    static Long longOrNull(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }

    static Integer intOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    static void bind(PreparedStatement ps, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            Object v = values[i];
            int idx = i + 1;
            switch (v) {
                case null -> ps.setNull(idx, Types.NULL);
                case LocalDate d -> ps.setString(idx, d.toString());
                case Double d -> ps.setDouble(idx, d);
                case Integer n -> ps.setInt(idx, n);
                case Long n -> ps.setLong(idx, n);
                default -> ps.setString(idx, v.toString());
            }
        }
    }

    static RuntimeException wrap(SQLException e) {
        String m = String.valueOf(e.getMessage());
        String msg;
        if (m.contains("UNIQUE") && m.contains("placas")) msg = "Ya existe un camión con esas placas.";
        else if (m.contains("FOREIGN KEY")) msg = "No se puede eliminar porque tiene viajes registrados.";
        else msg = "Error de base de datos: " + m;
        return new DataException(msg, e);
    }
}
