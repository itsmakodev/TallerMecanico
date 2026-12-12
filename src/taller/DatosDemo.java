package taller;

import java.math.BigDecimal;
import java.time.Clock;

/** Datos ficticios para recorrer los casos de uso desde el menú. */
public final class DatosDemo {
    public static final String DNI_CLIENTE = "12345678Z";
    public static final String DNI_MECANICO = "11111111H";
    public static final String MATRICULA_CLIENTE = "1234BCD";
    public static final String ID_CORTESIA = "VC-01";
    public static final String ID_PIEZA = "P-01";

    private DatosDemo() {
    }

    public static Taller crearTaller() {
        return crearTaller(Clock.systemDefaultZone());
    }

    public static Taller crearTaller(Clock reloj) {
        Administrador administrador = new Administrador(new DatosPersonales(
                "Clara", "Soler", "22222222J", "600000001", "Calle del Taller, 1"));
        Taller taller = new Taller(administrador, reloj);
        taller.altaEmpleado(new DatosPersonales(
                "Luis", "Vega", DNI_MECANICO, "600000002", "Calle del Taller, 2"));
        Cliente cliente = taller.crearCliente(new DatosPersonales(
                "Ana", "Ruiz", DNI_CLIENTE, "600000003", "Calle del Taller, 3"));
        cliente.registrarVehiculo("SEAT", "Ibiza", "Azul", MATRICULA_CLIENTE);
        taller.registrarVehiculoCortesia(new Vehiculo_Cortesia(
                ID_CORTESIA, "Renault", "Clio", "Blanco", "2345CDF", new BigDecimal("25.00")));
        taller.registrarVehiculoCortesia(new Vehiculo_Cortesia(
                "VC-02", "Opel", "Corsa", "Gris", "3456DFG", new BigDecimal("30.00")));
        taller.registrarPieza(new Pieza(ID_PIEZA, "Filtro de aceite", 2));
        taller.registrarPieza(new Pieza("P-02", "Pastilla de freno", 0));
        return taller;
    }
}
