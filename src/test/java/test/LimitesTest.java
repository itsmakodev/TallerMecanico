package test;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import taller.Alquiler;
import taller.Cliente;
import taller.DatosDemo;
import taller.EstadoAlquiler;
import taller.EstadoOrden;
import taller.Orden_Reparacion;
import taller.Taller;
import taller.Vehiculo_Cortesia;

import static org.junit.jupiter.api.Assertions.*;

class LimitesTest {
    private final Taller taller = DatosDemo.crearTaller();
    private final Vehiculo_Cortesia coche = taller.obtenerVehiculoCortesia("VC-01");

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.MAX_VALUE})
    void rechazaImportesSinCambiarLaTarifaNiCerrarLaOrden(double valor) {
        assertThrows(IllegalArgumentException.class, () -> coche.setPrecioDias(valor));
        assertEquals(25.0, coche.getPrecioDias(), 0.000001);
        Orden_Reparacion orden = taller.crearOrden("11111111H", "1234BCD");
        orden.iniciarReparacion("Fuga");
        assertThrows(IllegalArgumentException.class, () ->
                orden.finalizarReparacion("Sellado", "Bien", valor, taller.fechaSistema()));
        assertEquals(EstadoOrden.EN_REPARACION, orden.getEstado());
        assertEquals("", orden.getResultado());
    }

    @Test
    void tarifaCeroYDevolucionEnPlazo() {
        coche.setPrecioDias(0);
        Alquiler alquiler = taller.crearAlquiler("12345678Z", 1);
        alquiler.añadirVehiculo(coche);
        alquiler.confirmarAlquiler();
        alquiler.registrarDevolucion(alquiler.getFechaPrevista());
        assertEquals(0.0, alquiler.getPrecioTotal(), 0.000001);
        assertTrue(alquiler.generarResguardo().contains("Total: 0,00 €"));
        assertTrue(coche.estaDisponible());
    }

    @Test
    void rechazaDuracionNulaYDesbordamientoDelCalendario() {
        Cliente cliente = taller.obtenerCliente("12345678Z");
        assertThrows(IllegalArgumentException.class, () -> new Alquiler(1, cliente, 1, LocalDate.MAX));
        assertThrows(IllegalArgumentException.class, () -> taller.crearAlquiler("12345678Z", 0));
    }

    @Test
    void matriculaUnicaEntreFlotaYClientes() {
        assertThrows(IllegalArgumentException.class, () ->
                taller.registrarVehiculo("12345678Z", "Seat", "Ibiza", "Azul", "2345CDF"));
        assertThrows(IllegalArgumentException.class, () -> taller.registrarVehiculoCortesia(
                new Vehiculo_Cortesia("X", "Seat", "Ibiza", "Azul", "1234BCD", 1)));
    }

    @Test
    void redondeaCentimosEnLaTarifa() {
        coche.setPrecioDias(1.005);
        assertEquals(1.01, coche.getPrecioDias(), 0.000001);
    }

    @ParameterizedTest
    @CsvSource({"0.0049,0.00", "0.005,0.01", "1.0049999999999997,1.00", "2.675,2.68",
            "19.995,20.00", "100.010,100.01", "9.999,10.00"})
    void redondeaAlCentimoMasProximoYLosEmpatesHaciaArriba(double entrada, double previsto) {
        coche.setPrecioDias(entrada);
        assertEquals(previsto, coche.getPrecioDias(), 0.000001);
    }

    @Test
    void elDescuentoSeRedondeaUnaVezParaTodaLaFlota() {
        Vehiculo_Cortesia segundo = taller.obtenerVehiculoCortesia("VC-02");
        coche.setPrecioDias(0.01);
        segundo.setPrecioDias(0.01);
        Alquiler alquiler = taller.crearAlquiler(DatosDemo.DNI_CLIENTE, 1);
        alquiler.añadirVehiculo(coche);
        alquiler.añadirVehiculo(segundo);
        alquiler.confirmarAlquiler();
        alquiler.registrarDevolucion(alquiler.getFechaInicio());
        assertEquals(-0.01, alquiler.getAjusteDevolucion(), 0.000001);
        assertEquals(0.01, alquiler.getPrecioTotal(), 0.000001);
    }

    @Test
    void elReintegroDeMedioCentimoSeRedondeaEnFavorDelCliente() {
        coche.setPrecioDias(2.01);
        Alquiler alquiler = taller.crearAlquiler(DatosDemo.DNI_CLIENTE, 1);
        alquiler.añadirVehiculo(coche);
        alquiler.confirmarAlquiler();
        alquiler.registrarDevolucion(alquiler.getFechaInicio());
        assertEquals(-1.01, alquiler.getAjusteDevolucion(), 0.000001);
        assertEquals(1.00, alquiler.getPrecioTotal(), 0.000001);
    }

    @Test
    void unTotalFueraDeRangoNoAgregaLaLineaAlBorrador() {
        Alquiler alquiler = taller.crearAlquiler(DatosDemo.DNI_CLIENTE, 3);
        alquiler.añadirVehiculo(coche);
        Vehiculo_Cortesia segundo = taller.obtenerVehiculoCortesia("VC-02");
        segundo.setPrecioDias(20_000_000_000_000.0);
        assertThrows(IllegalArgumentException.class, () -> alquiler.añadirVehiculo(segundo));
        assertEquals(1, alquiler.getLineas().size());
        assertEquals(75.0, alquiler.getPrecioTotal(), 0.000001);
        assertTrue(segundo.estaDisponible());
    }

    @Test
    void siElTotalFinalEsInvalidoSeConservaElPrestamo() {
        coche.setPrecioDias(12_000_000_000_000.0);
        Alquiler alquiler = taller.crearAlquiler(DatosDemo.DNI_CLIENTE, 1);
        alquiler.añadirVehiculo(coche);
        alquiler.confirmarAlquiler();
        LocalDate tarde = alquiler.getFechaPrevista().plusDays(1);
        assertThrows(IllegalArgumentException.class, () -> alquiler.registrarDevolucion(tarde));
        assertEquals(EstadoAlquiler.ACTIVO, alquiler.getEstado());
        assertNull(alquiler.getFechaDevolucion());
        assertEquals(0, alquiler.getAjusteDevolucion(), 0.000001);
        assertFalse(coche.estaDisponible());
    }
}
