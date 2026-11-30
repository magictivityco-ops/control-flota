package com.camiones.ui;

import com.camiones.model.Alerta;
import com.camiones.model.Alerta.Nivel;
import com.camiones.service.Alertas;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Tablero inicial: lo que está vencido o por vencer. */
public final class AlertasView implements Vista {

    private final BorderPane raiz = new BorderPane();
    private final TableView<Alerta> tabla = new TableView<>();
    private final Label vencidos = new Label();
    private final Label porVencer = new Label();
    private final Alertas alertas = new Alertas();

    public AlertasView() {
        tabla.getColumns().add(Ui.col("Estado", a -> a.nivel().toString(), 110));
        tabla.getColumns().add(Ui.col("Tipo", Alerta::tipo, 160));
        tabla.getColumns().add(Ui.col("Camión / Chofer", Alerta::sujeto, 300));
        tabla.getColumns().add(Ui.col("Detalle", Alerta::detalle, 380));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("Todo en orden: no hay servicios ni vigencias por vencer."));
        Ui.colorearFilas(tabla, Alerta::nivel);

        VBox tarjetaV = tarjeta(vencidos, "Vencidos", "tarjeta-vencido");
        VBox tarjetaP = tarjeta(porVencer, "Por vencer", "tarjeta-por-vencer");
        Label nota = new Label("Avisa " + Alertas.DIAS_AVISO + " días antes de cada vigencia y "
                + com.camiones.service.Formato.num(Alertas.KM_AVISO) + " km antes de cada cambio de aceite.");
        nota.getStyleClass().add("nota");

        VBox arriba = new VBox(10, Ui.encabezado("Alertas y vencimientos", "Lo que necesita atención: cambios de aceite, seguros, verificaciones y licencias."), new HBox(12, tarjetaV, tarjetaP), nota);
        arriba.setPadding(new Insets(0, 0, 10, 0));
        raiz.setTop(arriba);
        raiz.setCenter(tabla);
        raiz.setPadding(new Insets(14));
    }

    private static VBox tarjeta(Label numero, String texto, String clase) {
        numero.getStyleClass().add("tarjeta-numero");
        VBox v = new VBox(2, numero, new Label(texto));
        v.getStyleClass().addAll("tarjeta", clase);
        return v;
    }

    @Override
    public String titulo() {
        return "Alertas";
    }

    @Override
    public Node nodo() {
        return raiz;
    }

    @Override
    public void refrescar() {
        List<Alerta> lista = alertas.calcular();
        tabla.setItems(FXCollections.observableArrayList(lista));
        vencidos.setText(String.valueOf(lista.stream().filter(a -> a.nivel() == Nivel.VENCIDO).count()));
        porVencer.setText(String.valueOf(lista.stream().filter(a -> a.nivel() == Nivel.POR_VENCER).count()));
    }

    public long totalAlertas() {
        return tabla.getItems().size();
    }
}
