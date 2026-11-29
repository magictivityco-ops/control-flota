package com.camiones.ui;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Diálogo de captura en dos columnas (etiqueta / campo). Al presionar Guardar se llama a la acción
 * (validar y guardar); si lanza una excepción se muestra el mensaje y el diálogo no se cierra.
 */
public final class FormDialog<T> {

    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private final ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
    private int fila = 0;
    private Node primero;

    public FormDialog(String titulo) {
        dialog.setTitle(titulo);
        dialog.setHeaderText(titulo);
        dialog.getDialogPane().getButtonTypes().addAll(guardar, new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.getDialogPane().getStylesheets().add(FormDialog.class.getResource("/app.css").toExternalForm());
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10, 10, 0, 10));
        ColumnConstraints c0 = new ColumnConstraints();
        ColumnConstraints c1 = new ColumnConstraints(260);
        c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);
        dialog.getDialogPane().setContent(grid);
    }

    public <N extends Node> N add(String etiqueta, N campo) {
        grid.add(new Label(etiqueta), 0, fila);
        grid.add(campo, 1, fila);
        if (campo instanceof javafx.scene.control.Control ctl) ctl.setMaxWidth(Double.MAX_VALUE);
        if (primero == null) primero = campo;
        fila++;
        return campo;
    }

    public TextField texto(String etiqueta, String valor) {
        return add(etiqueta, new TextField(valor == null ? "" : valor));
    }

    public void seccion(String titulo) {
        Label l = new Label(titulo);
        l.getStyleClass().add("seccion");
        grid.add(new Separator(), 0, fila++, 2, 1);
        grid.add(l, 0, fila++, 2, 1);
    }

    /** Fila que ocupa ambas columnas (para resúmenes calculados). */
    public void ancho(Node n) {
        grid.add(n, 0, fila++, 2, 1);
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
