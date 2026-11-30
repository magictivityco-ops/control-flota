package com.camiones.ui;

import com.camiones.db.ChoferRepo;
import com.camiones.model.Chofer;
import com.camiones.service.Alertas;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class ChoferesView implements Vista {

    private final BorderPane raiz = new BorderPane();
    private final TableView<Chofer> tabla = new TableView<>();
    private final ChoferRepo repo = new ChoferRepo();

    public ChoferesView() {
        tabla.getColumns().add(Ui.col("Nombre", Chofer::nombre, 240));
        tabla.getColumns().add(Ui.col("Teléfono", c -> nz(c.telefono()), 130));
        tabla.getColumns().add(Ui.col("No. licencia", c -> nz(c.licencia()), 140));
        tabla.getColumns().add(Ui.fechaCol("Vence licencia", Chofer::venceLicencia, 120));
        tabla.getColumns().add(Ui.col("Estado", ChoferesView::estado, 200));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("No hay choferes. Presione \"Nuevo chofer\"."));
        Ui.colorearFilas(tabla, c -> Alertas.nivelFecha(c.venceLicencia()));
        tabla.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && tabla.getSelectionModel().getSelectedItem() != null) {
                Ui.ejecutar(() -> abrir(tabla.getSelectionModel().getSelectedItem()));
            }
        });

        var barra = Ui.barra(
                Ui.botonPrimario("+  Nuevo chofer", "Dar de alta un operador", () -> abrir(null)),
                Ui.boton("Editar", "Modificar el chofer seleccionado", () -> abrir(Ui.seleccion(tabla, "un chofer"))),
                Ui.espaciador(),
                Ui.botonPeligro("Eliminar", "Borrar el chofer seleccionado", this::eliminar));
        raiz.setTop(new VBox(10, Ui.encabezado("Choferes", "Sus operadores y la vigencia de su licencia. Doble clic para editar."), barra));
        BorderPane.setMargin(tabla, new Insets(10, 0, 0, 0));
        raiz.setCenter(tabla);
        raiz.setPadding(new Insets(14));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String estado(Chofer c) {
        if (c.venceLicencia() == null) return "Sin fecha capturada";
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), c.venceLicencia());
        if (dias < 0) return "VENCIDA hace " + (-dias) + " días";
        if (dias == 0) return "Vence HOY";
        return "Vigente (" + dias + " días)";
    }

    private void abrir(Chofer c) {
        boolean nuevo = c == null;
        FormDialog<Chofer> f = new FormDialog<>(nuevo ? "Nuevo chofer" : "Editar chofer");
        TextField nombre = f.texto("Nombre *", nuevo ? "" : c.nombre());
        TextField tel = f.texto("Teléfono", nuevo ? "" : c.telefono());
        TextField lic = f.texto("No. de licencia", nuevo ? "" : c.licencia());
        DatePicker vence = f.add("Vigencia de licencia", Ui.datePicker(nuevo ? null : c.venceLicencia()));
        f.show(() -> {
            String n = Ui.texto(nombre);
            if (n == null) throw new IllegalArgumentException("El nombre es obligatorio.");
            Chofer ch = new Chofer(nuevo ? null : c.id(), n, Ui.texto(tel), Ui.texto(lic), Ui.fecha(vence));
            repo.guardar(ch);
            return ch;
        }).ifPresent(x -> refrescar());
    }

    private void eliminar() {
        Chofer c = Ui.seleccion(tabla, "un chofer");
        if (Ui.confirmar("¿Eliminar a " + c.nombre() + "? Sus viajes se conservan, pero quedan sin chofer asignado.")) {
            repo.eliminar(c.id());
            refrescar();
        }
    }

    @Override
    public String titulo() {
        return "Choferes";
    }

    @Override
    public Node nodo() {
        return raiz;
    }

    @Override
    public void refrescar() {
        tabla.setItems(FXCollections.observableArrayList(repo.todos()));
    }
}
