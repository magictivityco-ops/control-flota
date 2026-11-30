package com.camiones.db;

import com.camiones.model.Camion;
import com.camiones.model.Chofer;
import com.camiones.model.Servicio;
import com.camiones.model.Viaje;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/** Carga datos de muestra la primera vez (base vacía) para el demo. */
public final class DatosEjemplo {

    private DatosEjemplo() {}

    /**
     * Carga la demo solo la primera vez que se crea la base. Se marca con PRAGMA user_version, así que si el
     * usuario después borra todo para empezar con sus datos reales, la demo no vuelve a aparecer.
     */
    public static void cargarSiEsPrimeraVez() {
        try (Statement st = Database.get().createStatement()) {
            int version;
            try (ResultSet rs = st.executeQuery("PRAGMA user_version")) {
                version = rs.next() ? rs.getInt(1) : 0;
            }
            if (version >= 1) return;
            if (baseVacia()) cargar();
            st.execute("PRAGMA user_version = 1");
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public static boolean baseVacia() {
        try (Statement st = Database.get().createStatement();
             ResultSet rs = st.executeQuery("SELECT (SELECT COUNT(*) FROM camion) + (SELECT COUNT(*) FROM chofer)")) {
            return rs.next() && rs.getLong(1) == 0;
        } catch (SQLException e) {
            throw Jdbc.wrap(e);
        }
    }

    public static void cargar() {
        LocalDate hoy = LocalDate.now();
        CamionRepo camiones = new CamionRepo();
        ChoferRepo choferes = new ChoferRepo();

        camiones.guardar(new Camion(null, "45-AK-7F", "Kenworth", "T800", 2015, "Negro",
                412_300, 35_000, 380_000, hoy.plusMonths(7), hoy.plusDays(18)));
        camiones.guardar(new Camion(null, "21-AN-3B", "Freightliner", "Cascadia", 2018, "Blanco",
                301_200, 35_000, 265_000, hoy.minusDays(4), hoy.plusMonths(4)));
        camiones.guardar(new Camion(null, "88-AH-9K", "International", "ProStar", 2020, "Rojo",
                154_200, 35_000, 140_000, hoy.plusMonths(10), hoy.plusMonths(2)));

        choferes.guardar(new Chofer(null, "Juan Pérez López", "33 1234 5678", "LFA-4521876", hoy.plusDays(12)));
        choferes.guardar(new Chofer(null, "Miguel Ángel Ramírez", "33 8765 4321", "LFB-7736120", hoy.plusYears(2)));
        choferes.guardar(new Chofer(null, "Roberto Sánchez", "33 5555 0101", "LFE-1190334", hoy.minusDays(2)));

        var cs = camiones.todos();       // ordenados por placas: 21-AN-3B, 45-AK-7F, 88-AH-9K
        var chs = choferes.todos();      // ordenados por nombre: Juan, Miguel, Roberto
        long freight = cs.get(0).id(), kenworth = cs.get(1).id(), inter = cs.get(2).id();
        long juan = chs.get(0).id(), miguel = chs.get(1).id(), roberto = chs.get(2).id();

        ViajeRepo viajes = new ViajeRepo();
        viajes.guardar(v(hoy.minusDays(40), kenworth, juan, "Guadalajara", "Monterrey", 28, 1_590, 640, 24.5, 6_820, 4_500, 1_200, "Ponchadura llanta trasera", "CP-1041", 58_000));
        viajes.guardar(v(hoy.minusDays(33), freight, miguel, "Guadalajara", "CDMX", 25, 1_080, 410, 24.5, 4_950, 3_500, 500, "Federal", "CP-1042", 39_500));
        viajes.guardar(v(hoy.minusDays(26), inter, roberto, "Manzanillo", "Guadalajara", 30, 610, 230, 24.8, 2_310, 2_200, 0, null, "CP-1043", 24_000));
        viajes.guardar(v(hoy.minusDays(18), kenworth, juan, "Guadalajara", "Querétaro", 27, 700, 270, 24.9, 2_640, 2_500, 350, "Maniobras", "CP-1044", 26_500));
        viajes.guardar(v(hoy.minusDays(9), freight, miguel, "Guadalajara", "Tijuana", 24, 4_400, 1_720, 25.1, 9_870, 9_000, 2_100, "Federal y desponchada", "CP-1045", 112_000));
        viajes.guardar(v(hoy.minusDays(3), inter, roberto, "Guadalajara", "León", 26, 440, 168, 25.1, 1_480, 1_800, 0, null, "CP-1046", 17_500));

        ServicioRepo servicios = new ServicioRepo();
        servicios.registrar(new Servicio(null, kenworth, hoy.minusMonths(5), 380_000, "Cambio de aceite y filtros", 9_800, null));
        servicios.registrar(new Servicio(null, freight, hoy.minusMonths(4), 265_000, "Cambio de aceite", 8_900, null));
        servicios.registrar(new Servicio(null, inter, hoy.minusMonths(2), 140_000, "Cambio de aceite", 8_600, null));
    }

    private static Viaje v(LocalDate fecha, long camion, long chofer, String origen, String destino, double ton,
                           double km, double litros, double precio, double casetas, double pagoChofer,
                           double muertos, String nota, String cp, double factura) {
        return new Viaje(null, fecha, camion, chofer, origen, destino, ton, km, litros, precio, casetas, pagoChofer,
                muertos, nota, cp, factura, null, null);
    }
}
