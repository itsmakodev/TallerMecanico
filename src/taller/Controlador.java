package taller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Una instancia por sesión de consola. El dominio conserva los registros confirmados. */
public final class Controlador {
    private final Taller taller;
    private DatosPersonales datosAlta;
    private Cliente clienteEnCurso;
    private Empleado empleadoEnCurso;
    private Orden_Reparacion ordenEnCurso;
    private Pieza piezaEnCurso;
    private Alquiler alquilerEnCurso;

    public Controlador(Taller taller) { this.taller = Objects.requireNonNull(taller); }

    public void cancelarGestion() {
        datosAlta = null;
        clienteEnCurso = null;
        ordenEnCurso = null;
        piezaEnCurso = null;
        alquilerEnCurso = null;
    }

    public void cerrarSesion() {
        cancelarGestion();
        empleadoEnCurso = null;
    }

    public void IDCliente(String nombre, String apellido, String dni, String telefono, String direccion) {
        cancelarGestion();
        DatosPersonales datos = new DatosPersonales(nombre, apellido, dni, telefono, direccion);
        if (taller.existeCliente(dni)) throw new IllegalArgumentException("Ese DNI ya está registrado.");
        datosAlta = datos;
    }

    public Cliente confirmarAlta() {
        DatosPersonales datos = seleccionado(datosAlta, "Valide los datos del cliente antes de confirmar.");
        datosAlta = null;
        return taller.crearCliente(datos);
    }

    public Cliente introducirDNI(String dni) {
        cancelarGestion();
        clienteEnCurso = taller.obtenerCliente(dni);
        return clienteEnCurso;
    }

    public void confirmarBajaCliente() {
        taller.eliminarCliente(seleccionado(clienteEnCurso, "Seleccione primero un cliente activo."));
        clienteEnCurso = null;
    }

    public void modificarCliente(String dni, String nombre, String apellido, String telefono, String direccion) {
        taller.obtenerCliente(dni).actualizarDatos(new DatosPersonales(nombre, apellido, dni, telefono, direccion));
    }

    public Empleado altaEmpleado(String nombre, String apellido, String dni, String telefono, String direccion) {
        return taller.altaEmpleado(new DatosPersonales(nombre, apellido, dni, telefono, direccion));
    }

    public void bajaEmpleado(String dni) { taller.bajaEmpleado(dni); }

    public void modificarEmpleado(String dni, String nombre, String apellido, String telefono, String direccion) {
        taller.obtenerEmpleado(dni).actualizarDatos(new DatosPersonales(nombre, apellido, dni, telefono, direccion));
    }

    public Vehiculo registrarVehiculo(String dni, String marca, String modelo, String color, String matricula) {
        return taller.registrarVehiculo(dni, marca, modelo, color, matricula);
    }

    public Orden_Reparacion asignarOrden(String dniEmpleado, String matricula) {
        return taller.crearOrden(dniEmpleado, matricula);
    }

    public void cancelarOrden(int id) { taller.obtenerOrden(id).cancelar(); }
    public Factura generarFactura(int idOrden) { return taller.generarFactura(idOrden); }

    public Alquiler iniciarAlquiler(String dni, int numDias) {
        cancelarGestion();
        alquilerEnCurso = taller.crearAlquiler(dni, numDias);
        return alquilerEnCurso;
    }

    public BigDecimal introducirVehiculo(String id) {
        Alquiler alquiler = seleccionado(alquilerEnCurso, "Inicie primero el alquiler.");
        alquiler.añadirVehiculo(taller.obtenerVehiculoCortesia(id));
        return alquiler.getPrecioTotal();
    }

    public String confirmarAlquiler() {
        Alquiler alquiler = seleccionado(alquilerEnCurso, "Falta un alquiler en curso.");
        taller.confirmarAlquiler(alquiler);
        alquilerEnCurso = null;
        return alquiler.generarRecibo();
    }

    public BigDecimal introducirIDAlquiler(int id) {
        cancelarGestion();
        Alquiler alquiler = taller.obtenerAlquiler(id);
        BigDecimal ajuste = alquiler.calcularAjuste(taller.fechaSistema());
        alquilerEnCurso = alquiler;
        return ajuste;
    }

    public String confirmarDevolucion() {
        Alquiler alquiler = seleccionado(alquilerEnCurso, "Seleccione un alquiler activo.");
        alquiler.registrarDevolucion(taller.fechaSistema());
        alquilerEnCurso = null;
        return alquiler.generarResguardo();
    }

