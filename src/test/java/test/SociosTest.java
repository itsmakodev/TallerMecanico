package test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import taller.*;
import java.io.*;
import java.nio.file.Path;
import java.time.*;

class SociosTest {
    static final String DNI = DatosDemo.DNI_CLIENTE;
    static final String OTRO = "87654321X";
    static class Reloj extends Clock {
        LocalDate dia = LocalDate.of(2026, 12, 14);
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zona) { return Clock.fixed(instant(), zona); }
        public Instant instant() { return dia.atStartOfDay(getZone()).toInstant(); }
    }
    final Reloj reloj = new Reloj();
    final Taller t = DatosDemo.crearTaller(reloj);
    final Controlador c = new Controlador(t);

    @BeforeEach void segundoCliente() {
        c.IDCliente("Elena", "Ríos", OTRO, "600000111", "Calle Sur");
        c.confirmarAlta();
    }
    Socio alta() { return c.altaSocio(DNI, true); }
    Orden_Reparacion asignar() {
        return c.asignarOrden(DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE);
    }
    Factura terminar(Orden_Reparacion o, LocalDate fecha, double coste) {
        reloj.dia = fecha;
        c.identificarEmpleado(DatosDemo.DNI_MECANICO);
        c.identificarOrden(o.getId());
        c.iniciarReparacion("Ruido en rueda");
        c.finalizarReparacion("Ajuste", "Correcto", coste);
        c.cerrarSesion();
        return c.generarFactura(o.getId());
    }
    void acumular(double valor) {
        c.abrirVenta("A", DNI, valor);
        c.cobrar("V-A");
        c.registrarVenta(1, "V-A");
    }

    @Test void idSoloTrasCobroYBajaSinReciclar() {
        assertThrows(IllegalStateException.class, () -> c.altaSocio(DNI, false));
        assertThrows(IllegalArgumentException.class, () -> c.altaSocio("abc", true));
        assertEquals(1, alta().getId());
        assertThrows(IllegalStateException.class, this::alta);
        c.bajaSocio(1);
        assertThrows(IllegalStateException.class, () -> c.bajaSocio(1));
        assertEquals(2, c.altaSocio(OTRO, true).getId());
        assertTrue(c.consultarCliente(DNI).isActivo());
        assertEquals(1, alta().getId());
    }
    @Test void vencimientoYRenovacion() {
        Socio s = alta();
        acumular(100);
        reloj.dia = reloj.dia.plusYears(1);
        assertFalse(c.vigente(1));
        assertEquals(7, asignar().getPlazo().dias());
        c.abrirVenta("B", DNI, 100);
        assertThrows(IllegalStateException.class, () -> c.descontar(1,"V-B",1));
        assertSame(s,alta());
        assertEquals(15, s.getSaldo());
        assertEquals(80,s.getCuotas().stream().mapToDouble(Socio.Cuota::importe).sum());
    }
    @Test void bajaClienteBloqueaCuenta() {
        alta();
        c.introducirDNI(DNI);
        c.confirmarBajaCliente();
        assertFalse(c.vigente(1));
        assertThrows(IllegalArgumentException.class, this::alta);
    }
    @Test void juevesLimiteViernesCompensaVeinte() {
        alta();
        Orden_Reparacion o = asignar();
        c.bajaSocio(1);
        assertEquals(reloj.dia.plusDays(3),o.getPlazo().limite());
        Factura f = terminar(o,reloj.dia.plusDays(4),120);
        assertEquals(20,f.getCompensacion());
        assertEquals(100,f.getImporte());
        assertSame(f,c.generarFactura(o.getId()));
    }
    @Test void sieteDiasSinSocioYSinRetroactividad() {
        Orden_Reparacion o = asignar();
        alta();
        assertEquals(reloj.dia.plusDays(9),o.getPlazo().limite());
        Factura f = terminar(o,reloj.dia.plusDays(10),120);
        assertEquals(8.57,f.getCompensacion());
        assertEquals(111.43,f.getImporte());
    }
    @Test void redondeaUnaSolaVez() {
        Orden_Reparacion o = asignar();
        assertEquals(25.71,terminar(o,o.getPlazo().limite().plusDays(5),120).getCompensacion());
    }
    @Test void festivoYFinDeSemana() {
        alta();
        t.anotarFestivo(reloj.dia.plusDays(1));
        Orden_Reparacion o = asignar();
        assertEquals(reloj.dia.plusDays(4),o.getPlazo().limite());
        assertEquals(0,terminar(o,reloj.dia.plusDays(6),120).getCompensacion());
    }
    @Test void topeYAbonoNulo() {
        alta();
        Factura f = terminar(asignar(),reloj.dia.plusDays(23),120);
        assertEquals(0,f.getImporte());
        c.cobrar("F-1");
        assertEquals(0,c.registrarReparacion(1,"F-1"));
        assertTrue(f.isAcreditado());
        assertThrows(IllegalStateException.class, () -> c.registrarReparacion(1,"F-1"));
    }
    @Test void ventaReparacionYCanjeCruzado() {
        Socio s=alta();
        acumular(100);
        Factura f=terminar(asignar(),reloj.dia.plusDays(4),120);
        assertEquals(85,c.preverDescuento(1,"F-1",15));
        assertEquals(15,s.getSaldo());
        c.descontar(1,"F-1",15);
        assertEquals(85,f.getImporte());
        assertEquals(12.75,c.registrarReparacion(1,"F-1"));
        assertEquals(12.75,s.getSaldo());
        c.abrirVenta("B",DNI,20);
        assertEquals(7.25,c.descontar(1,"V-B",12.75).getImporte());
        assertEquals(1.09,c.registrarVenta(1,"V-B"));
        assertEquals(5,s.getMovimientos().size());
    }
    @Test void noHayAutoCanjeNiDobleAbono() {
        alta();
        c.abrirVenta("A",DNI,10);
        assertThrows(IllegalArgumentException.class, () -> c.abrirVenta("a",DNI,10));
        assertThrows(IllegalArgumentException.class, () -> c.descontar(1,"V-A",1));
        assertThrows(IllegalStateException.class, () -> c.registrarVenta(1,"V-A"));
        c.cobrar("V-A");
        assertThrows(IllegalArgumentException.class, () -> c.registrarReparacion(1,"V-A"));
        assertEquals(1.5,c.registrarVenta(1,"V-A"));
        assertThrows(IllegalStateException.class, () -> c.registrarVenta(1,"V-A"));
        assertThrows(IllegalStateException.class, () -> c.cobrar("V-A"));
        assertEquals(1.5,c.consultarSocio(1).getSaldo());
    }
    @Test void titularYLimites() {
        Socio s=alta();
        acumular(100);
        c.altaSocio(OTRO,true);
        c.abrirVenta("B",DNI,3);
        assertThrows(IllegalStateException.class, () -> c.descontar(2,"V-B",1));
        for (double mal : new double[]{0,-1,4,Double.NaN,Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> c.descontar(1,"V-B",mal));
        }
        assertEquals(15,s.getSaldo());
        assertNull(c.consultarDocumento("V-B").getFechaCobro());
        c.cobrar("V-B");
        assertThrows(IllegalStateException.class, () -> c.registrarVenta(2,"V-B"));
    }
    @Test void cobroPrevioAlAlta() {
        c.abrirVenta("7",DNI,65);
        c.cobrar("V-7");
        alta();
        assertThrows(IllegalStateException.class, () -> c.registrarVenta(1,"V-7"));
    }
    @Test void noHayFacturaEnOrdenAbiertaOCancelada() {
        Orden_Reparacion o=asignar();
        assertThrows(IllegalStateException.class, () -> c.generarFactura(o.getId()));
        c.cancelarOrden(o.getId());
        assertThrows(IllegalStateException.class, () -> c.generarFactura(o.getId()));
    }
    @Test void conservaIdentidadYSaldo(@TempDir Path carpeta) throws Exception {
        Path ruta=carpeta.resolve("taller.dat");
        Taller original=DatosDemo.crearTaller();
        Controlador a=new Controlador(original);
        a.altaSocio(DNI,true);
        a.asignarOrden(DatosDemo.DNI_MECANICO, DatosDemo.MATRICULA_CLIENTE);
        a.abrirVenta("1",DNI,100);
        a.cobrar("V-1");
        a.registrarVenta(1,"V-1");
        ArchivoTaller.guardar(original,ruta);
        Taller copia=ArchivoTaller.cargar(ruta);
        assertSame(copia.obtenerCliente(DNI),copia.obtenerSocio(1).getCliente());
        assertEquals(15,copia.obtenerSocio(1).getSaldo());
        assertTrue(copia.documento("V-1").isAcreditado());
        assertEquals(3,copia.obtenerOrden(1).getPlazo().dias());
        Controlador b=new Controlador(copia);
        b.IDCliente("Elena", "Ríos", OTRO, "600000111", "Calle Sur");
        b.confirmarAlta();
        assertEquals(2,b.altaSocio(OTRO,true).getId());
    }
    @Test void consolaCancelaYConfirma() {
        String entrada = String.join("\n","1","20","14",DNI,"n","14",DNI,"s","1","A",DNI,
                "100","s","2","V-A","s","17","1","V-A","s","1","B",DNI,"50","s",
                "16","1","V-B","10","n","15","1","n","0","0","0");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        new Pantalla(c,new StringReader(entrada),new PrintStream(bytes)).mostrarMenu();
        assertTrue(c.vigente(1));
        assertEquals(15,c.consultarSocio(1).getSaldo());
        assertNull(c.consultarDocumento("V-B").getFechaCobro());
        assertTrue(bytes.toString().contains("Abono: 15,00"));
    }
}

