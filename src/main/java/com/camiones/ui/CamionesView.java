package com.camiones.ui;

import com.camiones.db.CamionRepo;
import com.camiones.model.Alerta.Nivel;
import com.camiones.model.Camion;
import com.camiones.service.Alertas;
import com.camiones.service.Formato;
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

public final class CamionesView implements Vista {

    private final BorderPane raiz = new BorderPane();
    private final TableView<Camion> tabla = new TableView<>();
    private final CamionRepo repo = new CamionRepo();

    public CamionesView() {
        tabla.getColumns().add(Ui.col("Placas", Camion::placas, 100));
        tabla.getColumns().add(Ui.col("Descripción", Camion::descripcion, 240));
        tabla.getColumns().add(Ui.numCol("Km actual", Camion::kmActual, Formato::num, 110));
        tabla.getColumns().add(Ui.fechaCol("Vence seguro", Camion::venceSeguro, 120));
        tabla.getColumns().add(Ui.fechaCol("Vence verificación", Camion::venceVerificacion, 140));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("No hay camiones. Presione \"Nuevo camión\"."));
        Ui.colorearFilas(tabla, c -> peor(Alertas.nivelFecha(c.venceSeguro()), Alertas.nivelFecha(c.venceVerificacion())));
        tabla.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && tabla.getSelectionModel().getSelectedItem() != null) {
                Ui.ejecutar(this::editar);
            }
        });

        var barra = Ui.barra(
                Ui.botonPrimario("+  Nuevo camión", "Dar de alta una unidad", () -> abrir(null)),
                Ui.boton("Editar", "Modificar el camión seleccionado", this::editar),
                Ui.boton("Actualizar kilometraje", "Capturar lo que marca el odómetro", this::actualizarKm),
                Ui.espaciador(),
                Ui.botonPeligro("Eliminar", "Borrar el camión seleccionado", this::eliminar));
        raiz.setTop(new VBox(10, Ui.encabezado("Camiones", "Sus unidades, kilometraje y vencimiento de seguro y verificación. Doble clic para editar."), barra));
        BorderPane.setMargin(tabla, new Insets(10, 0, 0, 0));
        raiz.setCenter(tabla);
        raiz.setPadding(new Insets(14));
    }

    static Nivel peor(Nivel a, Nivel b) {
        if (a == Nivel.VENCIDO || b == Nivel.VENCIDO) return Nivel.VENCIDO;
        if (a == Nivel.POR_VENCER || b == Nivel.POR_VENCER) return Nivel.POR_VENCER;
        return null;
    }

    private void editar() {
        abrir(Ui.seleccion(tabla, "un camión"));
    }

    private void abrir(Camion c) {
        boolean nuevo = c == null;
        FormDialog<Camion> f = new FormDialog<>(nuevo ? "Nuevo camión" : "Editar camión " + c.placas(),
                "Los campos con * son obligatorios. Las fechas sirven para avisarle antes de que venzan.");
        f.seccion("Datos de la unidad");
        TextField placas = f.texto("Placas *", nuevo ? "" : c.placas());
        TextField marca = f.texto("Marca", nuevo ? "" : c.marca());
        TextField modelo = f.texto("Modelo", nuevo ? "" : c.modelo());
        TextField anio = f.texto("Año", nuevo || c.anio() == null ? "" : c.anio().toString());
        TextField color = f.texto("Color", nuevo ? "" : c.color());
        f.nuevaColumna();
        f.seccion("Kilometraje y cambio de aceite");
        TextField km = f.add("Km actual (odómetro)", Ui.numField(nuevo ? 0 : c.kmActual()));
        TextField intervalo = f.add("Cambio de aceite cada (km)", Ui.numField(nuevo ? 35_000 : c.intervaloServicio()));
        TextField ultimo = f.add("Km del último servicio", Ui.numField(nuevo ? 0 : c.kmUltimoServicio()));
        f.seccion("Vigencias");
        DatePicker seguro = f.add("Vence seguro", Ui.datePicker(nuevo ? null : c.venceSeguro()));
        DatePicker verif = f.add("Vence verificación", Ui.datePicker(nuevo ? null : c.venceVerificacion()));

        f.show(() -> {
            String p = Ui.texto(placas);
            if (p == null) throw new IllegalArgumentException("Las placas son obligatorias.");
            Integer a = null;
            if (Ui.texto(anio) != null) {
                try {
                    a = Integer.parseInt(anio.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("El año debe ser un número, por ejemplo 2015.");
                }
            }
            double inter = Ui.num(intervalo, "Cambio de aceite cada");
            if (inter <= 0) throw new IllegalArgumentException("El intervalo de servicio debe ser mayor a 0 km.");
            Camion nuevoC = new Camion(nuevo ? null : c.id(), p, Ui.texto(marca), Ui.texto(modelo), a, Ui.texto(color),
                    Ui.num(km, "Km actual"), inter, Ui.num(ultimo, "Km del último servicio"),
                    Ui.fecha(seguro), Ui.fecha(verif));
            repo.guardar(nuevoC);
            return nuevoC;
        }).ifPresent(x -> refrescar());
    }

    private void actualizarKm() {
        Camion c = Ui.seleccion(tabla, "un camión");
        FormDialog<Double> f = new FormDialog<>("Kilometraje de " + c.placas());
        f.ancho(new Label("Registrado actualmente: " + Formato.num(c.kmActual()) + " km"));
        TextField km = f.add("Nuevo km (odómetro)", Ui.numField(c.kmActual()));
        f.show(() -> {
            double v = Ui.num(km, "Km");
            if (v < c.kmActual() && !Ui.confirmar("El nuevo kilometraje es MENOR al registrado. ¿Guardar de todos modos?")) {
                throw new IllegalArgumentException("Corrija el kilometraje.");
            }
            repo.actualizarKm(c.id(), v);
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
        Camion c = Ui.seleccion(tabla, "un camión");
        if (Ui.confirmar("¿Eliminar el camión " + c.placas() + "? También se borra su historial de servicios.")) {
            repo.eliminar(c.id());
            refrescar();
        }
    }

    @Override
    public String titulo() {
        return "Camiones";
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
