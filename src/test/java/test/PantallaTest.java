package test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import taller.Controlador;
import taller.DatosDemo;
import taller.EstadoOrden;
import taller.Orden_Reparacion;
import taller.Pantalla;
import taller.Taller;

import static org.junit.jupiter.api.Assertions.*;

class PantallaTest {
    private Taller taller;
    private Controlador controlador;

    @BeforeEach
    void abrirTaller() {
        taller = DatosDemo.crearTaller(Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC));
        controlador = new Controlador(taller);
    }

    private String ejecutar(String... respuestas) {
        String entrada = String.join("\n", respuestas) + "\n";
        ByteArrayOutputStream mensajes = new ByteArrayOutputStream();
        try (PrintStream salida = new PrintStream(mensajes, true, StandardCharsets.UTF_8)) {
            new Pantalla(controlador, new StringReader(entrada), salida).mostrarMenu();
        }
        return mensajes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void administradorYMecanicoCompartenOrdenSolicitudYFactura() {
        String salida = ejecutar(
                "1", "8", "11111111H", "1234BCD", "s", "12", "2", "11111111H", "1", "1",
                "Fuga de aceite", "s", "2", "1", "P-01", "5", "s", "3", "1", "Cambiar junta", "Estanco",
                "120,50", "s", "4", "1", "14", "10", "1", "s", "12", "0");
        assertTrue(salida.contains("Orden asignada. ID 1"));
        assertTrue(salida.contains("Solicitud 1 registrada. Unidades solicitadas: 3"));
        assertTrue(salida.contains("Factura 1"));
        assertEquals("Estanco", taller.obtenerOrden(1).getResultado());
        assertEquals(120.5, taller.obtenerOrden(1).getFactura().getImporte(), 0.000001);
        assertEquals(1, controlador.listarSolicitudes().size());
    }

    @Test
    void gestionaAltasModificacionesVehiculoCancelacionYBajasDesdeElMenu() {
        String dniCliente = "87654321X";
        String dniEmpleado = "33333333P";
        String salida = ejecutar(
                "1", "1", dniCliente, "Elena", "Ríos", "600000111", "Calle Sur", "s", "3", dniCliente,
                "Elena", "Ríos", "600000222", "Calle Norte", "s", "4", dniEmpleado, "Pablo", "Durán",
                "600000333", "Calle Luna", "s", "6", dniEmpleado, "Pablo", "Durán", "600000444",
                "Calle Sol", "s", "7", dniCliente, "Ford", "Focus", "Rojo", "4321FGH", "s", "8",
                dniEmpleado, "4321FGH", "s", "9", "1", "s", "2", dniCliente, "s", "5", dniEmpleado, "s",
                "12", "0");
        Orden_Reparacion orden = taller.obtenerOrden(1);
        assertEquals(EstadoOrden.CANCELADA, orden.getEstado());
        assertEquals("Calle Norte", orden.getCliente().getDireccion());
        assertEquals("600000444", orden.getEmpleado().getTelefono());
        assertFalse(orden.getCliente().isActivo());
        assertFalse(orden.getEmpleado().isActivo());
        assertTrue(salida.contains("Cliente dado de baja."));
        assertTrue(salida.contains("Empleado dado de baja."));
    }

    @Test
    void alquilaDosVehiculosYConfirmaElReintegroEnLaConsola() {
        String salida = ejecutar(
                "1", "13", "1", "12345678Z", "2", "VC-01", "s", "VC-02", "n", "s", "2", "1", "s", "3",
                "12", "0");
        assertTrue(salida.contains("Recibo de alquiler 1"));
        assertTrue(salida.contains("Reintegro por devolución anticipada: 55,00"));
        assertTrue(salida.contains("Resguardo de devolución 1"));
        assertEquals(55.0, taller.obtenerAlquiler(1).getPrecioTotal(), 0.000001);
        assertEquals(2, controlador.vehiculosDisponibles().size());
    }

    @Test
    void rechazarElPagoDescartaElAlquilerYLiberaLaSeleccion() {
        String salida = ejecutar("1", "13", "1", "12345678Z", "2", "VC-01", "n", "n", "3", "12", "0");
        assertTrue(salida.contains("Operación cancelada."));
        assertTrue(controlador.listarAlquileres().isEmpty());
        assertEquals(2, controlador.vehiculosDisponibles().size());
    }

    @Test
    void actualizaStockYMantenimientoYPermiteCorregirLaEntrada() {
        String salida = ejecutar(
                "1", "18", "P-01", "muchas", "8", "quizás", "s", "11", "13", "6", "VC-02", "s", "s", "4",
                "3", "12", "0");
        assertTrue(salida.contains("Introduce un número entero."));
        assertTrue(salida.contains("Responde s o n."));
        assertTrue(salida.contains("Stock: 8"));
        assertTrue(salida.contains("en mantenimiento"));
        assertEquals(8, taller.obtenerPieza("P-01").getCantidad());
        assertEquals(1, controlador.vehiculosDisponibles().size());
    }

    @Test
    void alTerminarLaEntradaAntesDeConfirmarSeDescartaElAlta() {
        String salida = ejecutar("1", "1", "87654321X", "Elena", "Ríos", "600000111", "Calle Sur 3");
        assertTrue(salida.contains("Fin de la entrada."));
        assertFalse(taller.existeCliente("87654321X"));
        assertThrows(IllegalStateException.class, controlador::confirmarAlta);
    }

    @Test
    void corrigeImportesInvalidosYAdmitePunto() {
        String salida = ejecutar(
                "1", "8", "11111111H", "1234BCD", "s", "12", "2", "11111111H", "1", "1",
                "Fuga de aceite", "s", "2", "1", "P-01", "5", "s", "3", "1", "Cambiar junta", "Estanco",
                "NaN", "Infinity", "-1", "3,4.5", "120.50", "s", "4", "1", "14", "10", "1", "s", "12",
                "0");
        assertEquals(4, salida.split("Introduce un importe numérico", -1).length - 1);
        assertTrue(salida.contains("120,50 €"));
        assertEquals(120.50, taller.obtenerOrden(1).getFactura().getImporte(), 0.000001);
    }

    @Test
    void sePuedenCorregirLaLetraYElDniDeBajaSinCrearDuplicados() {
        String salida = ejecutar("1", "1", "87654321A", "Eva", "Rey", "600000111", "Calle 2", "s",
                "87654321x", "Eva", "Rey", "600000111", "Calle 2", "s", "2", "00000000T", "87654321X",
                "s", "15", "16", "17", "12", "0");
        assertTrue(salida.contains("La letra del DNI o NIE es incorrecta."));
        assertTrue(salida.contains("Cliente registrado: 87654321X"));
        assertTrue(salida.contains("Cliente activo no encontrado"));
        assertTrue(salida.contains("Cliente dado de baja."));
        assertFalse(salida.contains("Fin de la entrada."));
        assertEquals(1, taller.clientesDeBaja().size());
        assertEquals(1, controlador.clientesActivos().size());
    }

    @Test
    void corrigeElPropietarioDelPrestamoYElIdDeLaDevolucion() {
        String salida = ejecutar("1", "13", "1", "00000000T", "2", "s", "12345678Z", "2",
                "vc-01", "n", "s", "5", "2", "999", "1", "s", "3", "12", "0");
        assertTrue(salida.contains("Vehículo seleccionado: VC-01"));
        assertTrue(salida.contains("Alquiler no encontrado"));
        assertTrue(salida.contains("Resguardo de devolución 1"));
        assertFalse(salida.contains("Fin de la entrada."));
        assertEquals(2, controlador.vehiculosDisponibles().size());
    }

    @Test
    void noSeCierraUnaOrdenSinDiagnosticoOSinConfirmacion() {
        String salida = ejecutar("1", "8", "11111111H", "1234BCD", "s", "12",
                "2", "11111111H", "3", "1", "1", "1", "", "Fuga", "s",
                "3", "1", "", "Sellado", "Bien", "90", "n", "4", "0");
        assertTrue(salida.contains("Registre el diagnóstico"));
        assertTrue(salida.contains("Falta el campo Intervención"));
        assertFalse(salida.contains("Fin de la entrada."));
        assertEquals(EstadoOrden.EN_REPARACION, taller.obtenerOrden(1).getEstado());
        assertNull(taller.obtenerOrden(1).getFechaFinalizacion());
        assertNull(taller.obtenerOrden(1).getFactura());
    }

    @Test
    void corrigeLaReferenciaYLaCantidadSinSolicitudesParciales() {
        String salida = ejecutar("1", "8", "11111111H", "1234BCD", "s", "12",
                "2", "11111111H", "1", "1", "Frenos", "s",
                "2", "1", "FALTA", "1", "P-02", "0", "-1", "2", "s", "4", "0");
        assertTrue(salida.contains("Stock disponible: 0"));
        assertTrue(salida.contains("Solicitud 1 registrada. Unidades solicitadas: 2"));
        assertEquals(1, controlador.listarSolicitudes().size());
        assertFalse(salida.contains("Fin de la entrada."));
    }

    @Test
    void conTodaLaFlotaEnMantenimientoSeInformaYSeVuelveAlMenu() {
        controlador.cambiarMantenimiento("VC-01", true);
        controlador.cambiarMantenimiento("VC-02", true);
        String salida = ejecutar("1", "13", "1", "3", "12", "0");
        assertTrue(salida.contains("No hay vehículos disponibles."));
        assertFalse(salida.contains("Fin de la entrada."));
        assertTrue(controlador.listarAlquileres().isEmpty());
    }

    @Test
    void elAltaDuplicadaTerminaSinPedirConfirmacionYLaBajaQuedaEnElHistorial() {
        String salida = ejecutar("1", "1", "12345678z", "Ana", "Ruiz", "600000001", "Calle 1",
                "2", "12345678Z", "s", "19", "12", "0");
        assertTrue(salida.contains("ya está registrado"));
        assertFalse(salida.contains("¿Confirmar el alta?"));
        assertTrue(salida.contains("Consultar bajas de clientes"));
        assertTrue(salida.substring(salida.indexOf("Cliente dado de baja.")).contains("12345678Z"));
        assertTrue(controlador.clientesActivos().isEmpty());
        assertEquals(1, controlador.clientesDeBaja().size());
        assertFalse(salida.contains("Fin de la entrada."));
    }
}
