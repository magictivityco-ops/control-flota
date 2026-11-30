package com.camiones.db;

import com.camiones.model.Viaje;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class ViajeRepo {

    /** Busca viajes; cualquier filtro puede ser null. */
    public List<Viaje> buscar(Long camionId, LocalDate desde, LocalDate hasta) {
        StringBuilder sql = new StringBuilder("""
                SELECT v.*, c.placas AS camion_placas, ch.nombre AS chofer_nombre
                FROM viaje v
                JOIN camion c ON c.id = v.camion_id
                LEFT JOIN chofer ch ON ch.id = v.chofer_id
                WHERE 1=1""");
        List<Object> params = new ArrayList<>();
        if (camionId != null) { sql.append(" AND v.camion_id = ?"); params.add(camionId); }
        if (desde != null) { sql.append(" AND v.fecha >= ?"); params.add(desde); }
        if (hasta != null) { sql.append(" AND v.fecha <= ?"); params.add(hasta); }
        sql.append(" ORDER BY v.fecha DESC, v.id DESC");

        List<Viaje> out = new ArrayList<>();
        try (PreparedStatement ps = Database.get().prepareStatement(sql.toString())) {
            Jdbc.bind(ps, params.toArray());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
        return out;
    }

    public void guardar(Viaje v) {
        String sql = v.id() == null
                ? """
                  INSERT INTO viaje (fecha, camion_id, chofer_id, origen, destino, toneladas, distancia_km, litros,
                      precio_litro, casetas, pago_chofer, gastos_muertos, nota_gastos, carta_porte, monto_factura)
                  VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"""
                : """
                  UPDATE viaje SET fecha=?, camion_id=?, chofer_id=?, origen=?, destino=?, toneladas=?, distancia_km=?,
                      litros=?, precio_litro=?, casetas=?, pago_chofer=?, gastos_muertos=?, nota_gastos=?,
                      carta_porte=?, monto_factura=? WHERE id=?""";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            List<Object> vals = new ArrayList<>(java.util.Arrays.asList(v.fecha(), v.camionId(), v.choferId(),
                    v.origen(), v.destino(), v.toneladas(), v.distanciaKm(), v.litros(), v.precioLitro(), v.casetas(),
                    v.pagoChofer(), v.gastosMuertos(), v.notaGastos(), v.cartaPorte(), v.montoFactura()));
            if (v.id() != null) vals.add(v.id());
            Jdbc.bind(ps, vals.toArray());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public void eliminar(long id) {
        try (PreparedStatement ps = Database.get().prepareStatement("DELETE FROM viaje WHERE id=?")) {
            Jdbc.bind(ps, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    private static Viaje map(ResultSet rs) throws SQLException {
        return new Viaje(rs.getLong("id"), Jdbc.date(rs, "fecha"), rs.getLong("camion_id"),
                Jdbc.longOrNull(rs, "chofer_id"), rs.getString("origen"), rs.getString("destino"),
                rs.getDouble("toneladas"), rs.getDouble("distancia_km"), rs.getDouble("litros"),
                rs.getDouble("precio_litro"), rs.getDouble("casetas"), rs.getDouble("pago_chofer"),
                rs.getDouble("gastos_muertos"), rs.getString("nota_gastos"), rs.getString("carta_porte"),
                rs.getDouble("monto_factura"), rs.getString("camion_placas"), rs.getString("chofer_nombre"));
    }
}
