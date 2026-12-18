package taller;

import java.io.Console;
import java.io.InputStreamReader;
import java.nio.charset.Charset;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws java.io.IOException, ClassNotFoundException {
        boolean demo = args.length == 1 && args[0].equals("--demo");
        java.nio.file.Path archivo = java.nio.file.Path.of("taller.dat");
        Taller taller = demo ? DatosDemo.crearTaller() : ArchivoTaller.cargar(archivo);
        Controlador controlador = new Controlador(taller);
        System.out.println("Taller mecánico · Datos iniciales");
        System.out.printf("Cliente %s · Vehículo %s · Mecánico %s%n",
                DatosDemo.DNI_CLIENTE, DatosDemo.MATRICULA_CLIENTE, DatosDemo.DNI_MECANICO);
        System.out.printf("Vehículos de cortesía %s y VC-02 · Piezas %s y P-02%n",
                DatosDemo.ID_CORTESIA, DatosDemo.ID_PIEZA);
        Console consola = System.console();
        Charset codificacion = consola == null ? Charset.defaultCharset() : consola.charset();
        new Pantalla(controlador, new InputStreamReader(System.in, codificacion), System.out).mostrarMenu();
        if (!demo) ArchivoTaller.guardar(taller, archivo);
    }
}
