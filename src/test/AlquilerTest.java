package test;

import taller.Alquiler;
import taller.Cliente;
import taller.Vehiculo_Cortesia;
import taller.DatosPersonales;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AlquilerTest {
    private static final LocalDate INICIO = LocalDate.of(2026, 11, 29);
    private final Cliente cliente = new Cliente(new DatosPersonales(
            "Ana", "López", "12345678Z", "600123456", "Calle Sol 1"));
    private final Vehiculo_Cortesia primero = vehiculo("V1", "1111BBB", "10.10");
    private final Vehiculo_Cortesia segundo = vehiculo("V2", "2222BBB", "20.05");

    private Vehiculo_Cortesia vehiculo(String id, String matricula, String tarifa) {
        return new Vehiculo_Cortesia(id, "Seat", "Ibiza", "Blanco", matricula, new BigDecimal(tarifa));
    }

    private Alquiler borrador(int id) {
        return new Alquiler(id, cliente, 3, INICIO);
    }

    @Test
    void incluirUnaLineaNoReservaElVehiculoNiPermiteDuplicados() {
        Alquiler alquiler = borrador(1);
        assertThrows(IllegalStateException.class, alquiler::confirmarAlquiler);
        alquiler.añadirVehiculo(primero);
        assertEquals(new BigDecimal("30.30"), alquiler.getPrecioTotal());
        assertEquals(1, alquiler.getLineas().get(0).getCantidad());
        assertTrue(primero.estaDisponible());
        assertThrows(IllegalArgumentException.class, () -> alquiler.añadirVehiculo(primero));
        assertEquals(1, alquiler.getLineas().size());
        assertThrows(UnsupportedOperationException.class, () -> alquiler.getLineas().clear());
    }

    @ParameterizedTest(name = "devolución a los {0} días: ajuste {1}, importe final {2}")
    @CsvSource({"3, 0.00, 90.45", "5, 120.60, 211.05", "1, -30.15, 60.30",
            "2, -15.08, 75.37", "0, -45.23, 45.22"})
    void liquidaTodasLasLineasConLaTarifaContratada(int dias, String ajuste, String total) {
        Alquiler alquiler = borrador(1);
        alquiler.añadirVehiculo(primero);
        alquiler.añadirVehiculo(segundo);
        segundo.setPrecioDias(new BigDecimal("99.00"));
        alquiler.confirmarAlquiler();
        assertEquals("alquilado", primero.getEstado());
        assertEquals("alquilado", segundo.getEstado());
        assertEquals("activo", alquiler.getEstado());
        String recibo = alquiler.generarRecibo();
        assertTrue(recibo.contains("90.45"));
        LocalDate devolucion = INICIO.plusDays(dias);
        assertEquals(new BigDecimal(ajuste), alquiler.calcularAjuste(devolucion));
        assertNull(alquiler.getFechaDevolucion());
        assertEquals(new BigDecimal("90.45"), alquiler.getPrecioTotal());

        alquiler.registrarDevolucion(devolucion);

        assertEquals("completado", alquiler.getEstado());
        assertEquals(devolucion, alquiler.getFechaDevolucion());
        assertEquals(new BigDecimal(total), alquiler.getPrecioTotal());
        assertEquals(new BigDecimal(ajuste), alquiler.getAjusteDevolucion());
        assertTrue(alquiler.generarResguardo().contains(total));
        assertEquals(recibo, alquiler.generarRecibo());
        assertTrue(primero.estaDisponible());
        assertTrue(segundo.estaDisponible());
        assertEquals(2, alquiler.getLineas().size());
        assertEquals(new BigDecimal("20.05"), alquiler.getLineas().get(1).getTarifaDiaria());
        assertThrows(IllegalStateException.class, () -> alquiler.registrarDevolucion(devolucion));
    }

    @Test
    void unaDevolucionAnteriorAlInicioDejaElAlquilerYLaFlotaIntactos() {
        Alquiler alquiler = borrador(1);
        alquiler.añadirVehiculo(primero);
        alquiler.confirmarAlquiler();
        assertThrows(IllegalArgumentException.class, () -> alquiler.registrarDevolucion(INICIO.minusDays(1)));
        assertEquals("activo", alquiler.getEstado());
        assertEquals("alquilado", primero.getEstado());
        assertNull(alquiler.getFechaDevolucion());
        assertThrows(IllegalStateException.class, alquiler::generarResguardo);
    }

    @Test
    void unVehiculoQueDejaDeEstarDisponibleImpideConfirmarTodasLasLineas() {
        Alquiler alquiler = borrador(1);
        alquiler.añadirVehiculo(primero);
        alquiler.añadirVehiculo(segundo);
        segundo.cambiarMantenimiento(true);
        assertThrows(IllegalStateException.class, alquiler::confirmarAlquiler);
        assertTrue(primero.estaDisponible());
        assertEquals("borrador", alquiler.getEstado());
        segundo.cambiarMantenimiento(false);
        alquiler.confirmarAlquiler();
        assertThrows(IllegalStateException.class, () -> primero.cambiarMantenimiento(true));
        assertThrows(IllegalStateException.class, () -> alquiler.añadirVehiculo(primero));
    }

    @Test
    void dosBorradoresEnCompetenciaSoloConfirmanUnaVezElMismoVehiculo() throws Exception {
        Alquiler a = borrador(1);
        Alquiler b = borrador(2);
        a.añadirVehiculo(primero);
        b.añadirVehiculo(primero);
        CountDownLatch comienzo = new CountDownLatch(1);
        ExecutorService equipo = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> resultadoA = equipo.submit(intentarConfirmar(a, comienzo));
            Future<Boolean> resultadoB = equipo.submit(intentarConfirmar(b, comienzo));
            comienzo.countDown();
            assertNotEquals(resultadoA.get(5, TimeUnit.SECONDS), resultadoB.get(5, TimeUnit.SECONDS));
            assertEquals(1, List.of(a, b).stream().filter(x -> x.getEstado().equals("activo")).count());
            assertEquals("alquilado", primero.getEstado());
        } finally {
            equipo.shutdownNow();
        }
    }

    private Callable<Boolean> intentarConfirmar(Alquiler alquiler, CountDownLatch comienzo) {
        return () -> {
            comienzo.await();
            try {
                alquiler.confirmarAlquiler();
                return true;
            } catch (IllegalStateException ex) {
                return false;
            }
        };
    }
}
