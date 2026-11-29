package com.camiones.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Conexión única a la base SQLite local y creación del esquema. */
public final class Database {

    private static Connection conn;
    private static Path dbPath;

    private Database() {}

    public static synchronized Connection get() {
        if (conn == null) {
            try {
                Path dir = Path.of(System.getProperty("user.home"), "ControlFlota");
                Files.createDirectories(dir);
                dbPath = dir.resolve("flota.db");
                conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
                try (Statement st = conn.createStatement()) {
                    st.execute("PRAGMA foreign_keys = ON");
                }
                crearEsquema();
            } catch (Exception e) {
                throw new IllegalStateException("No se pudo abrir la base de datos: " + e.getMessage(), e);
            }
        }
        return conn;
    }

    public static Path path() {
        get();
        return dbPath;
    }

    private static void crearEsquema() throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS camion (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    placas TEXT NOT NULL UNIQUE,
                    marca TEXT, modelo TEXT, anio INTEGER, color TEXT,
                    km_actual REAL NOT NULL DEFAULT 0,
                    intervalo_servicio REAL NOT NULL DEFAULT 35000,
                    km_ultimo_servicio REAL NOT NULL DEFAULT 0,
                    vence_seguro TEXT,
                    vence_verificacion TEXT
                )""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS chofer (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nombre TEXT NOT NULL,
                    telefono TEXT,
                    licencia TEXT,
                    vence_licencia TEXT
                )""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS viaje (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    fecha TEXT NOT NULL,
                    camion_id INTEGER NOT NULL REFERENCES camion(id),
                    chofer_id INTEGER REFERENCES chofer(id) ON DELETE SET NULL,
                    origen TEXT, destino TEXT,
                    toneladas REAL NOT NULL DEFAULT 0,
                    distancia_km REAL NOT NULL DEFAULT 0,
                    litros REAL NOT NULL DEFAULT 0,
                    precio_litro REAL NOT NULL DEFAULT 0,
                    casetas REAL NOT NULL DEFAULT 0,
                    pago_chofer REAL NOT NULL DEFAULT 0,
                    gastos_muertos REAL NOT NULL DEFAULT 0,
                    nota_gastos TEXT,
                    carta_porte TEXT,
                    monto_factura REAL NOT NULL DEFAULT 0
                )""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS servicio (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    camion_id INTEGER NOT NULL REFERENCES camion(id) ON DELETE CASCADE,
                    fecha TEXT NOT NULL,
                    km REAL NOT NULL,
                    descripcion TEXT,
                    costo REAL NOT NULL DEFAULT 0
                )""");
        }
    }
}
