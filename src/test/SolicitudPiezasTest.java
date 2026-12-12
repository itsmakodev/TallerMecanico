package test;

import taller.Orden_Reparacion;
import taller.SolicitudPiezas;
import taller.Administrador;
import taller.Empleado;
import taller.Pieza;
import taller.DatosPersonales;
import taller.Cliente;
import taller.Vehiculo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SolicitudPiezasTest {
    private Administrador administrador;
    private Empleado mecanico;
    private Orden_Reparacion orden;
    private Pieza pieza;

    @BeforeEach
    void prepararTaller() {
        administrador = new Administrador(new DatosPersonales("Ana", "Sol", "11111111H", "600000005", "Calle Feria 2"));
        mecanico = new Empleado(new DatosPersonales("Raúl", "Marín", "00000000T", "600000006", "Calle Feria 3"));
        Cliente cliente = new Cliente(new DatosPersonales("Luz", "Pérez", "12345678Z", "600000004", "Calle Feria 1"));
        Vehiculo vehiculo = cliente.registrarVehiculo("Renault", "Clio", "gris", "1234BCD");
        orden = new Orden_Reparacion(5, LocalDate.of(2026, 12, 12), mecanico, vehiculo, cliente);
        pieza = new Pieza("F01", "Filtro", 2);
    }

    @Test
    void registraUnaSolaVezElFaltanteYPreservaElStock() {
        orden.iniciarReparacion("Filtros obstruidos");
        SolicitudPiezas solicitud = administrador.registrarSolicitud(mecanico, orden, pieza, 3, 25);
        assertEquals(25, solicitud.getId());
        assertEquals(3, solicitud.getNumPiezas());
        assertEquals("pendiente", solicitud.getEstado());
        assertSame(orden, solicitud.getOrden());
        assertSame(pieza, solicitud.getPieza());
        assertSame(mecanico, solicitud.getEmpleado());
        assertEquals(List.of(solicitud), administrador.getListaSolicitudes());
        assertThrows(UnsupportedOperationException.class, () -> administrador.getListaSolicitudes().clear());
        assertThrows(IllegalArgumentException.class,
                () -> administrador.registrarSolicitud(mecanico, orden, pieza, 2, 25));
        assertEquals(List.of(solicitud), administrador.getListaSolicitudes());
        assertEquals(2, pieza.getCantidad());
    }

    @Test
    void rechazaOrdenNoIniciadaOtroEmpleadoYCantidadCero() {
        assertThrows(IllegalStateException.class,
                () -> administrador.registrarSolicitud(mecanico, orden, pieza, 1, 25));
        orden.iniciarReparacion("Revisar filtro");
        Empleado otro = new Empleado(new DatosPersonales("Eva", "Rey", "22222222J", "600000007", "Calle Faro 2"));
        assertThrows(IllegalStateException.class,
                () -> administrador.registrarSolicitud(otro, orden, pieza, 1, 25));
        assertThrows(IllegalArgumentException.class,
                () -> administrador.registrarSolicitud(mecanico, orden, pieza, 0, 25));
        assertTrue(administrador.getListaSolicitudes().isEmpty());
    }

    @Test
    void actualizaElInventarioSinAdmitirStockNegativo() {
        pieza.actualizarStock(0);
        assertThrows(IllegalArgumentException.class, () -> pieza.actualizarStock(-1));
        assertEquals(0, pieza.getCantidad());
        pieza.actualizarStock(4);
        assertEquals(4, pieza.getCantidad());
    }
}
