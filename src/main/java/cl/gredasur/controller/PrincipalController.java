package cl.gredasur.controller;

import cl.gredasur.App;
import cl.gredasur.dao.PersistenciaException;
import cl.gredasur.model.EncargoCeramica;
import cl.gredasur.model.EstadoEncargo;
import cl.gredasur.model.ReglaNegocioException;
import cl.gredasur.repository.EncargoRepository;
import cl.gredasur.util.Alertas;
import cl.gredasur.util.Formato;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;

/**
 * CONTROLADOR de la vista principal (MVC, IL 2.4).
 * Recibe los eventos de la vista, pide/entrega datos al Repository y actualiza la tabla.
 * No contiene SQL ni reglas de cálculo: eso vive en el modelo y en la capa de datos.
 */
public class PrincipalController {

    @FXML private TextField txtBuscar;
    @FXML private Button btnEditar;
    @FXML private Button btnAvanzar;
    @FXML private Button btnEliminar;
    @FXML private Label lblResumen;

    @FXML private TableView<EncargoCeramica> tablaEncargos;
    @FXML private TableColumn<EncargoCeramica, String> colCodigo;
    @FXML private TableColumn<EncargoCeramica, String> colTipo;
    @FXML private TableColumn<EncargoCeramica, String> colDescripcion;
    @FXML private TableColumn<EncargoCeramica, String> colCliente;
    @FXML private TableColumn<EncargoCeramica, LocalDate> colFecha;
    @FXML private TableColumn<EncargoCeramica, EstadoEncargo> colEstado;
    @FXML private TableColumn<EncargoCeramica, Number> colValor;

    /** Única puerta hacia los datos. */
    private final EncargoRepository repositorio = new EncargoRepository();

    /** Colección observable: si cambia, la tabla se redibuja sola (IL 2.5). */
    private final ObservableList<EncargoCeramica> encargos = FXCollections.observableArrayList();
    private FilteredList<EncargoCeramica> encargosFiltrados;

    /** JavaFX lo llama automáticamente después de inyectar los @FXML. */
    @FXML
    private void initialize() {
        configurarColumnas();
        configurarColoresPorEstado();
        configurarBusqueda();
        configurarBotones();
        cargarEncargos();
    }

