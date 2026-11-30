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
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.List;

public final class App extends Application {

    /** Una opción del menú lateral: pantalla, ícono (trazo SVG de 24×24) y descripción corta. */
    private record Opcion(Vista vista, String icono, String descripcion) {}

    // Íconos Material Design (24×24)
    private static final String ICONO_ALERTA = "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z";
    private static final String ICONO_RUTA = "M20.5 3l-.16.03L15 5.1 9 3 3.36 4.9c-.21.07-.36.25-.36.48V20.5c0 .28.22.5.5.5l.16-.03L9 18.9l6 2.1 5.64-1.9c.21-.07.36-.25.36-.48V3.5c0-.28-.22-.5-.5-.5zM15 19l-6-2.11V5l6 2.11V19z";
    private static final String ICONO_LLAVE = "M22.7 19l-9.1-9.1c.9-2.3.4-5-1.5-6.9-2-2-5-2.4-7.4-1.3L9 6 6 9 1.6 4.7C.4 7.1.9 10.1 2.9 12.1c1.9 1.9 4.6 2.4 6.9 1.5l9.1 9.1c.4.4 1 .4 1.4 0l2.3-2.3c.5-.4.5-1.1.1-1.4z";
    private static final String ICONO_CAMION = "M20 8h-3V4H3c-1.1 0-2 .9-2 2v11h2c0 1.66 1.34 3 3 3s3-1.34 3-3h6c0 1.66 1.34 3 3 3s3-1.34 3-3h2v-5l-3-4zM6 18.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zm13.5-9l1.96 2.5H17V9.5h2.5zm-1.5 9c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z";
    private static final String ICONO_PERSONA = "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z";

    private final AlertasView alertas = new AlertasView();
    private final List<Opcion> opciones = List.of(
            new Opcion(alertas, ICONO_ALERTA, "Avisos y vencimientos"),
            new Opcion(new ViajesView(), ICONO_RUTA, "Registrar vueltas y utilidad"),
            new Opcion(new ServiciosView(), ICONO_LLAVE, "Cambios de aceite"),
            new Opcion(new CamionesView(), ICONO_CAMION, "Unidades y vigencias"),
            new Opcion(new ChoferesView(), ICONO_PERSONA, "Operadores y licencias"));

    private final StackPane contenido = new StackPane();
    private final Label insigniaAlertas = new Label();

    @Override
    public void start(Stage stage) {
        try {
            Database.get();
            DatosEjemplo.cargarSiEsPrimeraVez();
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }

        BorderPane raiz = new BorderPane(contenido);
        raiz.setLeft(menu());
        raiz.getStyleClass().add("app");

        // La ventana se ajusta al área visible de la pantalla (sin barra de tareas) y abre maximizada.
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(raiz, Math.min(1280, area.getWidth()), Math.min(760, area.getHeight() - 40));
        scene.getStylesheets().add(App.class.getResource("/app.css").toExternalForm());
        stage.setTitle("Control de Flota");
        stage.getIcons().add(new Image(App.class.getResourceAsStream("/icono.png")));
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(500);
        stage.setMaximized(true);
        stage.show();
    }

    private VBox menu() {
        Label marca = new Label("Control de Flota");
        marca.getStyleClass().add("menu-marca");
        VBox menu = new VBox(4, marca);
        menu.getStyleClass().add("menu");

        ToggleGroup grupo = new ToggleGroup();
        for (Opcion o : opciones) {
            ToggleButton b = boton(o);
            b.setToggleGroup(grupo);
            b.setOnAction(e -> {
                if (!b.isSelected()) b.setSelected(true); // siempre hay una opción activa
                mostrar(o.vista());
            });
            menu.getChildren().add(b);
            if (o.vista() == alertas) b.setSelected(true);
        }
        mostrar(alertas);
        return menu;
    }

    private ToggleButton boton(Opcion o) {
        SVGPath icono = new SVGPath();
        icono.setContent(o.icono());
        icono.getStyleClass().add("menu-icono");
        StackPane caja = new StackPane(icono);
        caja.setMinSize(26, 26);

        Label titulo = new Label(o.vista().titulo());
        titulo.getStyleClass().add("menu-titulo");
        Label desc = new Label(o.descripcion());
        desc.getStyleClass().add("menu-desc");
        VBox textos = new VBox(1, titulo, desc);

        HBox fila = new HBox(12, caja, textos);
        fila.setAlignment(Pos.CENTER_LEFT);
        if (o.vista() == alertas) {
            Region esp = new Region();
            HBox.setHgrow(esp, Priority.ALWAYS);
            insigniaAlertas.getStyleClass().add("insignia");
            fila.getChildren().addAll(esp, insigniaAlertas);
        }

        ToggleButton b = new ToggleButton();
        b.setGraphic(fila);
        b.setMaxWidth(Double.MAX_VALUE);
        b.getStyleClass().add("menu-boton");
        fila.prefWidthProperty().bind(b.widthProperty().subtract(28));
        return b;
    }

    private void mostrar(Vista v) {
        contenido.getChildren().setAll(v.nodo());
        Ui.ejecutar(v::refrescar);
        if (v != alertas) Ui.ejecutar(alertas::refrescar); // mantiene al día el contador
        long n = alertas.totalAlertas();
        insigniaAlertas.setText(String.valueOf(n));
        insigniaAlertas.setVisible(n > 0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
