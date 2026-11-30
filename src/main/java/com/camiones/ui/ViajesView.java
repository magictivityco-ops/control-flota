package com.camiones.ui;

import com.camiones.db.CamionRepo;
import com.camiones.db.ChoferRepo;
import com.camiones.db.ViajeRepo;
import com.camiones.model.Camion;
import com.camiones.model.Chofer;
import com.camiones.model.Viaje;
import com.camiones.service.Formato;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Bitácora de viajes: rendimiento km/L y utilidad bruta por vuelta. */
public final class ViajesView implements Vista {

    private final BorderPane raiz = new BorderPane();
    private final TableView<Viaje> tabla = new TableView<>();
    private final ComboBox<Camion> filtroCamion = new ComboBox<>();
    private final DatePicker desde = Ui.datePicker(null);
    private final DatePicker hasta = Ui.datePicker(null);
    private final Label totViajes = new Label(), totKm = new Label(), totRend = new Label(),
            totFactura = new Label(), totGastos = new Label(), totUtilidad = new Label();

    private final ViajeRepo repo = new ViajeRepo();
    private final CamionRepo camiones = new CamionRepo();
    private final ChoferRepo choferes = new ChoferRepo();

    public ViajesView() {
        tabla.getColumns().add(Ui.fechaCol("Fecha", Viaje::fecha, 90));
        tabla.getColumns().add(Ui.col("Camión", Viaje::camionPlacas, 90));
        tabla.getColumns().add(Ui.col("Chofer", v -> Objects.toString(v.choferNombre(), "—"), 150));
        tabla.getColumns().add(Ui.col("Ruta", Viaje::ruta, 190));
        tabla.getColumns().add(Ui.numCol("Ton", Viaje::toneladas, Formato::num, 55));
        tabla.getColumns().add(Ui.numCol("Km", Viaje::distanciaKm, Formato::num, 70));
        tabla.getColumns().add(Ui.numCol("Litros", Viaje::litros, Formato::num, 70));
        tabla.getColumns().add(Ui.numCol("Km/L", Viaje::rendimiento, ViajesView::rend, 60));
        tabla.getColumns().add(Ui.numCol("Diésel", Viaje::costoDiesel, Formato::dinero, 95));
        tabla.getColumns().add(Ui.numCol("Casetas", Viaje::casetas, Formato::dinero, 90));
        tabla.getColumns().add(Ui.numCol("Chofer $", Viaje::pagoChofer, Formato::dinero, 90));
        tabla.getColumns().add(Ui.numCol("G. muertos", Viaje::gastosMuertos, Formato::dinero, 90));
        tabla.getColumns().add(Ui.col("Carta porte", v -> Objects.toString(v.cartaPorte(), ""), 90));
        tabla.getColumns().add(Ui.numCol("Factura", Viaje::montoFactura, Formato::dinero, 105));
        tabla.getColumns().add(Ui.numCol("Utilidad bruta", Viaje::utilidadBruta, Formato::dinero, 115));
        tabla.setPlaceholder(new Label("No hay viajes en este filtro. Presione \"Nuevo viaje\"."));
        tabla.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && tabla.getSelectionModel().getSelectedItem() != null) {
                Ui.ejecutar(() -> abrir(tabla.getSelectionModel().getSelectedItem()));
            }
        });

        filtroCamion.setPrefWidth(260);
        desde.setPrefWidth(130);
        hasta.setPrefWidth(130);
        filtroCamion.setOnAction(e -> Ui.ejecutar(this::cargarTabla));
        desde.setOnAction(e -> Ui.ejecutar(this::cargarTabla));
        hasta.setOnAction(e -> Ui.ejecutar(this::cargarTabla));

        var filtros = Ui.flujo(new Label("Filtrar por camión:"), filtroCamion, new Label("Desde:"), desde,
                new Label("Hasta:"), hasta,
                Ui.boton("Este mes", () -> {
                    LocalDate hoy = LocalDate.now();
                    desde.setValue(hoy.withDayOfMonth(1));
                    hasta.setValue(hoy.withDayOfMonth(hoy.lengthOfMonth()));
                    cargarTabla();
                }),
                Ui.boton("Limpiar", () -> {
                    filtroCamion.setValue(Camion.TODOS);
                    desde.setValue(null);
                    hasta.setValue(null);
                    cargarTabla();
                }));
        var barra = Ui.barra(
                Ui.botonPrimario("+  Nuevo viaje", "Registrar una vuelta nueva", () -> abrir(null)),
                Ui.boton("Editar", "Abrir el viaje seleccionado en la tabla", () -> abrir(Ui.seleccion(tabla, "un viaje"))),
                Ui.espaciador(),
                Ui.botonPeligro("Eliminar", "Borrar el viaje seleccionado", this::eliminar));

        raiz.setTop(new VBox(10, Ui.encabezado("Viajes", "Cada vuelta con su diésel, gastos y factura. Doble clic en un viaje para abrirlo."), barra, filtros));
        BorderPane.setMargin(tabla, new Insets(10, 0, 10, 0));
        raiz.setCenter(tabla);
        raiz.setBottom(totales());
        raiz.setPadding(new Insets(14));
    }

    private FlowPane totales() {
        FlowPane h = new FlowPane(12, 8,
                total("Viajes", totViajes), total("Km recorridos", totKm), total("Rendimiento prom.", totRend),
                total("Facturado", totFactura), total("Gastos", totGastos), total("Utilidad bruta", totUtilidad));
        h.getStyleClass().add("totales");
        return h;
    }

    private static VBox total(String texto, Label valor) {
        valor.getStyleClass().add("total-valor");
        VBox v = new VBox(2, new Label(texto), valor);
        v.getStyleClass().add("total");
        return v;
    }

    private static String rend(double r) {
        return r == 0 ? "—" : String.format(Formato.MX, "%.2f", r);
    }

    private void abrir(Viaje v) {
        boolean nuevo = v == null;
        List<Camion> listaCamiones = camiones.todos();
        if (listaCamiones.isEmpty()) throw new IllegalArgumentException("Primero registre un camión en la pestaña Camiones.");

        FormDialog<Viaje> f = new FormDialog<>(nuevo ? "Nuevo viaje" : "Editar viaje",
                "Capture los datos de la vuelta. La utilidad se calcula sola abajo a la derecha. Los campos con * son obligatorios.");

        // ----- Columna izquierda: datos del viaje y gastos -----
        f.seccion("1. Datos del viaje");
        DatePicker fecha = f.add("Fecha *", Ui.datePicker(nuevo ? LocalDate.now() : v.fecha()));
        ComboBox<Camion> camion = f.add("Camión *", new ComboBox<>(FXCollections.observableArrayList(listaCamiones)));
        ComboBox<Chofer> chofer = f.add("Chofer", new ComboBox<>(FXCollections.observableArrayList(choferes.todos())));
        if (nuevo) {
            Camion filtro = filtroCamion.getValue();
            if (filtro != null && filtro.id() != null) seleccionar(camion, filtro.id());
        } else {
            seleccionar(camion, v.camionId());
            if (v.choferId() != null) chofer.getItems().stream().filter(c -> c.id().equals(v.choferId())).findFirst().ifPresent(chofer::setValue);
        }
        TextField origen = f.texto("Origen", nuevo ? "" : v.origen());
        TextField destino = f.texto("Destino", nuevo ? "" : v.destino());
        TextField ton = f.add("Toneladas", Ui.numField(nuevo ? 0 : v.toneladas()));

        origen.setPromptText("Ej. Guadalajara");
        destino.setPromptText("Ej. Monterrey");

        f.seccion("2. Gastos del viaje");
        TextField casetas = f.add("Casetas $", Ui.numField(nuevo ? 0 : v.casetas()));
        TextField pagoChofer = f.add("Pago al chofer $", Ui.numField(nuevo ? 0 : v.pagoChofer()));
        TextField muertos = f.add("Gastos muertos $", Ui.numField(nuevo ? 0 : v.gastosMuertos()));
        TextField nota = f.texto("¿En qué se gastó?", nuevo ? "" : v.notaGastos());
        nota.setPromptText("Federal, desponchada, maniobras…");

        // ----- Columna derecha: diésel, factura y resultado -----
        f.nuevaColumna();
        f.seccion("3. Diésel");
        TextField km = f.add("Km recorridos", Ui.numField(nuevo ? 0 : v.distanciaKm()));
        TextField litros = f.add("Litros cargados", Ui.numField(nuevo ? 0 : v.litros()));
        TextField precio = f.add("Precio por litro $", Ui.numField(nuevo ? ultimoPrecio() : v.precioLitro()));
        CheckBox sumarKm = new CheckBox("Sumar estos km al odómetro del camión");
        sumarKm.setSelected(nuevo);
        if (nuevo) f.ancho(sumarKm);

        f.seccion("4. Factura");
        TextField cp = f.texto("No. carta porte", nuevo ? "" : v.cartaPorte());
        TextField factura = f.add("Monto facturado $", Ui.numField(nuevo ? 0 : v.montoFactura()));

        // Resultado calculado en vivo
        Label rRend = new Label(), rDiesel = new Label(), rGastos = new Label(), rUtil = new Label();
        rUtil.getStyleClass().add("resultado-utilidad");
        GridPane resumen = new GridPane();
        resumen.setHgap(16);
        resumen.setVgap(4);
        resumen.addRow(0, new Label("Rendimiento"), rRend, new Label("Diésel"), rDiesel);
        resumen.addRow(1, new Label("Gastos totales"), rGastos);
        Label tituloRes = new Label("Resultado del viaje");
        tituloRes.getStyleClass().add("form-seccion");
        Label tituloUtil = new Label("Utilidad bruta (factura − gastos)");
        tituloUtil.getStyleClass().add("nota");
        VBox resultado = new VBox(4, tituloRes, resumen, new Separator(), tituloUtil, rUtil);
        resultado.getStyleClass().add("resultado");
        f.bloque(resultado);
        Runnable recalcular = () -> {
            Viaje t = new Viaje(null, null, 0, null, null, null, 0, Ui.numSilencioso(km), Ui.numSilencioso(litros),
                    Ui.numSilencioso(precio), Ui.numSilencioso(casetas), Ui.numSilencioso(pagoChofer),
                    Ui.numSilencioso(muertos), null, null, Ui.numSilencioso(factura), null, null);
            rRend.setText(t.rendimiento() == 0 ? "—" : rend(t.rendimiento()) + " km/L");
            rDiesel.setText(Formato.dinero(t.costoDiesel()));
            rGastos.setText(Formato.dinero(t.gastosTotales()));
            rUtil.setText(Formato.dinero(t.utilidadBruta()));
            rUtil.getStyleClass().remove("negativo");
            if (t.utilidadBruta() < 0) rUtil.getStyleClass().add("negativo");
        };
        for (TextField tf : List.of(km, litros, precio, casetas, pagoChofer, muertos, factura)) {
            tf.textProperty().addListener((o, a, b) -> recalcular.run());
        }
        recalcular.run();

        f.show(() -> {
            LocalDate fe = Ui.fecha(fecha);
            if (fe == null) throw new IllegalArgumentException("La fecha es obligatoria.");
            Camion ca = camion.getValue();
            if (ca == null) throw new IllegalArgumentException("Seleccione el camión.");
            Chofer ch = chofer.getValue();
            Viaje nv = new Viaje(nuevo ? null : v.id(), fe, ca.id(), ch == null ? null : ch.id(),
                    Ui.texto(origen), Ui.texto(destino), Ui.num(ton, "Toneladas"), Ui.num(km, "Distancia"),
                    Ui.num(litros, "Litros"), Ui.num(precio, "Precio por litro"), Ui.num(casetas, "Casetas"),
                    Ui.num(pagoChofer, "Pago al chofer"), Ui.num(muertos, "Gastos muertos"), Ui.texto(nota),
                    Ui.texto(cp), Ui.num(factura, "Monto de la factura"), null, null);
            repo.guardar(nv);
            if (nuevo && sumarKm.isSelected() && nv.distanciaKm() > 0) camiones.sumarKm(ca.id(), nv.distanciaKm());
            return nv;
        }).ifPresent(x -> {
            cargarTabla();
            if (nuevo && sumarKm.isSelected() && x.distanciaKm() > 0) avisarServicio(x.camionId());
        });
    }

    /** Después de sumar km, avisa si el cambio de aceite ya toca. */
    private void avisarServicio(long camionId) {
        camiones.todos().stream().filter(c -> c.id() == camionId).findFirst().ifPresent(c -> {
            var n = com.camiones.service.Alertas.nivelServicio(c);
            if (n == com.camiones.model.Alerta.Nivel.VENCIDO) {
                Ui.info("⚠ El cambio de aceite de " + c.placas() + " ya está VENCIDO por "
                        + Formato.num(-c.kmRestantesServicio()) + " km.");
            } else if (n == com.camiones.model.Alerta.Nivel.POR_VENCER) {
                Ui.info("El cambio de aceite de " + c.placas() + " está próximo: faltan "
                        + Formato.num(c.kmRestantesServicio()) + " km.");
            }
        });
    }

    private double ultimoPrecio() {
        return repo.buscar(null, null, null).stream().mapToDouble(Viaje::precioLitro).filter(p -> p > 0).findFirst().orElse(0);
    }

    private static void seleccionar(ComboBox<Camion> cb, long id) {
        cb.getItems().stream().filter(c -> c.id() == id).findFirst().ifPresent(cb::setValue);
    }

    private void eliminar() {
        Viaje v = Ui.seleccion(tabla, "un viaje");
        if (Ui.confirmar("¿Eliminar el viaje del " + Formato.fecha(v.fecha()) + " (" + v.camionPlacas() + ")?")) {
            repo.eliminar(v.id());
            cargarTabla();
        }
    }

    private void cargarTabla() {
        Camion c = filtroCamion.getValue();
        List<Viaje> lista = repo.buscar(c == null ? null : c.id(), Ui.fecha(desde), Ui.fecha(hasta));
        tabla.setItems(FXCollections.observableArrayList(lista));

        double kmT = lista.stream().mapToDouble(Viaje::distanciaKm).sum();
        double lt = lista.stream().mapToDouble(Viaje::litros).sum();
        double fac = lista.stream().mapToDouble(Viaje::montoFactura).sum();
        double gas = lista.stream().mapToDouble(Viaje::gastosTotales).sum();
        totViajes.setText(String.valueOf(lista.size()));
        totKm.setText(Formato.num(kmT));
        totRend.setText(lt > 0 ? rend(kmT / lt) + " km/L" : "—");
        totFactura.setText(Formato.dinero(fac));
        totGastos.setText(Formato.dinero(gas));
        totUtilidad.setText(Formato.dinero(fac - gas));
        totUtilidad.getStyleClass().remove("negativo");
        if (fac - gas < 0) totUtilidad.getStyleClass().add("negativo");
    }

    @Override
    public String titulo() {
        return "Viajes";
    }

    @Override
    public Node nodo() {
        return raiz;
    }

    @Override
    public void refrescar() {
        Camion sel = filtroCamion.getValue();
        var items = FXCollections.observableArrayList(camiones.todos());
        items.addFirst(Camion.TODOS);
        filtroCamion.setItems(items);
        filtroCamion.setValue(sel == null || sel.id() == null ? Camion.TODOS
                : items.stream().filter(c -> Objects.equals(c.id(), sel.id())).findFirst().orElse(Camion.TODOS));
        cargarTabla();
    }
}
