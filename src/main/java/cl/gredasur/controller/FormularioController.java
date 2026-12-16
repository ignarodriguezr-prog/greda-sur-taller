package cl.gredasur.controller;

import cl.gredasur.dao.PersistenciaException;
import cl.gredasur.model.Cliente;
import cl.gredasur.model.EncargoCeramica;
import cl.gredasur.model.Escultura;
import cl.gredasur.model.Esmalte;
import cl.gredasur.model.EstadoEncargo;
import cl.gredasur.model.ReglaNegocioException;
import cl.gredasur.model.ValidacionException;
import cl.gredasur.model.Vajilla;
import cl.gredasur.repository.EncargoRepository;
import cl.gredasur.util.Validador;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;

/**
 * CONTROLADOR del formulario (vista secundaria). Sirve para REGISTRAR y para EDITAR.
 * 1) lee los campos, 2) construye el objeto del modelo (que se valida solo),
 * 3) lo entrega al Repository. Si algo falla, muestra el mensaje de la excepción.
 */
public class FormularioController {

    @FXML private Label lblTitulo;
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtDescripcion;
    @FXML private DatePicker dpFecha;
    @FXML private TextField txtUnidades;
    @FXML private ComboBox<EstadoEncargo> cmbEstado;

    @FXML private RadioButton rbClienteExistente;
    @FXML private RadioButton rbClienteNuevo;
    @FXML private ComboBox<Cliente> cmbCliente;
    @FXML private TextField txtCodigoCliente;
    @FXML private TextField txtNombreCliente;

    @FXML private VBox panelVajilla;
    @FXML private TextField txtPiezas;
    @FXML private ComboBox<Esmalte> cmbEsmalte;

    @FXML private VBox panelEscultura;
    @FXML private TextField txtAltura;
    @FXML private TextField txtComplejidad;

    @FXML private Label lblError;

    private EncargoRepository repositorio;
    private EncargoCeramica encargoOriginal;   // null = modo registro
    private boolean guardado = false;

    @FXML
    private void initialize() {
        cmbTipo.getItems().addAll(Vajilla.TIPO, Escultura.TIPO);
        cmbEsmalte.getItems().addAll(Esmalte.values());
        dpFecha.setValue(LocalDate.now());

        // RF6: al cambiar el tipo, solo quedan habilitados sus datos propios.
        cmbTipo.valueProperty().addListener((obs, anterior, tipo) -> actualizarPanelesPorTipo(tipo));
        actualizarPanelesPorTipo(null);

        // RF1: cliente existente o cliente nuevo en el mismo formulario.
        rbClienteNuevo.selectedProperty().addListener((obs, anterior, nuevo) -> actualizarCamposCliente());
        actualizarCamposCliente();
    }

