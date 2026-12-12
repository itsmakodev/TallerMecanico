package test;

import taller.Taller;
import taller.Controlador;
import taller.DatosDemo;
import taller.Pantalla;
import taller.Orden_Reparacion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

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
                "1", "8", DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE, "s", "12",
                "2", DatosDemo.DNI_MECANICO, "1", "1", "Fuga de aceite", "s",
                "2", "1", "P-01", "5", "s",
                "3", "1", "Cambiar junta", "Estanco", "120,50", "s", "4",
                "1", "14", "10", "1", "s", "12", "0");
        assertTrue(salida.contains("Orden asignada. ID 1"));
        assertTrue(salida.contains("Solicitud 1 registrada. Unidades solicitadas: 3"));
        assertTrue(salida.contains("Factura 1"));
        assertEquals("Estanco", taller.obtenerOrden(1).getResultado());
        assertEquals(new BigDecimal("120.50"), taller.obtenerOrden(1).getFactura().getImporte());
        assertEquals(1, controlador.listarSolicitudes().size());
    }

    @Test
    void gestionaAltasModificacionesVehiculoCancelacionYBajasDesdeElMenu() {
        String dniCliente = "87654321X";
        String dniEmpleado = "33333333P";
        String salida = ejecutar("1",
                "1", dniCliente, "Elena", "Ríos", "600000111", "Calle Sur", "s",
                "3", dniCliente, "Elena", "Ríos", "600000222", "Calle Norte", "s",
                "4", dniEmpleado, "Pablo", "Durán", "600000333", "Calle Luna", "s",
                "6", dniEmpleado, "Pablo", "Durán", "600000444", "Calle Sol", "s",
                "7", dniCliente, "Ford", "Focus", "Rojo", "4321FGH", "s",
                "8", dniEmpleado, "4321FGH", "s", "9", "1", "s",
                "2", dniCliente, "s", "5", dniEmpleado, "s", "12", "0");
        Orden_Reparacion orden = taller.obtenerOrden(1);
        assertEquals("cancelada", orden.getEstado());
        assertEquals("Calle Norte", orden.getCliente().getDireccion());
        assertEquals("600000444", orden.getEmpleado().getTelefono());
        assertFalse(orden.getCliente().isActivo());
        assertFalse(orden.getEmpleado().isActivo());
        assertTrue(salida.contains("Cliente dado de baja."));
        assertTrue(salida.contains("Empleado dado de baja."));
    }

    @Test
    void alquilaDosVehiculosYConfirmaElReintegroEnLaConsola() {
        String salida = ejecutar("1", "13", "1", DatosDemo.DNI_CLIENTE, "2", "VC-01", "s", "VC-02", "n", "s",
                "2", "1", "s", "3", "12", "0");
        assertTrue(salida.contains("Recibo de alquiler 1"));
        assertTrue(salida.contains("Reintegro por devolución anticipada: 55,00"));
        assertTrue(salida.contains("Resguardo de devolución 1"));
        assertEquals(new BigDecimal("55.00"), taller.obtenerAlquiler(1).getPrecioTotal());
        assertEquals(2, controlador.vehiculosDisponibles().size());
    }

    @Test
    void rechazarElPagoDescartaElAlquilerYLiberaLaSeleccion() {
        String salida = ejecutar("1", "13", "1", DatosDemo.DNI_CLIENTE, "2", "VC-01", "n", "n", "3", "12", "0");
        assertTrue(salida.contains("Operación cancelada."));
        assertTrue(controlador.listarAlquileres().isEmpty());
        assertEquals(2, controlador.vehiculosDisponibles().size());
    }

    @Test
    void actualizaStockYMantenimientoYPermiteCorregirLaEntrada() {
        String salida = ejecutar("1", "18", "P-01", "muchas", "8", "quizás", "s", "11",
                "13", "6", "VC-02", "s", "s", "4", "3", "12", "0");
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
}

