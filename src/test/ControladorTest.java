package test;

import taller.Cliente;
import taller.Controlador;
import taller.DatosDemo;
import taller.Taller;
import taller.Vehiculo;
import taller.Orden_Reparacion;
import taller.Empleado;
import taller.SolicitudPiezas;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ControladorTest {
    private static final String NUEVO_DNI = "87654321X";
    private Taller taller;
    private Controlador controlador;

    @BeforeEach
    void abrirTaller() {
        taller = DatosDemo.crearTaller();
        controlador = new Controlador(taller);
    }

    @Test
    void altaCanceladaYDatosInvalidosNoCreanCliente() {
        controlador.IDCliente("Elena", "Ríos", NUEVO_DNI, "600000111", "Calle Sur 3");
        assertFalse(taller.existeCliente(NUEVO_DNI));
        controlador.cancelarGestion();
        assertThrows(IllegalStateException.class, controlador::confirmarAlta);
        assertThrows(IllegalArgumentException.class,
                () -> controlador.IDCliente("Elena", "Ríos", NUEVO_DNI, "abc", "Calle Sur 3"));
        assertThrows(IllegalStateException.class, controlador::confirmarAlta);
        assertEquals(1, controlador.clientesActivos().size());
    }

    @Test
    void elAltaConfirmadaUnaVezPermiteModificarElContactoYRechazaElDuplicado() {
        controlador.IDCliente("Elena", "Ríos", NUEVO_DNI, "600000111", "Calle Sur 3");
        Cliente cliente = controlador.confirmarAlta();
        assertThrows(IllegalStateException.class, controlador::confirmarAlta);
        assertThrows(IllegalArgumentException.class,
                () -> controlador.IDCliente("Otra", "Persona", "87654321x", "600000222", "Calle 2"));
        controlador.modificarCliente(NUEVO_DNI, "Elena", "Ríos", "600000333", "Calle Norte 9");
        assertEquals("Calle Norte 9", cliente.getDireccion());
        assertEquals("600000333", cliente.getTelefono());
    }

    @Test
    void buscarUnDniErroneoInvalidaLaBajaAnterior() {
        controlador.introducirDNI(DatosDemo.DNI_CLIENTE);
        assertThrows(IllegalArgumentException.class, () -> controlador.introducirDNI(NUEVO_DNI));
        assertThrows(IllegalStateException.class, controlador::confirmarBajaCliente);
        assertTrue(taller.existeCliente(DatosDemo.DNI_CLIENTE));
    }

    @Test
    void vinculaVehiculoPorDniYConservaSuOrdenAlDarDeBajaAlCliente() {
        Vehiculo vehiculo = controlador.registrarVehiculo(DatosDemo.DNI_CLIENTE, "Ford", "Focus", "Rojo", "4321-FGH");
        assertEquals("averiado", vehiculo.getEstado());
        assertThrows(IllegalArgumentException.class, () -> controlador.registrarVehiculo(
                DatosDemo.DNI_CLIENTE, "Ford", "Focus", "Rojo", "4321 fgh"));
        Orden_Reparacion orden = controlador.asignarOrden(DatosDemo.DNI_MECANICO, "4321FGH");
        assertSame(vehiculo, orden.getVehiculo());
        Cliente cliente = controlador.introducirDNI(DatosDemo.DNI_CLIENTE);
        controlador.confirmarBajaCliente();
        assertTrue(controlador.clientesActivos().isEmpty());
        assertSame(cliente, taller.obtenerOrden(orden.getId()).getCliente());
        assertThrows(IllegalArgumentException.class, () -> controlador.iniciarAlquiler(cliente.getDni(), 3));
    }

    @Test
    void laBajaDelEmpleadoInvalidaSuSesionYConservaLaOrdenAsignada() {
        Empleado empleado = controlador.altaEmpleado("Pablo", "Durán", NUEVO_DNI, "600000111", "Calle 3");
        controlador.modificarEmpleado(NUEVO_DNI, "Pablo", "Durán", "600000222", "Calle 9");
        assertEquals("600000222", empleado.getTelefono());
        Orden_Reparacion orden = controlador.asignarOrden(NUEVO_DNI, DatosDemo.MATRICULA_CLIENTE);
        controlador.identificarEmpleado(NUEVO_DNI);
        controlador.identificarOrden(orden.getId());
        controlador.bajaEmpleado(NUEVO_DNI);
        assertThrows(IllegalStateException.class, () -> controlador.iniciarReparacion("Fallo de encendido"));
        assertFalse(controlador.empleadosActivos().contains(empleado));
        assertSame(empleado, orden.getEmpleado());
        controlador.cancelarOrden(orden.getId());
        assertEquals("cancelada", orden.getEstado());
    }

    @Test
    void unaOrdenAjenaYElCierreDeSesionBorranLaSeleccion() {
        controlador.altaEmpleado("Pablo", "Durán", NUEVO_DNI, "600000111", "Calle 3");
        Orden_Reparacion propia = controlador.asignarOrden(DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE);
        Orden_Reparacion ajena = controlador.asignarOrden(NUEVO_DNI, DatosDemo.MATRICULA_CLIENTE);
        controlador.identificarEmpleado(DatosDemo.DNI_MECANICO);
        controlador.identificarOrden(propia.getId());
        assertThrows(IllegalStateException.class, () -> controlador.identificarOrden(ajena.getId()));
        assertThrows(IllegalStateException.class, () -> controlador.iniciarReparacion("Diagnóstico"));
        controlador.cerrarSesion();
        assertThrows(IllegalStateException.class, () -> controlador.identificarOrden(propia.getId()));
    }

    @Test
    void alConfirmarSeConsultaElStockActualYSeGuardaSoloElFaltante() {
        Orden_Reparacion orden = controlador.asignarOrden(DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE);
        controlador.identificarEmpleado(DatosDemo.DNI_MECANICO);
        controlador.identificarOrden(orden.getId());
        controlador.iniciarReparacion("Fallo de lubricación");
        assertEquals(2, controlador.solicitarPiezas(orden.getId(), "P-01"));
        controlador.actualizarStock("P-01", 4);
        assertTrue(controlador.introducirNumPiezas(4).isEmpty());
        assertTrue(controlador.listarSolicitudes().isEmpty());
        controlador.solicitarPiezas(orden.getId(), "P-01");
        SolicitudPiezas solicitud = controlador.introducirNumPiezas(7).orElseThrow();
        assertEquals(3, solicitud.getNumPiezas());
        assertSame(solicitud, controlador.listarSolicitudes().get(0));
        assertSame(orden, solicitud.getOrden());
        assertEquals(4, solicitud.getPieza().getCantidad());
        assertThrows(IllegalStateException.class, () -> controlador.introducirNumPiezas(7));
    }

    @Test
    void unaReferenciaInexistenteNoReutilizaLaPiezaAnterior() {
        Orden_Reparacion orden = controlador.asignarOrden(DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE);
        controlador.identificarEmpleado(DatosDemo.DNI_MECANICO);
        controlador.identificarOrden(orden.getId());
        controlador.iniciarReparacion("Revisar filtro");
        controlador.solicitarPiezas(orden.getId(), "P-01");
        assertThrows(IllegalArgumentException.class, () -> controlador.solicitarPiezas(orden.getId(), "P-99"));
        assertThrows(IllegalStateException.class, () -> controlador.introducirNumPiezas(5));
        assertTrue(controlador.listarSolicitudes().isEmpty());
    }

    @Test
    void unaBajaEntreElPresupuestoYLaConfirmacionNoReservaLaFlota() {
        Controlador administrador = new Controlador(taller);
        controlador.iniciarAlquiler(DatosDemo.DNI_CLIENTE, 2);
        assertEquals(new BigDecimal("50.00"), controlador.introducirVehiculo("VC-01"));
        administrador.introducirDNI(DatosDemo.DNI_CLIENTE);
        administrador.confirmarBajaCliente();
        assertThrows(IllegalStateException.class, controlador::confirmarAlquiler);
        assertEquals(2, controlador.vehiculosDisponibles().size());
        assertTrue(controlador.listarAlquileres().isEmpty());
    }
}

