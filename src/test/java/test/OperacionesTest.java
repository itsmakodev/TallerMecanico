package test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import taller.Alquiler;
import taller.Cliente;
import taller.Controlador;
import taller.DatosDemo;
import taller.DatosPersonales;
import taller.EstadoAlquiler;
import taller.EstadoOrden;
import taller.EstadoVehiculoCortesia;
import taller.Factura;
import taller.Orden_Reparacion;
import taller.SolicitudPiezas;
import taller.Taller;
import taller.Vehiculo_Cortesia;

import static org.junit.jupiter.api.Assertions.*;

class OperacionesTest {
    private final Taller taller = DatosDemo.crearTaller();
    private final Controlador controlador = new Controlador(taller);
    private final Vehiculo_Cortesia coche = taller.obtenerVehiculoCortesia("VC-01");

    private Orden_Reparacion comenzarOrden() {
        Orden_Reparacion orden = controlador.asignarOrden(DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE);
        controlador.identificarEmpleado(DatosDemo.DNI_MECANICO);
        controlador.identificarOrden(orden.getId());
        controlador.iniciarReparacion("Desgaste de frenos");
        return orden;
    }

    @Test
    void sinExistenciasSePidenTodasLasUnidadesSinModificarElInventario() {
        Orden_Reparacion orden = comenzarOrden();
        assertEquals(0, controlador.solicitarPiezas(orden.getId(), "p-02"));
        SolicitudPiezas solicitud = controlador.introducirNumPiezas(4).orElseThrow();
        assertSame(orden, solicitud.getOrden());
        assertSame(orden.getEmpleado(), solicitud.getEmpleado());
        assertSame(taller.obtenerPieza("P-02"), solicitud.getPieza());
        assertEquals(4, solicitud.getNumPiezas());
        assertEquals(0, solicitud.getPieza().getCantidad());
        assertSame(solicitud, controlador.listarSolicitudes().get(0));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void unaCantidadInvalidaNoCreaSolicitudNiConsumeIdentificador(int unidades) {
        Orden_Reparacion orden = comenzarOrden();
        controlador.solicitarPiezas(orden.getId(), "P-01");
        assertThrows(IllegalArgumentException.class, () -> controlador.introducirNumPiezas(unidades));
        assertTrue(taller.listarSolicitudes().isEmpty());
        assertEquals(2, taller.obtenerPieza("P-01").getCantidad());
        assertEquals(1, controlador.introducirNumPiezas(3).orElseThrow().getId());
    }

    @Test
    void cancelarEntreLaConsultaYLaPeticionImpideSolicitar() {
        Orden_Reparacion orden = comenzarOrden();
        controlador.solicitarPiezas(orden.getId(), "P-01");
        controlador.cancelarOrden(orden.getId());
        assertThrows(IllegalStateException.class, () -> controlador.introducirNumPiezas(5));
        assertTrue(taller.listarSolicitudes().isEmpty());
        assertEquals(EstadoOrden.CANCELADA, orden.getEstado());
    }

    @Test
    void unaOrdenAjenaNoSePuedeFinalizarNiUsarParaPedirPiezas() {
        Orden_Reparacion orden = comenzarOrden();
        controlador.altaEmpleado("Otro", "Mecánico", "87654321X", "600000001", "Calle 1");
        controlador.identificarEmpleado("87654321X");
        assertThrows(IllegalStateException.class, () -> controlador.identificarOrden(orden.getId()));
        assertThrows(IllegalStateException.class, () -> controlador.finalizarReparacion("Frenos", "Bien", 10));
        assertThrows(IllegalStateException.class, () -> controlador.solicitarPiezas(orden.getId(), "P-02"));
        assertTrue(taller.listarSolicitudes().isEmpty());
        assertEquals(EstadoOrden.EN_REPARACION, orden.getEstado());
    }

    @Test
    void niLaOrdenNiElAdministradorAdmitenOperacionesDelMecanicoDeBaja() {
        Orden_Reparacion orden = comenzarOrden();
        controlador.bajaEmpleado(DatosDemo.DNI_MECANICO);
        assertThrows(IllegalStateException.class,
                () -> orden.finalizarReparacion("Ajuste", "Listo", 1, taller.fechaSistema()));
        assertThrows(IllegalStateException.class, () -> controlador.solicitarPiezas(orden.getId(), "P-01"));
        assertNull(orden.getFechaFinalizacion());
        assertEquals(EstadoOrden.EN_REPARACION, orden.getEstado());
    }

    @Test
    void siFallaLaAsignacionNoSeGuardaOrdenNiSeConsumeUnId() {
        assertThrows(IllegalArgumentException.class, () -> controlador.asignarOrden("87654321X", "1234BCD"));
        assertThrows(IllegalArgumentException.class, () -> controlador.asignarOrden("11111111H", "0000BBB"));
        assertTrue(taller.listarOrdenes().isEmpty());
        assertEquals(1, controlador.asignarOrden("11111111H", "1234-bcd").getId());
    }

    @Test
    void laFacturaSeConservaAunqueSeModifiquenLosDatosYSeRepitaLaEmision() {
        Orden_Reparacion orden = comenzarOrden();
        assertThrows(IllegalStateException.class, () -> controlador.generarFactura(orden.getId()));
        controlador.finalizarReparacion("Montaje", "Correcto", 89.995);
        Factura factura = controlador.generarFactura(orden.getId());
        controlador.modificarCliente("12345678Z", "Luisa", "Gil", "600123456", "Calle 5");
        assertSame(factura, controlador.generarFactura(orden.getId()));
        assertEquals(1, factura.getId());
        assertEquals("Ana", factura.getNombreCliente());
        assertEquals(90.0, factura.getImporte(), 0.000001);
        Orden_Reparacion otra = comenzarOrden();
        controlador.finalizarReparacion("Ajuste", "Listo", 0);
        assertEquals(2, controlador.generarFactura(otra.getId()).getId());
    }

    @Test
    void laBajaSeConservaInclusoSiNoHayOrdenesYSeVuelveADarDeAlta() {
        Cliente anterior = controlador.introducirDNI(DatosDemo.DNI_CLIENTE);
        controlador.confirmarBajaCliente();
        assertFalse(anterior.isActivo());
        assertSame(anterior, taller.clientesDeBaja().get(0));
        assertThrows(UnsupportedOperationException.class, () -> taller.clientesDeBaja().clear());
        assertThrows(IllegalArgumentException.class, () ->
                controlador.registrarVehiculo(anterior.getDni(), "Ford", "Focus", "Rojo", "0000BBX"));
        assertThrows(IllegalStateException.class, () -> new Alquiler(1, anterior, 1, LocalDate.now()));
        Cliente nuevo = taller.crearCliente(new DatosPersonales("Ana", "Ruiz", anterior.getDni(),
                "600000003", "Calle Sol"));
        assertNotSame(anterior, nuevo);
        assertEquals(1, anterior.getVehiculos().size());
        assertTrue(nuevo.getVehiculos().isEmpty());
    }

    @Test
    void sePuedeDevolverTrasLaBajaSinPerderElReciboDelClienteOriginal() {
        Alquiler alquiler = controlador.iniciarAlquiler(DatosDemo.DNI_CLIENTE, 2);
        controlador.introducirVehiculo("VC-01");
        String recibo = controlador.confirmarAlquiler();
        Cliente cliente = controlador.introducirDNI(DatosDemo.DNI_CLIENTE);
        controlador.confirmarBajaCliente();
        controlador.introducirIDAlquiler(alquiler.getId());
        controlador.confirmarDevolucion();
        assertEquals(recibo, alquiler.generarRecibo());
        assertSame(cliente, alquiler.getCliente());
        assertEquals(EstadoAlquiler.COMPLETADO, alquiler.getEstado());
        assertTrue(coche.estaDisponible());
        assertThrows(IllegalStateException.class, () -> controlador.introducirIDAlquiler(alquiler.getId()));
        assertThrows(IllegalStateException.class, controlador::confirmarDevolucion);
    }

    @Test
    void unaFlotaAjenaNoPuedeReservarseConElMismoId() {
        Alquiler alquiler = controlador.iniciarAlquiler(DatosDemo.DNI_CLIENTE, 3);
        Vehiculo_Cortesia otro = DatosDemo.crearTaller().obtenerVehiculoCortesia("VC-01");
        alquiler.añadirVehiculo(otro);
        assertThrows(IllegalStateException.class, controlador::confirmarAlquiler);
        assertTrue(taller.listarAlquileres().isEmpty());
        assertTrue(coche.estaDisponible());
        assertTrue(otro.estaDisponible());
    }

    @Test
    void elMantenimientoImpideAlquilarYNoSePuedeFinalizarDosVeces() {
        coche.entrarEnMantenimiento();
        Alquiler alquiler = controlador.iniciarAlquiler(DatosDemo.DNI_CLIENTE, 2);
        assertThrows(IllegalStateException.class, () -> controlador.introducirVehiculo("VC-01"));
        assertThrows(IllegalStateException.class, coche::entrarEnMantenimiento);
        assertEquals(EstadoVehiculoCortesia.EN_MANTENIMIENTO, coche.getEstado());
        assertTrue(alquiler.getLineas().isEmpty());
        coche.terminarMantenimiento();
        assertThrows(IllegalStateException.class, coche::terminarMantenimiento);
        assertTrue(coche.estaDisponible());
    }

    @Test
    void unaLiquidacionQueCambiaDeDiaRequiereNuevaConfirmacion() {
        RelojPrueba reloj = new RelojPrueba();
        Controlador sesion = new Controlador(DatosDemo.crearTaller(reloj));
        Alquiler alquiler = sesion.iniciarAlquiler(DatosDemo.DNI_CLIENTE, 1);
        sesion.introducirVehiculo("VC-01");
        sesion.confirmarAlquiler();
        assertEquals(-12.50, sesion.introducirIDAlquiler(alquiler.getId()), 0.000001);
        reloj.avanzarDia();
        assertThrows(IllegalStateException.class, sesion::confirmarDevolucion);
        assertEquals(EstadoAlquiler.ACTIVO, alquiler.getEstado());
        assertEquals(1, sesion.vehiculosDisponibles().size());
        assertEquals(0, sesion.introducirIDAlquiler(alquiler.getId()), 0.000001);
        sesion.confirmarDevolucion();
        assertEquals(25, alquiler.getPrecioTotal(), 0.000001);
    }

    private static class RelojPrueba extends Clock {
        private Instant ahora = Instant.parse("2026-12-10T12:00:00Z");

        void avanzarDia() {
            ahora = ahora.plusSeconds(86400);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return Clock.fixed(ahora, zona);
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }
}

