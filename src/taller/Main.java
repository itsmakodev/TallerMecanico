package taller;

import java.io.InputStreamReader;
import java.io.Console;
import java.nio.charset.Charset;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Controlador controlador = new Controlador(DatosDemo.crearTaller());
        System.out.println("Taller mecánico · Datos de demostración");
        System.out.printf("Cliente %s · Vehículo %s · Mecánico %s%n",
                DatosDemo.DNI_CLIENTE, DatosDemo.MATRICULA_CLIENTE, DatosDemo.DNI_MECANICO);
        System.out.printf("Vehículos de cortesía %s y VC-02 · Piezas %s y P-02%n",
                DatosDemo.ID_CORTESIA, DatosDemo.ID_PIEZA);
        Console consola = System.console();
        Charset codificacion = consola == null ? Charset.defaultCharset() : consola.charset();
        new Pantalla(controlador, new InputStreamReader(System.in, codificacion), System.out).mostrarMenu();
    }
}


