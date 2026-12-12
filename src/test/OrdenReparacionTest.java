package test;

import taller.Orden_Reparacion;
import taller.Cliente;
import taller.Empleado;
import taller.Vehiculo;
import taller.DatosPersonales;
import taller.Factura;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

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
        assertThrows(IllegalArgumentException.class,
                () -> new Orden_Reparacion(2, fecha, mecanico, vehiculo, otro));
        assertEquals("asignada", orden.getEstado());
        assertTrue(orden.comprobarAsignacion(mecanico));
        assertSame(vehiculo, orden.getVehiculo());
        assertSame(cliente, orden.getCliente());
    }

    @Test
    void noPermiteOmitirElInicioNiSobrescribirElDiagnostico() {
        assertThrows(IllegalStateException.class,
                () -> orden.finalizarReparacion("Ajuste", "Correcto", BigDecimal.ZERO, fecha));
        assertThrows(IllegalArgumentException.class, () -> orden.iniciarReparacion("  "));
        assertEquals("asignada", orden.getEstado());
        orden.iniciarReparacion("Fallo en el alternador");
        assertThrows(IllegalStateException.class, () -> orden.iniciarReparacion("Nuevo fallo"));
        assertEquals("Fallo en el alternador", orden.getDiagnostico());
    }

    @Test
    void unErrorAlFinalizarNoPublicaDatosParciales() {
        orden.iniciarReparacion("Correa rota");
        assertThrows(IllegalArgumentException.class,
                () -> orden.finalizarReparacion("Sustituir correa", "", BigDecimal.TEN, fecha));
        assertThrows(IllegalArgumentException.class,
                () -> orden.finalizarReparacion("Sustituir correa", "Correcto", new BigDecimal("-0.01"), fecha));
        assertThrows(IllegalArgumentException.class,
                () -> orden.finalizarReparacion("Sustituir correa", "Correcto", BigDecimal.TEN, fecha.minusDays(1)));
        assertEquals("en reparación", orden.getEstado());
        assertEquals("", orden.getIntervencion());
        assertEquals("", orden.getResultado());
        assertNull(orden.getFechaFinalizacion());
        assertEquals(new BigDecimal("0.00"), orden.getCoste());
    }

    @Test
    void facturaPosteriorConservaImporteClienteEIdentificadorOriginal() {
        assertThrows(IllegalStateException.class, () -> orden.generarFactura(8, fecha));
        orden.iniciarReparacion("Batería descargada");
        LocalDate fin = fecha.plusDays(2);
        orden.finalizarReparacion("Sustituir batería", "Arranque correcto", new BigDecimal("80.25"), fin);
        assertEquals("finalizada", orden.getEstado());
        assertEquals(fin, orden.getFechaFinalizacion());
        assertNull(orden.getFactura());
        assertThrows(IllegalArgumentException.class, () -> orden.generarFactura(8, fecha));
        assertNull(orden.getFactura());
        Factura factura = orden.generarFactura(8, fin);
        assertEquals(new BigDecimal("80.25"), factura.getImporte());
        assertSame(orden, factura.getOrden());
        assertEquals(cliente.getDni(), factura.getDniCliente());
        assertEquals(8, factura.getId());
        assertSame(factura, orden.generarFactura(9, fin.plusDays(1)));
        assertEquals(fin, factura.getFecha());
        assertThrows(IllegalStateException.class, orden::cancelar);
    }

    @Test
    void unaOrdenCanceladaConservaSusDatosYNoSeFactura() {
        orden.iniciarReparacion("Fuga de aceite");
        orden.cancelar();
        assertEquals("cancelada", orden.getEstado());
        assertEquals("Fuga de aceite", orden.getDiagnostico());
        assertThrows(IllegalStateException.class, orden::cancelar);
        assertThrows(IllegalStateException.class, () -> orden.generarFactura(5, fecha));
        assertThrows(IllegalStateException.class,
                () -> orden.finalizarReparacion("Ajuste", "Correcto", BigDecimal.ZERO, fecha));
    }

    @Test
    void elAdministradorPuedeCancelarAntesDeEmpezarElTrabajo() {
        orden.cancelar();
        assertEquals("cancelada", orden.getEstado());
        assertThrows(IllegalStateException.class, () -> orden.iniciarReparacion("Fuga"));
    }
}
