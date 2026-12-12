package taller;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Registro del taller. Los índices sólo contienen personas activas. */
public final class Taller {
    private final Map<String, Cliente> clientes = new LinkedHashMap<>();
    private final Map<String, Empleado> empleados = new LinkedHashMap<>();
    private final Map<String, Vehiculo_Cortesia> flota = new LinkedHashMap<>();
    private final Map<String, Pieza> piezas = new LinkedHashMap<>();
    private final Map<Integer, Orden_Reparacion> ordenes = new LinkedHashMap<>();
    private final Map<Integer, Alquiler> alquileres = new LinkedHashMap<>();
    private final Administrador administrador;
    private final Clock reloj;
    private int siguienteOrden = 1;
    private int siguienteAlquiler = 1;
    private int siguienteSolicitud = 1;
    private int siguienteFactura = 1;

    public Taller(Administrador administrador, Clock reloj) {
        this.administrador = Objects.requireNonNull(administrador);
        this.reloj = Objects.requireNonNull(reloj);
    }

    public LocalDate fechaSistema() { return LocalDate.now(reloj); }
    public boolean existeCliente(String dni) { return clientes.containsKey(DatosPersonales.normalizarDni(dni)); }

    public Cliente crearCliente(DatosPersonales datos) {
        if (existeCliente(datos.dni())) throw new IllegalArgumentException("Ese cliente ya está registrado.");
        Cliente cliente = new Cliente(datos);
        clientes.put(datos.dni(), cliente);
        return cliente;
    }

    public Empleado altaEmpleado(DatosPersonales datos) {
        Empleado empleado = new Empleado(datos);
        if (empleados.putIfAbsent(datos.dni(), empleado) != null) {
            throw new IllegalArgumentException("Ya existe un empleado con ese DNI.");
        }
        return empleado;
    }

    public Cliente obtenerCliente(String dni) {
        return obtener(clientes, DatosPersonales.normalizarDni(dni), "Cliente activo");
    }

    public Empleado obtenerEmpleado(String dni) {
        return obtener(empleados, DatosPersonales.normalizarDni(dni), "Empleado activo");
    }

    public void eliminarCliente(Cliente cliente) {
        if (!clientes.remove(cliente.getDni(), cliente)) throw new IllegalStateException("El cliente ya no está activo.");
        cliente.desactivar();
    }

    public void bajaEmpleado(String dni) {
        Empleado empleado = obtenerEmpleado(dni);
        empleados.remove(empleado.getDni());
        empleado.desactivar();
    }

    private Vehiculo buscarVehiculo(String matricula) {
        String clave = Vehiculo.normalizarMatricula(matricula);
        for (Cliente cliente : clientes.values()) {
            Vehiculo vehiculo = cliente.buscarVehiculo(clave);
            if (vehiculo != null) return vehiculo;
        }
        return null;
    }

    public Vehiculo registrarVehiculo(String dni, String marca, String modelo, String color, String matricula) {
        Cliente propietario = obtenerCliente(dni);
        if (buscarVehiculo(matricula) != null) throw new IllegalArgumentException("Matrícula ya registrada.");
        return propietario.registrarVehiculo(marca, modelo, color, matricula);
    }

    public Orden_Reparacion crearOrden(String dniEmpleado, String matricula) {
        Empleado empleado = obtenerEmpleado(dniEmpleado);
        Vehiculo vehiculo = buscarVehiculo(matricula);
        if (vehiculo == null) throw new IllegalArgumentException("No se encontró el vehículo de un cliente activo.");
        Orden_Reparacion orden = new Orden_Reparacion(siguienteOrden, fechaSistema(), empleado, vehiculo, vehiculo.getCliente());
        ordenes.put(siguienteOrden++, orden);
        return orden;
    }

    public Orden_Reparacion obtenerOrden(int id) { return obtener(ordenes, id, "Orden"); }

    public Factura generarFactura(int idOrden) {
        Orden_Reparacion orden = obtenerOrden(idOrden);
        if (orden.getFactura() != null) return orden.getFactura();
        Factura factura = orden.generarFactura(siguienteFactura, fechaSistema());
        siguienteFactura++;
        return factura;
    }

    public void registrarVehiculoCortesia(Vehiculo_Cortesia vehiculo) {
        String id = DatosPersonales.clave(vehiculo.getId(), "ID de cortesía");
        String matricula = Vehiculo.normalizarMatricula(vehiculo.getMatricula());
        if (flota.containsKey(id) || flota.values().stream()
                .anyMatch(v -> Vehiculo.normalizarMatricula(v.getMatricula()).equals(matricula))) {
            throw new IllegalArgumentException("Ya existe ese ID o matrícula en la flota de cortesía.");
        }
        flota.put(id, vehiculo);
    }

    public Vehiculo_Cortesia obtenerVehiculoCortesia(String id) {
        return obtener(flota, DatosPersonales.clave(id, "ID de cortesía"), "Vehículo de cortesía");
    }

    public Alquiler crearAlquiler(String dni, int dias) {
        Cliente cliente = obtenerCliente(dni);
        Alquiler borrador = new Alquiler(siguienteAlquiler, cliente, dias, fechaSistema());
        siguienteAlquiler++;
        return borrador;
    }

    void confirmarAlquiler(Alquiler alquiler) {
        if (!alquiler.getCliente().isActivo()) throw new IllegalStateException("El cliente ya no está activo.");
        alquiler.confirmarAlquiler();
        alquileres.put(alquiler.getId(), alquiler);
    }

    public Alquiler obtenerAlquiler(int id) { return obtener(alquileres, id, "Alquiler"); }

    public void registrarPieza(Pieza pieza) {
        String id = DatosPersonales.clave(pieza.getId(), "referencia");
        if (piezas.putIfAbsent(id, pieza) != null) throw new IllegalArgumentException("Referencia de pieza duplicada.");
    }

    public Pieza obtenerPieza(String id) { return obtener(piezas, DatosPersonales.clave(id, "referencia"), "Pieza"); }

    public SolicitudPiezas registrarSolicitud(Empleado empleado, Orden_Reparacion orden, Pieza pieza, int faltante) {
        SolicitudPiezas solicitud = administrador.registrarSolicitud(empleado, orden, pieza, faltante, siguienteSolicitud);
        siguienteSolicitud++;
        return solicitud;
    }

    public List<SolicitudPiezas> listarSolicitudes() { return administrador.getListaSolicitudes(); }
    public List<Cliente> clientesActivos() { return List.copyOf(clientes.values()); }
    public List<Empleado> empleadosActivos() { return List.copyOf(empleados.values()); }
    public List<Orden_Reparacion> listarOrdenes() { return List.copyOf(ordenes.values()); }
    public List<Alquiler> listarAlquileres() { return List.copyOf(alquileres.values()); }
    public List<Pieza> listarPiezas() { return List.copyOf(piezas.values()); }
    public List<Vehiculo_Cortesia> flotaCortesia() { return List.copyOf(flota.values()); }
    public List<Vehiculo_Cortesia> vehiculosDisponibles() {
        return flota.values().stream().filter(Vehiculo_Cortesia::estaDisponible).toList();
    }

    private static <K, V> V obtener(Map<K, V> registros, K id, String tipo) {
        V registro = registros.get(id);
        if (registro == null) throw new IllegalArgumentException(tipo + " no encontrado: " + id);
        return registro;
    }
}
