package com.camiones.ui;

import com.camiones.model.Alerta.Nivel;
import com.camiones.service.Formato;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.util.StringConverter;

import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

/** Utilerías de interfaz compartidas por todas las pantallas. */
public final class Ui {

    private Ui() {}

    // ---------- Tablas ----------

    public static <S> TableColumn<S, String> col(String titulo, Function<S, String> valor, double ancho) {
        TableColumn<S, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(cd -> new SimpleStringProperty(valor.apply(cd.getValue())));
        c.setPrefWidth(ancho);
        return c;
    }

    /** Columna numérica alineada a la derecha que ordena por el valor, no por el texto. */
    public static <S> TableColumn<S, Number> numCol(String titulo, Function<S, Number> valor,
                                                    Function<Double, String> fmt, double ancho) {
        TableColumn<S, Number> c = new TableColumn<>(titulo);
        c.setCellValueFactory(cd -> new javafx.beans.property.SimpleDoubleProperty(valor.apply(cd.getValue()).doubleValue()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : fmt.apply(item.doubleValue()));
                getStyleClass().remove("negativo");
                if (!empty && item != null && item.doubleValue() < 0) getStyleClass().add("negativo");
            }
        });
        c.setStyle("-fx-alignment: CENTER-RIGHT;");
        c.setPrefWidth(ancho);
        return c;
    }

    /** Columna de fecha que ordena cronológicamente. */
    public static <S> TableColumn<S, LocalDate> fechaCol(String titulo, Function<S, LocalDate> valor, double ancho) {
        TableColumn<S, LocalDate> c = new TableColumn<>(titulo);
        c.setCellValueFactory(cd -> new javafx.beans.property.SimpleObjectProperty<>(valor.apply(cd.getValue())));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : Formato.fecha(item));
            }
        });
        c.setPrefWidth(ancho);
        return c;
    }

    /** Pinta la fila en rojo/amarillo según el nivel de alerta. */
    public static <S> void colorearFilas(TableView<S> tabla, Function<S, Nivel> nivel) {
        tabla.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(S item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("fila-vencido", "fila-por-vencer");
                if (!empty && item != null) {
                    Nivel n = nivel.apply(item);
                    if (n == Nivel.VENCIDO) getStyleClass().add("fila-vencido");
                    else if (n == Nivel.POR_VENCER) getStyleClass().add("fila-por-vencer");
                }
            }
        });
    }

    // ---------- Controles ----------

    public static DatePicker datePicker(LocalDate valor) {
        DatePicker dp = new DatePicker(valor);
        dp.setPromptText("dd/mm/aaaa");
        dp.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate d) {
                return Formato.fecha(d);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) return null;
                try {
                    return LocalDate.parse(s.trim(), Formato.FECHA);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        return dp;
    }

    /** Lee la fecha escrita aunque el usuario no haya presionado Enter. */
    public static LocalDate fecha(DatePicker dp) {
        String txt = dp.getEditor().getText();
        if (txt == null || txt.isBlank()) return null;
        LocalDate d = dp.getConverter().fromString(txt);
        if (d == null) throw new IllegalArgumentException("Fecha inválida: \"" + txt + "\". Use dd/mm/aaaa.");
        return d;
    }

    public static TextField numField(double valor) {
        TextField tf = new TextField(valor == 0 ? "" : Formato.num(valor));
        tf.setAlignment(Pos.CENTER_RIGHT);
        tf.setPromptText("0");
        return tf;
    }

    public static double num(TextField tf, String campo) {
        try {
            double v = Formato.parse(tf.getText());
            if (v < 0) throw new IllegalArgumentException("\"" + campo + "\" no puede ser negativo.");
            return v;
        } catch (ParseException e) {
            throw new IllegalArgumentException("\"" + campo + "\" debe ser un número.");
        }
    }

    /** Igual que {@link #num} pero sin lanzar error (para cálculos en vivo). */
    public static double numSilencioso(TextField tf) {
        try {
            return Formato.parse(tf.getText());
        } catch (ParseException e) {
            return 0;
        }
    }

    public static String texto(TextField tf) {
        String s = tf.getText();
        return s == null || s.isBlank() ? null : s.trim();
    }

    public static Button boton(String texto, Runnable accion) {
        Button b = new Button(texto);
        b.setOnAction(e -> ejecutar(accion));
        return b;
    }

    /** Botón azul para la acción principal de la pantalla (crear / registrar). */
    public static Button botonPrimario(String texto, String ayuda, Runnable accion) {
        Button b = boton(texto, accion);
        b.getStyleClass().add("primario");
        b.setTooltip(new Tooltip(ayuda));
        return b;
    }

    /** Botón con contorno rojo para acciones que borran información. */
    public static Button botonPeligro(String texto, String ayuda, Runnable accion) {
        Button b = boton(texto, accion);
        b.getStyleClass().add("peligro");
        b.setTooltip(new Tooltip(ayuda));
        return b;
    }

    public static Button boton(String texto, String ayuda, Runnable accion) {
        Button b = boton(texto, accion);
        b.setTooltip(new Tooltip(ayuda));
        return b;
    }

    /** Título grande de la pantalla con una línea que explica para qué sirve. */
    public static VBox encabezado(String titulo, String descripcion) {
        Label d = new Label(descripcion);
        d.getStyleClass().add("descripcion");
        d.setWrapText(true);
        return new VBox(2, titulo(titulo), d);
    }

    public static HBox barra(javafx.scene.Node... nodos) {
        HBox h = new HBox(8, nodos);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("barra");
        return h;
    }

    /** Como {@link #barra} pero pasa a la siguiente línea si no cabe en el ancho de la ventana. */
    public static FlowPane flujo(javafx.scene.Node... nodos) {
        FlowPane f = new FlowPane(8, 8, nodos);
        f.setAlignment(Pos.CENTER_LEFT);
        return f;
    }

    public static Region espaciador() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static Label titulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("titulo");
        return l;
    }

    // ---------- Mensajes ----------

    public static void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            error(e.getMessage());
        }
    }

    public static void error(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("Error");
        a.showAndWait();
    }

    public static void info(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("Aviso");
        a.showAndWait();
    }

    public static boolean confirmar(String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        a.setTitle("Confirmar");
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    public static <S> S seleccion(TableView<S> tabla, String queCosa) {
        S s = tabla.getSelectionModel().getSelectedItem();
        if (s == null) throw new IllegalArgumentException("Seleccione " + queCosa + " en la tabla.");
        return s;
    }
}
