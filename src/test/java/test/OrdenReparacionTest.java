package test;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import taller.Cliente;
import taller.DatosPersonales;
import taller.Empleado;
import taller.EstadoOrden;
import taller.Factura;
import taller.Orden_Reparacion;
import taller.Vehiculo;

import static org.junit.jupiter.api.Assertions.*;

class OrdenReparacionTest {
    private final LocalDate fecha = LocalDate.of(2026, 12, 12);
    private Cliente cliente;
    private Empleado mecanico;
    private Vehiculo vehiculo;
    private Orden_Reparacion orden;

    @BeforeEach
    void asignarOrden() {
        cliente = new Cliente(new DatosPersonales("Elena", "Ríos", "12345678Z", "600000001", "Calle Sur 6"));
        mecanico = new Empleado(new DatosPersonales("Pablo", "Vera", "00000000T", "600000002", "Calle Norte 2"));
        vehiculo = cliente.registrarVehiculo("Seat", "León", "gris", "1234BCD");
        orden = new Orden_Reparacion(1, fecha, mecanico, vehiculo, cliente);
    }

    @Test
    void requiereQueElClienteSeaElPropietarioDelVehiculo() {
        Cliente otro = new Cliente(new DatosPersonales("María", "Gil", "11111111H", "600000003", "Calle Sol 2"));
        assertThrows(IllegalArgumentException.class, () -> new Orden_Reparacion(2, fecha, mecanico, vehiculo, otro));
        assertEquals(EstadoOrden.ASIGNADA, orden.getEstado());
        assertTrue(orden.comprobarAsignacion(mecanico));
        assertSame(vehiculo, orden.getVehiculo());
        assertSame(cliente, orden.getCliente());
    }

    @Test
    void noPermiteOmitirElInicioNiSobrescribirElDiagnostico() {
        assertThrows(IllegalStateException.class, () -> orden.finalizarReparacion("Ajuste", "Correcto", 0.0, fecha));
        assertThrows(IllegalArgumentException.class, () -> orden.iniciarReparacion("  "));
        assertEquals(EstadoOrden.ASIGNADA, orden.getEstado());
        orden.iniciarReparacion("Fallo en el alternador");
        assertThrows(IllegalStateException.class, () -> orden.iniciarReparacion("Nuevo fallo"));
        assertEquals("Fallo en el alternador", orden.getDiagnostico());
    }

    @Test
    void unErrorAlFinalizarNoPublicaDatosParciales() {
        orden.iniciarReparacion("Correa rota");
        assertThrows(IllegalArgumentException.class, () ->
                orden.finalizarReparacion("Sustituir correa", "", 10.0, fecha));
        assertThrows(IllegalArgumentException.class, () ->
                orden.finalizarReparacion("Sustituir correa", "Correcto", -0.01, fecha));
        assertThrows(IllegalArgumentException.class, () ->
                orden.finalizarReparacion("Sustituir correa", "Correcto", 10.0, fecha.minusDays(1L)));
        assertEquals(EstadoOrden.EN_REPARACION, orden.getEstado());
        assertEquals("", orden.getIntervencion());
        assertEquals("", orden.getResultado());
        assertNull(orden.getFechaFinalizacion());
        assertEquals(0.0, orden.getCoste(), 0.000001);
    }

    @Test
    void facturaPosteriorConservaImporteClienteEIdentificadorOriginal() {
        assertThrows(IllegalStateException.class, () -> orden.generarFactura(8, fecha));
        orden.iniciarReparacion("Batería descargada");
        LocalDate fin = fecha.plusDays(2L);
        orden.finalizarReparacion("Sustituir batería", "Arranque correcto", 80.25, fin);
        assertEquals(EstadoOrden.FINALIZADA, orden.getEstado());
        assertEquals(fin, orden.getFechaFinalizacion());
        assertNull(orden.getFactura());
        assertThrows(IllegalArgumentException.class, () -> orden.generarFactura(8, fecha));
        assertNull(orden.getFactura());
        Factura factura = orden.generarFactura(8, fin);
        assertEquals(80.25, factura.getImporte(), 0.000001);
        assertSame(orden, factura.getOrden());
        assertEquals(cliente.getDni(), factura.getDniCliente());
        assertEquals(8, factura.getId());
        assertSame(factura, orden.generarFactura(9, fin.plusDays(1L)));
        assertEquals(fin, factura.getFecha());
        assertThrows(IllegalStateException.class, orden::cancelar);
    }

    @Test
    void unaOrdenCanceladaConservaSusDatosYNoSeFactura() {
        orden.iniciarReparacion("Fuga de aceite");
        orden.cancelar();
        assertEquals(EstadoOrden.CANCELADA, orden.getEstado());
        assertEquals("Fuga de aceite", orden.getDiagnostico());
        assertThrows(IllegalStateException.class, orden::cancelar);
        assertThrows(IllegalStateException.class, () -> orden.generarFactura(5, fecha));
        assertThrows(IllegalStateException.class, () -> orden.finalizarReparacion("Ajuste", "Correcto", 0.0, fecha));
    }

    @Test
    void elAdministradorPuedeCancelarAntesDeEmpezarElTrabajo() {
        orden.cancelar();
        assertEquals(EstadoOrden.CANCELADA, orden.getEstado());
        assertThrows(IllegalStateException.class, () -> orden.iniciarReparacion("Fuga"));
    }
}
