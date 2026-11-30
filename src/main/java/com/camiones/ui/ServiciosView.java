package com.camiones.ui;

import com.camiones.db.CamionRepo;
import com.camiones.db.ServicioRepo;
import com.camiones.model.Alerta.Nivel;
import com.camiones.model.Camion;
import com.camiones.model.Servicio;
import com.camiones.service.Alertas;
import com.camiones.service.Formato;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.geometry.Orientation;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.Objects;

/** Tablilla de cambios de aceite por kilometraje + historial de servicios. */
public final class ServiciosView implements Vista {

    private final BorderPane raiz = new BorderPane();
    private final TableView<Camion> estado = new TableView<>();
    private final TableView<Servicio> historial = new TableView<>();
    private final CamionRepo camiones = new CamionRepo();
    private final ServicioRepo repo = new ServicioRepo();

    public ServiciosView() {
        estado.getColumns().add(Ui.col("Camión", Camion::toString, 260));
        estado.getColumns().add(Ui.numCol("Km actual", Camion::kmActual, Formato::num, 100));
        estado.getColumns().add(Ui.numCol("Cada (km)", Camion::intervaloServicio, Formato::num, 90));
        estado.getColumns().add(Ui.numCol("Último servicio", Camion::kmUltimoServicio, Formato::num, 115));
        estado.getColumns().add(Ui.numCol("Próximo a los", Camion::kmProximoServicio, Formato::num, 110));
        estado.getColumns().add(Ui.numCol("Km restantes", Camion::kmRestantesServicio, Formato::num, 105));
        estado.getColumns().add(Ui.col("Estado", ServiciosView::textoEstado, 160));
        estado.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        estado.setPlaceholder(new Label("No hay camiones registrados."));
        Ui.colorearFilas(estado, Alertas::nivelServicio);

        historial.getColumns().add(Ui.fechaCol("Fecha", Servicio::fecha, 100));
        historial.getColumns().add(Ui.col("Camión", Servicio::camionPlacas, 100));
        historial.getColumns().add(Ui.numCol("Km", Servicio::km, Formato::num, 100));
        historial.getColumns().add(Ui.col("Descripción", s -> Objects.toString(s.descripcion(), ""), 300));
        historial.getColumns().add(Ui.numCol("Costo", Servicio::costo, Formato::dinero, 110));
        historial.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historial.setPlaceholder(new Label("Sin servicios registrados."));

        var barra = Ui.barra(
                Ui.botonPrimario("+  Registrar cambio de aceite", "Anotar un servicio: el contador del camión se reinicia", this::registrar),
                Ui.boton("Actualizar kilometraje", "Capturar lo que marca el odómetro del camión seleccionado", this::actualizarKm),
                Ui.espaciador(),
                Ui.botonPeligro("Eliminar servicio", "Borrar el servicio seleccionado en el historial", this::eliminar));
        Label nota = new Label("Al registrar un servicio, el contador del camión se reinicia desde ese kilometraje. "
                + "Avisa " + Formato.num(Alertas.KM_AVISO) + " km antes.");
        nota.getStyleClass().add("nota");

        Label h = new Label("Historial de servicios");
        h.getStyleClass().add("seccion");
        SplitPane split = new SplitPane(estado, new VBox(6, h, historial));
        VBox.setVgrow(historial, javafx.scene.layout.Priority.ALWAYS);
        split.setOrientation(Orientation.VERTICAL);
        split.setDividerPositions(0.5);

        raiz.setTop(new VBox(10, Ui.encabezado("Servicios (cambio de aceite)", "Cuántos km le faltan a cada camión para su próximo cambio de aceite. En rojo: ya le toca."), barra, nota));
        BorderPane.setMargin(split, new Insets(10, 0, 0, 0));
        raiz.setCenter(split);
        raiz.setPadding(new Insets(14));
    }

