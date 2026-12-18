package taller;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Taller implements java.io.Serializable {
    private final Map<String, Cliente> clientes = new LinkedHashMap<>();
    private final List<Cliente> bajasClientes = new ArrayList<>();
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
    private final Map<Integer, Socio> socios = new LinkedHashMap<>();
    private final Map<String, DocumentoCobro> documentos = new LinkedHashMap<>();
    private int siguienteSocio = 1;
    private final java.util.Set<LocalDate> festivos = new java.util.HashSet<>();
    private int siguienteFactura = 1;

    public Taller(Administrador administrador, Clock reloj) {
        this.administrador = Objects.requireNonNull(administrador);
        this.reloj = Objects.requireNonNull(reloj);
    }

    public LocalDate fechaSistema() {
        return LocalDate.now(reloj);
    }

    public boolean existeCliente(String dni) {
        return clientes.containsKey(DatosPersonales.normalizarDni(dni));
    }

    public Cliente crearCliente(DatosPersonales datos) {
        if (existeCliente(datos.dni())) {
            throw new IllegalArgumentException("Ese cliente ya está registrado.");
        }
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
        if (!clientes.remove(cliente.getDni(), cliente)) {
            throw new IllegalStateException("El cliente ya no está activo.");
        }
        socioVigente(cliente, fechaSistema()).ifPresent(s -> s.darBaja(fechaSistema()));
        cliente.desactivar();
        bajasClientes.add(cliente);
    }

    public void bajaEmpleado(String dni) {
        Empleado empleado = obtenerEmpleado(dni);
        empleados.remove(empleado.getDni());
        empleado.desactivar();
    }

    private Vehiculo buscarVehiculo(String matricula) {
        for (Cliente cliente : clientes.values()) {
            Vehiculo vehiculo = cliente.buscarVehiculo(matricula);
            if (vehiculo != null) {
                return vehiculo;
            }
        }

        return null;
    }

    public Vehiculo registrarVehiculo(String dni, String marca, String modelo, String color, String matricula) {
        Cliente propietario = obtenerCliente(dni);
        String clave = Vehiculo.normalizarMatricula(matricula);
        if (buscarVehiculo(clave) != null || matriculaEnFlota(clave)) {
            throw new IllegalArgumentException("Matrícula ya registrada.");
        }
        return propietario.registrarVehiculo(marca, modelo, color, matricula);
    }

    public Orden_Reparacion crearOrden(String dniEmpleado, String matricula) {
        Empleado empleado = obtenerEmpleado(dniEmpleado);
        Vehiculo vehiculo = buscarVehiculo(Vehiculo.normalizarMatricula(matricula));
        if (vehiculo == null) {
            throw new IllegalArgumentException("No se encontró el vehículo de un cliente activo.");
        }
        LocalDate hoy = fechaSistema();
        boolean socio = socioVigente(vehiculo.getCliente(), hoy).isPresent();
        Orden_Reparacion orden = new Orden_Reparacion(
                siguienteOrden, hoy, empleado, vehiculo, vehiculo.getCliente(), socio, festivos);
        ordenes.put(siguienteOrden++, orden);
        return orden;
    }

    public Orden_Reparacion obtenerOrden(int id) {
        return obtener(ordenes, id, "Orden");
    }

    public Factura generarFactura(int idOrden) {
        Orden_Reparacion orden = obtenerOrden(idOrden);
        if (orden.getFactura() != null) {
            return orden.getFactura();
        }
        Factura factura = orden.generarFactura(siguienteFactura, fechaSistema());
        documentos.put(factura.getClave(), factura);
        siguienteFactura++;
        return factura;
    }

    public void anotarFestivo(LocalDate dia) {
        festivos.add(Objects.requireNonNull(dia));
    }

    private java.util.Optional<Socio> socioVigente(Cliente cliente, LocalDate hoy) {
        return socios.values().stream().filter(s -> s.getCliente() == cliente && s.vigente(hoy)).findFirst();
    }

    public Socio obtenerSocio(int id) {
        return obtener(socios, id, "Socio");
    }

    public List<Socio> listarSocios() {
        return List.copyOf(socios.values());
    }

    synchronized Socio altaSocio(String dni, boolean pago) {
        Cliente cliente = obtenerCliente(dni);
        LocalDate hoy = fechaSistema();
        if (!pago) throw new IllegalStateException("Cuota sin cobrar. Alta cancelada.");
        for (Socio socio : socios.values()) {
            if (socio.getCliente() == cliente) {
                socio.renovar(hoy);
                return socio;
            }
        }
        Socio socio = new Socio(siguienteSocio, cliente, hoy);
        socios.put(siguienteSocio++, socio);
        return socio;
    }

    synchronized void bajaSocio(int id) {
        obtenerSocio(id).darBaja(fechaSistema());
    }

    synchronized Venta abrirVenta(String ticket, String dni, double importe) {
        String numero = DatosPersonales.clave(ticket, "número de ticket");
        Venta venta = new Venta(numero, obtenerCliente(dni), fechaSistema(), importe);
        if (documentos.putIfAbsent(venta.getClave(), venta) != null) {
            throw new IllegalArgumentException("Ese ticket ya existe.");
        }
        return venta;
    }

    public DocumentoCobro documento(String clave) {
        return obtener(documentos, DatosPersonales.clave(clave, "documento"), "Ticket o factura");
    }

    public List<DocumentoCobro> listarDocumentos() { return List.copyOf(documentos.values()); }

    private long validarCanje(int id, String clave, double importe, LocalDate hoy) {
        long centimos = Importes.centimos(importe);
        if (centimos == 0) throw new IllegalArgumentException("El canje debe ser positivo.");
        documento(clave).validarCobro(obtenerSocio(id), centimos, hoy);
        return centimos;
    }

    synchronized double preverDescuento(int id, String clave, double importe) {
        long canje = validarCanje(id, clave, importe, fechaSistema());
        return (Importes.centimos(documento(clave).getBase()) - canje) / 100.0;
    }

    synchronized DocumentoCobro descontar(int id, String clave, double importe) {
        LocalDate hoy = fechaSistema();
        long canje = validarCanje(id, clave, importe, hoy);
        DocumentoCobro d = documento(clave);
        d.cobrar(obtenerSocio(id), canje, hoy);
        return d;
    }

    synchronized DocumentoCobro cobrar(String clave) {
        DocumentoCobro d = documento(clave);
        LocalDate hoy = fechaSistema();
        d.cobrar(socioVigente(d.getCliente(), hoy).orElse(null), 0, hoy);
        return d;
    }

    synchronized double acreditar(int id, String clave, Class<? extends DocumentoCobro> tipo) {
        DocumentoCobro d = documento(clave);
        if (!tipo.isInstance(d)) throw new IllegalArgumentException("Tipo de documento incorrecto.");
        return d.acreditar(obtenerSocio(id), fechaSistema());
    }

    private boolean matriculaEnFlota(String matricula) {
        for (Vehiculo_Cortesia vehiculo : flota.values()) {
            if (vehiculo.getMatricula().equals(matricula)) {
                return true;
            }
        }
        return false;
    }

    public void registrarVehiculoCortesia(Vehiculo_Cortesia vehiculo) {
        String id = vehiculo.getId();
        String matricula = vehiculo.getMatricula();
        if (flota.containsKey(id) || matriculaEnFlota(matricula) || buscarVehiculo(matricula) != null) {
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
        for (LineaDeAlquiler linea : alquiler.getLineas()) {
            Vehiculo_Cortesia vehiculo = linea.getVehiculo();
            if (obtenerVehiculoCortesia(vehiculo.getId()) != vehiculo) {
                throw new IllegalStateException("El vehículo no pertenece a la flota del taller.");
            }
        }
        alquiler.confirmarAlquiler();
        alquileres.put(alquiler.getId(), alquiler);
    }

    public Alquiler obtenerAlquiler(int id) {
        return obtener(alquileres, id, "Alquiler");
    }

    public void registrarPieza(Pieza pieza) {
        String id = DatosPersonales.clave(pieza.getId(), "referencia");
        if (piezas.putIfAbsent(id, pieza) != null) {
            throw new IllegalArgumentException("Referencia de pieza duplicada.");
        }
    }

    public Pieza obtenerPieza(String id) {
        return obtener(piezas, DatosPersonales.clave(id, "referencia"), "Pieza");
    }

    public SolicitudPiezas registrarSolicitud(Empleado empleado, Orden_Reparacion orden, Pieza pieza, int faltante) {
        if (empleado == null || orden == null || pieza == null
                || obtenerOrden(orden.getId()) != orden || obtenerPieza(pieza.getId()) != pieza
                || obtenerEmpleado(empleado.getDni()) != empleado) {
            throw new IllegalArgumentException("La orden, la pieza y el empleado deben pertenecer al taller.");
        }
        SolicitudPiezas solicitud = administrador.registrarSolicitud(
                empleado, orden, pieza, faltante, siguienteSolicitud);
        siguienteSolicitud++;
        return solicitud;
    }

    public List<SolicitudPiezas> listarSolicitudes() {
        return administrador.getListaSolicitudes();
    }

    public List<Cliente> clientesActivos() {
        return List.copyOf(clientes.values());
    }

    public List<Cliente> clientesDeBaja() {
        return List.copyOf(bajasClientes);
    }

    public List<Empleado> empleadosActivos() {
        return List.copyOf(empleados.values());
    }

    public List<Orden_Reparacion> listarOrdenes() {
        return List.copyOf(ordenes.values());
    }

    public List<Alquiler> listarAlquileres() {
        return List.copyOf(alquileres.values());
    }

    public List<Pieza> listarPiezas() {
        return List.copyOf(piezas.values());
    }

    public List<Vehiculo_Cortesia> flotaCortesia() {
        return List.copyOf(flota.values());
    }

    public List<Vehiculo_Cortesia> vehiculosDisponibles() {
        return flota.values().stream().filter(Vehiculo_Cortesia::estaDisponible).toList();
    }

    private static <K, V> V obtener(Map<K, V> registros, K id, String tipo) {
        V registro = registros.get(id);
        if (registro == null) {
            throw new IllegalArgumentException(tipo + " no encontrado: " + id);
        }
        return registro;
    }
}