    /**
     * Recibe los datos desde la vista principal (paso de datos entre vistas, IL 2.6).
     * @param encargo null para registrar uno nuevo; el encargo seleccionado para editar.
     */
    public void preparar(EncargoRepository repositorio, EncargoCeramica encargo) {
        this.repositorio = repositorio;
        this.encargoOriginal = encargo;
        try {
            cmbCliente.getItems().setAll(repositorio.listarClientes());
            if (encargo == null) {
                prepararRegistro();
            } else {
                prepararEdicion(encargo);
            }
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    private void prepararRegistro() throws PersistenciaException {
        lblTitulo.setText("Nuevo encargo");
        txtCodigo.setText(repositorio.siguienteCodigo());   // sugerido, se puede cambiar
        // C6: todo registro nuevo comienza en el primer estado; no se puede elegir otro.
        cmbEstado.getItems().setAll(EstadoEncargo.REGISTRADO);
        cmbEstado.setValue(EstadoEncargo.REGISTRADO);
        cmbEstado.setDisable(true);
    }

    /** RF4: carga los datos del encargo seleccionado. El código NO es editable (C5). */
    private void prepararEdicion(EncargoCeramica encargo) {
        lblTitulo.setText("Editar encargo " + encargo.getCodigo());
        txtCodigo.setText(encargo.getCodigo());
        txtCodigo.setDisable(true);
        cmbTipo.setValue(encargo.getTipo());
        cmbTipo.setDisable(true);                        // el tipo tampoco cambia al editar
        txtDescripcion.setText(encargo.getDescripcion());
        dpFecha.setValue(encargo.getFechaRegistro());
        txtUnidades.setText(String.valueOf(encargo.getUnidades()));

        // R1: solo se ofrece el estado actual y el siguiente.
        EstadoEncargo actual = encargo.getEstado();
        cmbEstado.getItems().setAll(actual);
        if (actual.siguiente() != null) {
            cmbEstado.getItems().add(actual.siguiente());
        }
        cmbEstado.setValue(actual);

        rbClienteExistente.setSelected(true);
        cmbCliente.setValue(encargo.getCliente());

        // Polimorfismo + downcast seguro: se cargan los datos propios según el subtipo real.
        if (encargo instanceof Vajilla) {
            Vajilla v = (Vajilla) encargo;
            txtPiezas.setText(String.valueOf(v.getPiezasPorUnidad()));
            cmbEsmalte.setValue(v.getEsmalte());
        } else if (encargo instanceof Escultura) {
            Escultura s = (Escultura) encargo;
            txtAltura.setText(String.valueOf(s.getAlturaCm()));
            txtComplejidad.setText(String.valueOf(s.getComplejidad()));
        }
    }

    // --------------------------------------------------------- comportamiento UI

    private void actualizarPanelesPorTipo(String tipo) {
        boolean esVajilla = Vajilla.TIPO.equals(tipo);
        boolean esEscultura = Escultura.TIPO.equals(tipo);
        panelVajilla.setDisable(!esVajilla);
        panelEscultura.setDisable(!esEscultura);
        if (!esVajilla) {
            txtPiezas.clear();
            cmbEsmalte.setValue(null);
        }
        if (!esEscultura) {
            txtAltura.clear();
            txtComplejidad.clear();
        }
    }

    private void actualizarCamposCliente() {
        boolean nuevo = rbClienteNuevo.isSelected();
        cmbCliente.setDisable(nuevo);
        txtCodigoCliente.setDisable(!nuevo);
        txtNombreCliente.setDisable(!nuevo);
    }

    // ---------------------------------------------------------------- guardar

    @FXML
    private void onGuardar() {
        try {
            EncargoCeramica encargo = construirEncargo();
            if (encargoOriginal == null) {
                repositorio.registrar(encargo, rbClienteNuevo.isSelected());
            } else {
                repositorio.actualizar(encargo);
            }
            guardado = true;
            cerrar();
        } catch (ValidacionException | ReglaNegocioException | PersistenciaException e) {
            // Las tres excepciones se manejan igual: se informa qué corregir y no se cierra.
            mostrarError(e.getMessage());
        }
    }

    /** Lee el formulario y crea Vajilla o Escultura. Cualquier dato inválido lanza ValidacionException. */
    private EncargoCeramica construirEncargo() throws ValidacionException {
        String tipo = Validador.requerido(cmbTipo.getValue(), "Tipo");
        String codigo = txtCodigo.getText();
        String descripcion = txtDescripcion.getText();
        LocalDate fecha = dpFecha.getValue();
        int unidades = Validador.rango(txtUnidades.getText(),
                EncargoCeramica.UNIDADES_MIN, EncargoCeramica.UNIDADES_MAX, "Unidades solicitadas");
        EstadoEncargo estado = Validador.requerido(cmbEstado.getValue(), "Estado");
        Cliente cliente = leerCliente();

        if (Vajilla.TIPO.equals(tipo)) {
            int piezas = Validador.rango(txtPiezas.getText(),
                    Vajilla.PIEZAS_MIN, Vajilla.PIEZAS_MAX, "Piezas por unidad");
            Esmalte esmalte = Validador.requerido(cmbEsmalte.getValue(), "Esmalte");
            return new Vajilla(codigo, descripcion, fecha, unidades, estado, cliente, piezas, esmalte);
        }
        int altura = Validador.rango(txtAltura.getText(),
                Escultura.ALTURA_MIN, Escultura.ALTURA_MAX, "Altura (cm)");
        int complejidad = Validador.rango(txtComplejidad.getText(),
                Escultura.COMPLEJIDAD_MIN, Escultura.COMPLEJIDAD_MAX, "Complejidad");
        return new Escultura(codigo, descripcion, fecha, unidades, estado, cliente, altura, complejidad);
    }

    private Cliente leerCliente() throws ValidacionException {
        if (rbClienteNuevo.isSelected()) {
            return new Cliente(txtCodigoCliente.getText(), txtNombreCliente.getText());
        }
        return Validador.requerido(cmbCliente.getValue(), "Cliente");
    }

    @FXML
    private void onCancelar() {
        cerrar();
    }

    private void mostrarError(String mensaje) {
        lblError.setText("⚠ " + mensaje);
    }

    private void cerrar() {
        ((Stage) lblTitulo.getScene().getWindow()).close();
    }

    /** La vista principal lo consulta al cerrarse la ventana para saber si debe refrescar. */
    public boolean fueGuardado() {
        return guardado;
    }
}