    // ------------------------------------------------------------- tabla

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        // getTipo() y calcularValor() son POLIMÓRFICOS: cada fila responde según su subtipo real.
        colTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipo()));
        colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescripcion()));
        colCliente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCliente().getNombre()));
        colFecha.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getFechaRegistro()));
        colEstado.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getEstado()));
        colValor.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().calcularValor()));

        // Celdas con formato (la columna sigue ordenando por el valor real, no por el texto).
        colFecha.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate fecha, boolean vacia) {
                super.updateItem(fecha, vacia);
                setText(vacia ? null : Formato.fecha(fecha));
            }
        });
        colValor.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Number valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : Formato.moneda(valor.doubleValue()));
            }
        });
    }

    /** I2: cada fila recibe una clase CSS según su estado (estado-registrado, estado-en-proceso, ...). */
    private void configurarColoresPorEstado() {
        tablaEncargos.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(EncargoCeramica encargo, boolean vacia) {
                super.updateItem(encargo, vacia);
                getStyleClass().removeIf(clase -> clase.startsWith("estado-"));
                if (!vacia && encargo != null) {
                    getStyleClass().add(claseCss(encargo.getEstado()));
                }
            }
        });
    }

    private String claseCss(EstadoEncargo estado) {
        return "estado-" + estado.name().toLowerCase().replace('_', '-');
    }

    /** RF3: búsqueda en tiempo real por código o por nombre del cliente. */
    private void configurarBusqueda() {
        encargosFiltrados = new FilteredList<>(encargos, e -> true);
        txtBuscar.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro(texto));

        SortedList<EncargoCeramica> ordenados = new SortedList<>(encargosFiltrados);
        ordenados.comparatorProperty().bind(tablaEncargos.comparatorProperty());
        tablaEncargos.setItems(ordenados);
    }

    private void aplicarFiltro(String texto) {
        String buscado = texto == null ? "" : texto.trim().toLowerCase();
        encargosFiltrados.setPredicate(encargo -> {
            if (buscado.isEmpty()) {
                return true;
            }
            return encargo.getCodigo().toLowerCase().contains(buscado)
                    || encargo.getCliente().getNombre().toLowerCase().contains(buscado);
        });
        actualizarResumen();
    }

    /** Los botones se habilitan según la fila seleccionada (R1: un Cerrado no se edita ni elimina). */
    private void configurarBotones() {
        tablaEncargos.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, seleccionado) -> actualizarBotones(seleccionado));
        actualizarBotones(null);

        // Doble clic en una fila = editar
        tablaEncargos.setOnMouseClicked(evento -> {
            if (evento.getClickCount() == 2 && !btnEditar.isDisabled()) {
                onEditar();
            }
        });
    }

    private void actualizarBotones(EncargoCeramica seleccionado) {
        boolean bloqueado = seleccionado == null || !seleccionado.esModificable();
        btnEditar.setDisable(bloqueado);
        btnAvanzar.setDisable(bloqueado);
        btnEliminar.setDisable(bloqueado);
    }

    /** Lee todo desde MySQL y refresca la tabla (RF8: lo que se ve es lo que está guardado). */
    private void cargarEncargos() {
        try {
            encargos.setAll(repositorio.listarEncargos());
        } catch (PersistenciaException e) {
            encargos.clear();
            Alertas.error("Error de base de datos",
                    e.getMessage() + "\n\nRevise que MySQL esté iniciado y los datos de db.properties.");
        }
        actualizarResumen();
        actualizarBotones(tablaEncargos.getSelectionModel().getSelectedItem());
    }

    private void actualizarResumen() {
        lblResumen.setText(encargosFiltrados.size() + " de " + encargos.size() + " encargos");
    }

    private EncargoCeramica seleccionado() {
        return tablaEncargos.getSelectionModel().getSelectedItem();
    }

    // ------------------------------------------------------------- eventos

    @FXML
    private void onNuevo() {
        abrirFormulario(null);
    }

    @FXML
    private void onEditar() {
        EncargoCeramica encargo = seleccionado();
        if (encargo != null) {
            abrirFormulario(encargo);
        }
    }

    @FXML
    private void onAvanzarEstado() {
        EncargoCeramica encargo = seleccionado();
        if (encargo == null) {
            return;
        }
        EstadoEncargo siguiente = encargo.getEstado().siguiente();
        String aviso = siguiente == EstadoEncargo.CERRADO
                ? "\n\nAl quedar Cerrado ya no podrá editarse ni eliminarse."
                : "";
        if (!Alertas.confirmar("Avanzar estado", "¿Pasar el encargo " + encargo.getCodigo()
                + " de \"" + encargo.getEstado() + "\" a \"" + siguiente + "\"?" + aviso)) {
            return;
        }
        try {
            repositorio.avanzarEstado(encargo.getCodigo());
            cargarEncargos();
        } catch (ReglaNegocioException | PersistenciaException e) {
            Alertas.error("No se pudo avanzar el estado", e.getMessage());
        }
    }

    /** RF5: eliminar con confirmación previa. */
    @FXML
    private void onEliminar() {
        EncargoCeramica encargo = seleccionado();
        if (encargo == null) {
            return;
        }
        if (!Alertas.confirmar("Eliminar encargo", "¿Eliminar definitivamente el encargo "
                + encargo.getCodigo() + " de " + encargo.getCliente().getNombre() + "?")) {
            return;
        }
        try {
            repositorio.eliminar(encargo.getCodigo());
            cargarEncargos();
        } catch (ReglaNegocioException | PersistenciaException e) {
            Alertas.error("No se pudo eliminar", e.getMessage());
        }
    }

    // ------------------------------------------------------------ navegación

    /**
     * Navegación a la vista secundaria (IL 2.6): abre el formulario en una ventana modal
     * y le PASA los datos (repositorio y, si se edita, el encargo seleccionado).
     */
    private void abrirFormulario(EncargoCeramica encargoAEditar) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/cl/gredasur/view/formulario-view.fxml"));
            Parent raiz = loader.load();
            FormularioController formulario = loader.getController();
            formulario.preparar(repositorio, encargoAEditar);

            Stage ventana = new Stage();
            ventana.setTitle(encargoAEditar == null ? "Nuevo encargo" : "Editar encargo " + encargoAEditar.getCodigo());
            ventana.initOwner(tablaEncargos.getScene().getWindow());
            ventana.initModality(Modality.WINDOW_MODAL);
            Scene escena = new Scene(raiz);
            escena.getStylesheets().add(App.class.getResource(App.CSS).toExternalForm());
            ventana.setScene(escena);
            ventana.setResizable(false);
            ventana.showAndWait();                  // espera hasta que se cierre el formulario

            if (formulario.fueGuardado()) {
                cargarEncargos();                   // la tabla muestra los cambios (RF4)
            }
        } catch (IOException e) {
            Alertas.error("Error", "No se pudo abrir el formulario: " + e.getMessage());
        }
    }
}
