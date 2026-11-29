package com.camiones;

import com.camiones.db.Database;
import com.camiones.db.DatosEjemplo;
import com.camiones.ui.AlertasView;
import com.camiones.ui.CamionesView;
import com.camiones.ui.ChoferesView;
import com.camiones.ui.ServiciosView;
import com.camiones.ui.Ui;
import com.camiones.ui.ViajesView;
import com.camiones.ui.Vista;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.util.List;

public final class App extends Application {

    private final AlertasView alertas = new AlertasView();
    private final List<Vista> vistas = List.of(alertas, new ViajesView(), new ServiciosView(),
            new CamionesView(), new ChoferesView());
    private Tab tabAlertas;

    @Override
    public void start(Stage stage) {
        try {
            Database.get();
            if (DatosEjemplo.baseVacia()) DatosEjemplo.cargar();
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        for (Vista v : vistas) {
            Tab t = new Tab(v.titulo(), v.nodo());
            t.setOnSelectionChanged(e -> {
                if (t.isSelected()) refrescar(v);
            });
            tabs.getTabs().add(t);
            if (v == alertas) tabAlertas = t;
        }
        refrescar(alertas);

        Scene scene = new Scene(tabs, 1280, 760);
        scene.getStylesheets().add(App.class.getResource("/app.css").toExternalForm());
        stage.setTitle("Control de Flota");
        stage.setScene(scene);
        stage.show();
    }

    private void refrescar(Vista v) {
        Ui.ejecutar(v::refrescar);
        if (v != alertas) Ui.ejecutar(alertas::refrescar); // mantiene al día el contador de la pestaña
        long n = alertas.totalAlertas();
        if (tabAlertas != null) tabAlertas.setText(n == 0 ? "Alertas" : "Alertas (" + n + ")");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
