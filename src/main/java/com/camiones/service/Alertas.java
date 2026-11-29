package com.camiones.service;

import com.camiones.db.CamionRepo;
import com.camiones.db.ChoferRepo;
import com.camiones.model.Alerta;
import com.camiones.model.Alerta.Nivel;
import com.camiones.model.Camion;
import com.camiones.model.Chofer;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Calcula vencimientos: servicios por kilometraje y vigencias por fecha. */
public final class Alertas {

    /** Días de anticipación para avisar de una vigencia. */
    public static final int DIAS_AVISO = 30;
    /** Kilómetros de anticipación para avisar del servicio. */
    public static final double KM_AVISO = 3000;

    private final CamionRepo camiones = new CamionRepo();
    private final ChoferRepo choferes = new ChoferRepo();

    public List<Alerta> calcular() {
        LocalDate hoy = LocalDate.now();
        List<Alerta> out = new ArrayList<>();

        for (Camion c : camiones.todos()) {
            double restan = c.kmRestantesServicio();
            if (restan <= KM_AVISO) {
                Nivel n = restan <= 0 ? Nivel.VENCIDO : Nivel.POR_VENCER;
                String det = restan <= 0
                        ? "Se pasó por " + Formato.num(-restan) + " km (tocaba a los " + Formato.num(c.kmProximoServicio()) + " km)"
                        : "Faltan " + Formato.num(restan) + " km (toca a los " + Formato.num(c.kmProximoServicio()) + " km)";
                out.add(new Alerta(n, "Cambio de aceite", c.toString(), det, restan / 100.0));
            }
            fecha(out, hoy, "Seguro", c.toString(), c.venceSeguro());
            fecha(out, hoy, "Verificación", c.toString(), c.venceVerificacion());
        }
        for (Chofer ch : choferes.todos()) {
            fecha(out, hoy, "Licencia de chofer", ch.nombre(), ch.venceLicencia());
        }

        out.sort(Comparator.comparing(Alerta::nivel).thenComparingDouble(Alerta::orden));
        return out;
    }

    private static void fecha(List<Alerta> out, LocalDate hoy, String tipo, String sujeto, LocalDate vence) {
        if (vence == null) return;
        long dias = ChronoUnit.DAYS.between(hoy, vence);
        if (dias > DIAS_AVISO) return;
        String det;
        if (dias < 0) det = "Venció el " + Formato.fecha(vence) + " (hace " + (-dias) + " días)";
        else if (dias == 0) det = "Vence HOY";
        else det = "Vence el " + Formato.fecha(vence) + " (en " + dias + " días)";
        out.add(new Alerta(dias < 0 ? Nivel.VENCIDO : Nivel.POR_VENCER, tipo, sujeto, det, dias));
    }

    /** Estado de una fecha de vigencia, para pintar tablas. */
    public static Nivel nivelFecha(LocalDate vence) {
        if (vence == null) return null;
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), vence);
        if (dias < 0) return Nivel.VENCIDO;
        if (dias <= DIAS_AVISO) return Nivel.POR_VENCER;
        return null;
    }

    public static Nivel nivelServicio(Camion c) {
        double restan = c.kmRestantesServicio();
        if (restan <= 0) return Nivel.VENCIDO;
        if (restan <= KM_AVISO) return Nivel.POR_VENCER;
        return null;
    }
}
