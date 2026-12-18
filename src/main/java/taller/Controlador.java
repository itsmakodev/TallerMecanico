package taller;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Controlador {
    private final Taller taller;
    private DatosPersonales datosAlta;
    private Cliente clienteEnCurso;
    private Empleado empleadoEnCurso;
    private Orden_Reparacion ordenEnCurso;
    private Pieza piezaEnCurso;
    private Alquiler alquilerEnCurso;
    private LocalDate fechaLiquidacion;

    public Controlador(Taller taller) {
        this.taller = Objects.requireNonNull(taller);
    }

    public Socio altaSocio(String dni, boolean pago) { return taller.altaSocio(dni, pago); }
    public Socio consultarSocio(int id) { return taller.obtenerSocio(id); }
    public List<Socio> listarSocios() { return taller.listarSocios(); }
    public boolean vigente(int id) { return consultarSocio(id).vigente(taller.fechaSistema()); }
    public void bajaSocio(int id) { taller.bajaSocio(id); }

    public Venta abrirVenta(String ticket, String dni, double importe) {
        return taller.abrirVenta(ticket, dni, importe);
    }

    public List<DocumentoCobro> listarDocumentos() { return taller.listarDocumentos(); }
    public DocumentoCobro consultarDocumento(String clave) { return taller.documento(clave); }
    public DocumentoCobro cobrar(String clave) { return taller.cobrar(clave); }

    public double preverDescuento(int id, String clave, double importe) {
        return taller.preverDescuento(id, clave, importe);
    }

    public DocumentoCobro descontar(int id, String clave, double importe) {
        return taller.descontar(id, clave, importe);
    }

    public double registrarVenta(int id, String clave) {
        return taller.acreditar(id, clave, Venta.class);
    }

    public double registrarReparacion(int id, String clave) {
        return taller.acreditar(id, clave, Factura.class);
    }

    public void cancelarGestion() {
        datosAlta = null;
        clienteEnCurso = null;
        ordenEnCurso = null;
        piezaEnCurso = null;
        alquilerEnCurso = null;
        fechaLiquidacion = null;
    }

    public void cerrarSesion() {
        cancelarGestion();
        empleadoEnCurso = null;
    }

    public boolean existeCliente(String dni) {
        return taller.existeCliente(dni);
    }

    public void IDCliente(String nombre, String apellido, String dni, String telefono, String direccion) {
        cancelarGestion();
        DatosPersonales datos = new DatosPersonales(nombre, apellido, dni, telefono, direccion);
        if (taller.existeCliente(dni)) {
            throw new IllegalArgumentException("Ese DNI ya está registrado.");
        }
        datosAlta = datos;
    }

    public Cliente confirmarAlta() {
        DatosPersonales datos = seleccionado(datosAlta, "Valide los datos del cliente antes de confirmar.");
        datosAlta = null;
        return taller.crearCliente(datos);
    }

    public Cliente consultarCliente(String dni) {
        return taller.obtenerCliente(dni);
    }

    public Cliente introducirDNI(String dni) {
        cancelarGestion();
        clienteEnCurso = consultarCliente(dni);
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

    public void bajaEmpleado(String dni) {
        taller.bajaEmpleado(dni);
    }

    public void modificarEmpleado(String dni, String nombre, String apellido, String telefono, String direccion) {
        taller.obtenerEmpleado(dni).actualizarDatos(new DatosPersonales(nombre, apellido, dni, telefono, direccion));
    }

    public Vehiculo registrarVehiculo(String dni, String marca, String modelo, String color, String matricula) {
        return taller.registrarVehiculo(dni, marca, modelo, color, matricula);
    }

    public Orden_Reparacion asignarOrden(String dniEmpleado, String matricula) {
        return taller.crearOrden(dniEmpleado, matricula);
    }

    public void cancelarOrden(int id) {
        taller.obtenerOrden(id).cancelar();
    }

    public Factura generarFactura(int idOrden) {
        return taller.generarFactura(idOrden);
    }

    public Alquiler iniciarAlquiler(String dni, int numDias) {
        cancelarGestion();
        alquilerEnCurso = taller.crearAlquiler(dni, numDias);
        return alquilerEnCurso;
    }

    public double introducirVehiculo(String id) {
        Alquiler alquiler = seleccionado(alquilerEnCurso, "Inicie primero el alquiler.");
        alquiler.añadirVehiculo(taller.obtenerVehiculoCortesia(id));
        return alquiler.getPrecioTotal();
    }

    public Vehiculo_Cortesia consultarVehiculoCortesia(String id) {
        return taller.obtenerVehiculoCortesia(id);
    }

    public String confirmarAlquiler() {
        Alquiler alquiler = seleccionado(alquilerEnCurso, "Falta un alquiler en curso.");
        taller.confirmarAlquiler(alquiler);
        alquilerEnCurso = null;
        return alquiler.generarRecibo();
    }

    public double introducirIDAlquiler(int id) {
        cancelarGestion();
        Alquiler alquiler = taller.obtenerAlquiler(id);
        LocalDate hoy = taller.fechaSistema();
        double ajuste = alquiler.calcularAjuste(hoy);
        fechaLiquidacion = hoy;
        alquilerEnCurso = alquiler;
        return ajuste;
    }

    public String confirmarDevolucion() {
        Alquiler alquiler = seleccionado(alquilerEnCurso, "Seleccione un alquiler activo.");
        if (fechaLiquidacion == null || !fechaLiquidacion.equals(taller.fechaSistema())) {
            throw new IllegalStateException("Vuelva a consultar el alquiler para revisar la liquidación de hoy.");
        }
        alquiler.registrarDevolucion(fechaLiquidacion);
        cancelarGestion();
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
        if (!empleado.isActivo()) {
            throw new IllegalStateException("El empleado está de baja.");
        }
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
        if (!orden.estaAbierta()) {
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

    public void finalizarReparacion(String intervencion, String resultado, double coste) {
        Orden_Reparacion orden = seleccionado(ordenEnCurso, "Seleccione primero la orden.");
        verificarAsignacion(orden);
        orden.finalizarReparacion(intervencion, resultado, coste, taller.fechaSistema());
        cancelarGestion();
    }

    public int solicitarPiezas(int idOrden, String idPieza) {
        cancelarGestion();
        Orden_Reparacion orden = taller.obtenerOrden(idOrden);
        orden.validarSolicitud(empleadoActual());
        Pieza pieza = taller.obtenerPieza(idPieza);
        ordenEnCurso = orden;
        piezaEnCurso = pieza;
        return pieza.getCantidad();
    }

    public Optional<SolicitudPiezas> introducirNumPiezas(int numPiezas) {
        Pieza pieza = seleccionado(piezaEnCurso, "Seleccione la orden y la pieza.");
        Empleado empleado = empleadoActual();
        ordenEnCurso.validarSolicitud(empleado);
        int faltante = pieza.calcularFaltante(numPiezas);
        if (faltante == 0) {
            cancelarGestion();
            return Optional.empty();
        }

        SolicitudPiezas solicitud = taller.registrarSolicitud(empleado, ordenEnCurso, pieza, faltante);
        cancelarGestion();
        return Optional.of(solicitud);
    }

    public void actualizarStock(String idPieza, int cantidad) {
        taller.obtenerPieza(idPieza).actualizarStock(cantidad);
    }

    public void cambiarMantenimiento(String id, boolean iniciar) {
        taller.obtenerVehiculoCortesia(id).cambiarMantenimiento(iniciar);
    }

    public List<SolicitudPiezas> listarSolicitudes() {
        return taller.listarSolicitudes();
    }

    public List<Pieza> listarPiezas() {
        return taller.listarPiezas();
    }

    public List<Cliente> clientesActivos() {
        return taller.clientesActivos();
    }

    public List<Cliente> clientesDeBaja() {
        return taller.clientesDeBaja();
    }

    public List<Empleado> empleadosActivos() {
        return taller.empleadosActivos();
    }

    public List<Orden_Reparacion> listarOrdenes() {
        return taller.listarOrdenes();
    }

    public List<Alquiler> listarAlquileres() {
        return taller.listarAlquileres();
    }

    public List<Vehiculo_Cortesia> vehiculosDisponibles() {
        return taller.vehiculosDisponibles();
    }

    public List<Vehiculo_Cortesia> flotaCortesia() {
        return taller.flotaCortesia();
    }

    private static <T> T seleccionado(T valor, String mensaje) {
        if (valor == null) {
            throw new IllegalStateException(mensaje);
        }
        return valor;
    }
}