    public String reciboAlquilerEnCurso() {
        return seleccionado(alquilerEnCurso, "Seleccione un alquiler activo.").generarRecibo();
    }

    public Empleado identificarEmpleado(String dni) {
        cerrarSesion();
        empleadoEnCurso = taller.obtenerEmpleado(dni);
        return empleadoEnCurso;
    }

    private Empleado empleadoActual() {
        Empleado empleado = seleccionado(empleadoEnCurso, "Identifique primero al mecánico.");
        if (!empleado.isActivo()) throw new IllegalStateException("El empleado está de baja.");
        return empleado;
    }

    private void verificarAsignacion(Orden_Reparacion orden) {
        if (!orden.comprobarAsignacion(empleadoActual())) {
            throw new IllegalStateException("La orden no está asignada a este mecánico.");
        }
    }

    public Orden_Reparacion identificarOrden(int id) {
        cancelarGestion();
        Orden_Reparacion orden = taller.obtenerOrden(id);
        verificarAsignacion(orden);
        if (!orden.getEstado().equals("asignada") && !orden.getEstado().equals("en reparación")) {
            throw new IllegalStateException("La orden está cerrada.");
        }
        ordenEnCurso = orden;
        return orden;
    }

    public void iniciarReparacion(String diagnostico) {
        Orden_Reparacion orden = seleccionado(ordenEnCurso, "Seleccione primero la orden.");
        verificarAsignacion(orden);
        orden.iniciarReparacion(diagnostico);
    }

    public void finalizarReparacion(String intervencion, String resultado, BigDecimal coste) {
        Orden_Reparacion orden = seleccionado(ordenEnCurso, "Seleccione primero la orden.");
        verificarAsignacion(orden);
        orden.finalizarReparacion(intervencion, resultado, coste, taller.fechaSistema());
        cancelarGestion();
    }

    public int solicitarPiezas(int idOrden, String idPieza) {
        cancelarGestion();
        Orden_Reparacion orden = taller.obtenerOrden(idOrden);
        validarSolicitud(orden);
        Pieza pieza = taller.obtenerPieza(idPieza);
        ordenEnCurso = orden;
        piezaEnCurso = pieza;
        return pieza.getCantidad();
    }

    private void validarSolicitud(Orden_Reparacion orden) {
        verificarAsignacion(orden);
        if (!orden.getEstado().equals("en reparación")) {
            throw new IllegalStateException("La orden debe estar en reparación para solicitar piezas.");
        }
    }

    public Optional<SolicitudPiezas> introducirNumPiezas(int numPiezas) {
        Pieza pieza = seleccionado(piezaEnCurso, "Seleccione la orden y la pieza.");
        validarSolicitud(ordenEnCurso);
        if (numPiezas <= 0) throw new IllegalArgumentException("Indique una cantidad positiva.");
        int faltante = Math.max(0, numPiezas - pieza.getCantidad());
        Optional<SolicitudPiezas> solicitud = faltante == 0 ? Optional.empty()
                : Optional.of(taller.registrarSolicitud(empleadoActual(), ordenEnCurso, pieza, faltante));
        cancelarGestion();
        return solicitud;
    }

    public void actualizarStock(String idPieza, int cantidad) { taller.obtenerPieza(idPieza).actualizarStock(cantidad); }
    public void cambiarMantenimiento(String id, boolean iniciar) { taller.obtenerVehiculoCortesia(id).cambiarMantenimiento(iniciar); }
    public List<SolicitudPiezas> listarSolicitudes() { return taller.listarSolicitudes(); }
    public List<Pieza> listarPiezas() { return taller.listarPiezas(); }
    public List<Cliente> clientesActivos() { return taller.clientesActivos(); }
    public List<Empleado> empleadosActivos() { return taller.empleadosActivos(); }
    public List<Orden_Reparacion> listarOrdenes() { return taller.listarOrdenes(); }
    public List<Alquiler> listarAlquileres() { return taller.listarAlquileres(); }
    public List<Vehiculo_Cortesia> vehiculosDisponibles() { return taller.vehiculosDisponibles(); }
    public List<Vehiculo_Cortesia> flotaCortesia() { return taller.flotaCortesia(); }

    private static <T> T seleccionado(T valor, String mensaje) {
        if (valor == null) throw new IllegalStateException(mensaje);
        return valor;
    }
}