    private static String textoEstado(Camion c) {
        double r = c.kmRestantesServicio();
        Nivel n = Alertas.nivelServicio(c);
        if (n == Nivel.VENCIDO) return "VENCIDO (" + Formato.num(-r) + " km)";
        if (n == Nivel.POR_VENCER) return "Por vencer";
        return "Al corriente";
    }

    private void registrar() {
        var lista = camiones.todos();
        if (lista.isEmpty()) throw new IllegalArgumentException("Primero registre un camión.");
        FormDialog<Servicio> f = new FormDialog<>("Registrar cambio de aceite");
        ComboBox<Camion> camion = f.add("Camión *", new ComboBox<>(FXCollections.observableArrayList(lista)));
        Camion sel = estado.getSelectionModel().getSelectedItem();
        TextField km = f.add("Km del servicio *", Ui.numField(sel == null ? 0 : sel.kmActual()));
        if (sel != null) lista.stream().filter(c -> c.id().equals(sel.id())).findFirst().ifPresent(camion::setValue);
        camion.setOnAction(e -> {
            if (camion.getValue() != null) km.setText(Formato.num(camion.getValue().kmActual()));
        });
        DatePicker fecha = f.add("Fecha *", Ui.datePicker(LocalDate.now()));
        TextField desc = f.texto("Descripción", "Cambio de aceite y filtros");
        TextField costo = f.add("Costo", Ui.numField(0));

        f.show(() -> {
            Camion c = camion.getValue();
            if (c == null) throw new IllegalArgumentException("Seleccione el camión.");
            LocalDate fe = Ui.fecha(fecha);
            if (fe == null) throw new IllegalArgumentException("La fecha es obligatoria.");
            double k = Ui.num(km, "Km del servicio");
            if (k <= 0) throw new IllegalArgumentException("Capture el kilometraje del servicio.");
            Servicio s = new Servicio(null, c.id(), fe, k, Ui.texto(desc), Ui.num(costo, "Costo"), null);
            repo.registrar(s);
            return s;
        }).ifPresent(x -> refrescar());
    }

    private void actualizarKm() {
        Camion c = Ui.seleccion(estado, "un camión");
        FormDialog<Double> f = new FormDialog<>("Kilometraje de " + c.placas());
        f.ancho(new Label("Registrado actualmente: " + Formato.num(c.kmActual()) + " km"));
        TextField km = f.add("Nuevo km (odómetro)", Ui.numField(c.kmActual()));
        f.show(() -> {
            double v = Ui.num(km, "Km");
            if (v < c.kmActual() && !Ui.confirmar("El nuevo kilometraje es MENOR al registrado. ¿Guardar de todos modos?")) {
                throw new IllegalArgumentException("Corrija el kilometraje.");
            }
            camiones.actualizarKm(c.id(), v);
            return v;
        }).ifPresent(v -> {
            refrescar();
            Camion act = c.conKm(v);
            Nivel n = Alertas.nivelServicio(act);
            if (n == Nivel.VENCIDO) {
                Ui.info("⚠ El cambio de aceite de " + c.placas() + " ya está VENCIDO por "
                        + Formato.num(-act.kmRestantesServicio()) + " km.");
            } else if (n == Nivel.POR_VENCER) {
                Ui.info("El cambio de aceite de " + c.placas() + " está próximo: faltan "
                        + Formato.num(act.kmRestantesServicio()) + " km.");
            }
        });
    }

    private void eliminar() {
        Servicio s = Ui.seleccion(historial, "un servicio del historial");
        if (Ui.confirmar("¿Eliminar el servicio del " + Formato.fecha(s.fecha()) + " (" + s.camionPlacas() + ")?")) {
            repo.eliminar(s);
            refrescar();
        }
    }

    @Override
    public String titulo() {
        return "Servicios";
    }

    @Override
    public Node nodo() {
        return raiz;
    }

    @Override
    public void refrescar() {
        estado.setItems(FXCollections.observableArrayList(camiones.todos()));
        historial.setItems(FXCollections.observableArrayList(repo.todos()));
    }
}
