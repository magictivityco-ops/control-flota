package com.camiones.ui;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Diálogo de captura organizado en tarjetas (una por sección), que pueden repartirse en varias columnas
 * con {@link #nuevaColumna()}. Al presionar Guardar se llama a la acción (validar y guardar); si lanza una
 * excepción se muestra el mensaje y el diálogo no se cierra.
 */
public final class FormDialog<T> {

    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final HBox columnas = new HBox(12);
    private final VBox cuerpo = new VBox(10);
    private final List<VBox> listaColumnas = new ArrayList<>();
    private final ScrollPane scroll = new ScrollPane();
    private final ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
    private GridPane tarjeta;   // tarjeta donde se agregan los campos actuales
    private int fila = 0;
    private Node primero;

    public FormDialog(String titulo) {
        this(titulo, null);
    }

    /** @param ayuda texto corto bajo el título que explica qué se captura (opcional). */
    public FormDialog(String titulo, String ayuda) {
        dialog.setTitle(titulo);
        dialog.setHeaderText(null);
        dialog.setGraphic(null);
        var pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(guardar, new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE));
        pane.getStylesheets().add(FormDialog.class.getResource("/app.css").toExternalForm());
        pane.getStyleClass().add("form");
        ((Button) pane.lookupButton(guardar)).getStyleClass().add("primario");

        Label t = new Label(titulo);
        t.getStyleClass().add("form-titulo");
        VBox encabezado = new VBox(2, t);
        if (ayuda != null) {
            Label a = new Label(ayuda);
            a.getStyleClass().add("nota");
            a.setMinHeight(Region.USE_PREF_SIZE);
            encabezado.getChildren().add(a);
        }
        nuevaColumna();
        cuerpo.getChildren().addAll(encabezado, columnas);
        cuerpo.setPadding(new Insets(4, 14, 4, 4)); // margen derecho para la barra de scroll

        // Con scroll como respaldo: en pantallas chicas los botones siempre quedan visibles.
        scroll.setContent(cuerpo);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("form-scroll");
        pane.setContent(scroll);
        dialog.setResizable(true);
        dialog.setOnShown(e -> Platform.runLater(this::ajustarAPantalla));
    }

    /**
     * Ajusta la altura del diálogo a su contenido; si no cabe en el área visible lo recorta y deja el
     * contenido con scroll. La barra de scroll solo aparece en ese caso.
     */
    private void ajustarAPantalla() {
        Window w = dialog.getDialogPane().getScene().getWindow();
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        double max = area.getHeight() - 20;
        double falta = cuerpo.getHeight() - scroll.getViewportBounds().getHeight();
        if (falta > 0) w.setHeight(w.getHeight() + falta);
        if (w.getHeight() > max) {
            w.setHeight(max);
            w.setY(area.getMinY() + 10);
        } else {
            scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            if (w.getY() + w.getHeight() > area.getMaxY()) w.setY(area.getMaxY() - w.getHeight() - 10);
        }
    }

    /** Las siguientes secciones se colocan en una nueva columna a la derecha. */
    public void nuevaColumna() {
        VBox col = new VBox(10);
        col.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(col, Priority.ALWAYS);
        listaColumnas.add(col);
        columnas.getChildren().add(col);
        tarjeta = null;
    }

    /** Empieza una tarjeta con título; los campos siguientes se agregan dentro de ella. */
    public void seccion(String titulo) {
        crearTarjeta(titulo);
    }

    private GridPane crearTarjeta(String titulo) {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(6);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(Region.USE_PREF_SIZE); // las etiquetas nunca se recortan con "..."
        ColumnConstraints c1 = new ColumnConstraints(220);
        c1.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(c0, c1);

        VBox card = new VBox(10);
        card.getStyleClass().add("form-tarjeta");
        if (titulo != null) {
            Label l = new Label(titulo);
            l.getStyleClass().add("form-seccion");
            card.getChildren().add(l);
        }
        card.getChildren().add(g);
        listaColumnas.getLast().getChildren().add(card);
        tarjeta = g;
        fila = 0;
        return g;
    }

    private GridPane tarjeta() {
        return tarjeta != null ? tarjeta : crearTarjeta(null);
    }

    public <N extends Node> N add(String etiqueta, N campo) {
        GridPane g = tarjeta();
        Label l = new Label(etiqueta);
        l.getStyleClass().add("form-etiqueta");
        g.add(l, 0, fila);
        g.add(campo, 1, fila);
        if (campo instanceof javafx.scene.control.Control ctl) ctl.setMaxWidth(Double.MAX_VALUE);
        if (primero == null) primero = campo;
        fila++;
        return campo;
    }

    public TextField texto(String etiqueta, String valor) {
        return add(etiqueta, new TextField(valor == null ? "" : valor));
    }

    /** Fila que ocupa todo el ancho de la tarjeta actual. */
    public void ancho(Node n) {
        tarjeta().add(n, 0, fila++, 2, 1);
    }

    /** Agrega un nodo completo (por ejemplo, una tarjeta de resultados) a la columna actual. */
    public void bloque(Node n) {
        listaColumnas.getLast().getChildren().add(n);
        tarjeta = null;
    }

    public Optional<T> show(Supplier<T> constructor) {
        Object[] resultado = new Object[1];
        dialog.getDialogPane().lookupButton(guardar).addEventFilter(ActionEvent.ACTION, e -> {
            try {
                resultado[0] = constructor.get();
            } catch (RuntimeException ex) { // validación o error al guardar: el diálogo sigue abierto
                Ui.error(ex.getMessage());
                e.consume();
            }
        });
        if (primero != null) Platform.runLater(primero::requestFocus);
        Optional<ButtonType> r = dialog.showAndWait();
        @SuppressWarnings("unchecked")
        T t = (T) resultado[0];
        return r.isPresent() && r.get() == guardar ? Optional.ofNullable(t) : Optional.empty();
    }
}
