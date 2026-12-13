package taller;

import java.io.PrintStream;
import java.util.Collection;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

/** Interfaz de consola. Los cambios de estado se realizan a través del controlador. */
public final class Pantalla {
    private final Controlador controlador;
    private final Scanner entrada;
    private final PrintStream salida;

    public Pantalla(Controlador controlador, Readable entrada, PrintStream salida) {
        this.controlador = controlador;
        this.entrada = new Scanner(entrada);
        this.salida = salida;
    }

    public void mostrarMenu() {
        try {
            while (true) {
                salida.println("\nTALLER MECÁNICO\n1. Administrador\n2. Mecánico\n0. Salir");
                switch (leer("Opción")) {
                    case "1" -> menuAdministrador();
                    case "2" -> abrirSesionMecanico();
                    case "0" -> {
                        return;
                    }
                    default -> salida.println("Opción desconocida.");
                }
            }
        } catch (NoSuchElementException finEntrada) {
            salida.println("\nFin de la entrada.");
        } finally {
            controlador.cerrarSesion();
            salida.println("Sesión cerrada.");
        }
    }

    private void menuAdministrador() {
        while (true) {
            salida.println("""

                    ADMINISTRADOR
                     1. Alta de cliente           2. Baja de cliente
                     3. Modificar cliente         4. Alta de empleado
                     5. Baja de empleado          6. Modificar empleado
                     7. Registrar vehículo        8. Asignar orden de reparación
                     9. Cancelar orden           10. Emitir factura de reparación
                    11. Inventario de piezas     12. Volver
                    13. Vehículos de cortesía    14. Consultar solicitudes de piezas
                    15. Consultar clientes       16. Consultar empleados
                    17. Consultar órdenes        18. Actualizar stock""");
            String opcion = leer("Opción");
            if (opcion.equals("12") || opcion.equals("0")) {
                return;
            }
            try {
                switch (opcion) {
                    case "1" -> altaCliente();
                    case "2" -> bajaCliente();
                    case "3" -> modificarPersona(true);
                    case "4" -> altaEmpleado();
                    case "5" -> bajaEmpleado();
                    case "6" -> modificarPersona(false);
                    case "7" -> registrarVehiculo();
                    case "8" -> asignarOrden();
                    case "9" -> cancelarOrden();
                    case "10" -> emitirFactura();
                    case "11" -> mostrarLista(controlador.listarPiezas());
                    case "13" -> menuCortesia();
                    case "14" -> mostrarLista(controlador.listarSolicitudes());
                    case "15" -> mostrarLista(controlador.clientesActivos());
                    case "16" -> mostrarLista(controlador.empleadosActivos());
                    case "17" -> mostrarLista(controlador.listarOrdenes());
                    case "18" -> actualizarStock();
                    default -> salida.println("Opción desconocida.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                salida.println("Operación rechazada. " + e.getMessage());
            } finally {
                controlador.cancelarGestion();
            }
        }
    }

    private void actualizarStock() {
        String referencia = leer("Referencia de la pieza");
        int cantidad = entero("Cantidad total disponible");
        if (confirmar("¿Guardar el stock de " + referencia + " en " + cantidad + " unidades?")) {
            controlador.actualizarStock(referencia, cantidad);
            salida.println("Stock actualizado.");
        }
    }

    private void menuCortesia() {
        while (true) {
            salida.println("""

                    VEHÍCULOS DE CORTESÍA
                    1. Realizar préstamo        2. Registrar devolución
                    3. Volver                   4. Consultar flota
                    5. Consultar alquileres     6. Cambiar mantenimiento""");
            String opcion = leer("Opción");
            if (opcion.equals("3") || opcion.equals("0")) {
                return;
            }
            try {
                switch (opcion) {
                    case "1" -> realizarPrestamo();
                    case "2" -> registrarDevolucion();
                    case "4" -> mostrarLista(controlador.flotaCortesia());
                    case "5" -> mostrarLista(controlador.listarAlquileres());
                    case "6" -> cambiarMantenimiento();
                    default -> salida.println("Opción desconocida.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                salida.println("Operación rechazada. " + e.getMessage());
            } finally {
                controlador.cancelarGestion();
            }
        }
    }

    private void cambiarMantenimiento() {
        String id = leer("ID del vehículo de cortesía");
        boolean iniciar = siNo("¿Dejar el vehículo en mantenimiento? (n para dejarlo disponible)");
        if (confirmar("¿Aplicar el cambio a " + id + "?")) {
            controlador.cambiarMantenimiento(id, iniciar);
            salida.println("Estado del vehículo actualizado.");
        }
    }

    private void altaCliente() {
        String dni = leer("DNI del nuevo cliente");
        String nombre = leer("Nombre");
        String apellido = leer("Apellido");
        String telefono = leer("Teléfono");
        String direccion = leer("Dirección");
        controlador.IDCliente(nombre, apellido, dni, telefono, direccion);
        salida.printf("Datos de alta: %s %s · %s · %s · %s%n", nombre, apellido, dni, telefono, direccion);
        if (confirmar("¿Confirmar el alta?")) {
            salida.println("Cliente registrado: " + controlador.confirmarAlta());
        }
    }

    private void bajaCliente() {
        Cliente cliente = controlador.introducirDNI(leer("DNI del cliente"));
        salida.println("Cliente seleccionado: " + cliente);
        if (confirmar("¿Confirmar la baja?")) {
            controlador.confirmarBajaCliente();
            salida.println("Cliente dado de baja.");
        }
    }

    private void modificarPersona(boolean esCliente) {
        String dni = leer(esCliente ? "DNI del cliente" : "DNI del empleado");
        String nombre = leer("Nombre actualizado");
        String apellido = leer("Apellido actualizado");
        String telefono = leer("Teléfono actualizado");
        String direccion = leer("Dirección actualizada");
        if (confirmar("¿Guardar los datos de " + dni + "?")) {
            if (esCliente) {
                controlador.modificarCliente(dni, nombre, apellido, telefono, direccion);
            } else {
                controlador.modificarEmpleado(dni, nombre, apellido, telefono, direccion);
            }
            salida.println("Datos actualizados.");
        }
    }

    private void altaEmpleado() {
        String dni = leer("DNI del nuevo empleado");
        String nombre = leer("Nombre");
        String apellido = leer("Apellido");
        String telefono = leer("Teléfono");
        String direccion = leer("Dirección");
        if (confirmar("¿Dar de alta a " + nombre + " " + apellido + "?")) {
            salida.println("Empleado registrado: " + controlador.altaEmpleado(nombre, apellido, dni, telefono, direccion));
        }
    }

    private void bajaEmpleado() {
        String dni = leer("DNI del empleado");
        if (confirmar("¿Dar de baja al empleado " + dni + "?")) {
            controlador.bajaEmpleado(dni);
            salida.println("Empleado dado de baja.");
        }
    }

    private void registrarVehiculo() {
        String dni = leer("DNI del propietario");
        String marca = leer("Marca");
        String modelo = leer("Modelo");
        String color = leer("Color");
        String matricula = leer("Matrícula");
        if (confirmar("¿Registrar el vehículo " + matricula + " a nombre de " + dni + "?")) {
            salida.println("Vehículo registrado: " + controlador.registrarVehiculo(dni, marca, modelo, color, matricula));
        }
    }

    private void asignarOrden() {
        String dni = leer("DNI del mecánico");
        String matricula = leer("Matrícula del vehículo del cliente");
        if (confirmar("¿Crear y asignar esta orden?")) {
            Orden_Reparacion orden = controlador.asignarOrden(dni, matricula);
            salida.println("Orden asignada. ID " + orden.getId());
        }
    }

    private void cancelarOrden() {
        int id = entero("ID de la orden");
        if (confirmar("¿Cancelar la orden " + id + "?")) {
            controlador.cancelarOrden(id);
            salida.println("Orden cancelada.");
        }
    }

    private void realizarPrestamo() {
        var disponibles = controlador.vehiculosDisponibles();
        salida.println("Vehículos de cortesía disponibles");
        mostrarLista(disponibles);
        if (disponibles.isEmpty()) {
            return;
        }
        String dni = leer("DNI del cliente");
        int dias = entero("Número de días");
        controlador.iniciarAlquiler(dni, dias);
        double total;
        do {
            total = controlador.introducirVehiculo(leer("ID del vehículo de cortesía"));
            salida.println("Total provisional: " + euros(total));
        } while (siNo("¿Añadir otro vehículo?"));
        if (confirmar("¿Pago de " + euros(total) + " gestionado y préstamo confirmado?")) {
            salida.println(controlador.confirmarAlquiler());
        }
    }

    private void registrarDevolucion() {
        int id = entero("ID del alquiler");
        double ajuste = controlador.introducirIDAlquiler(id);
        salida.println(controlador.reciboAlquilerEnCurso());
        if (ajuste > 0) {
            salida.println("Recargo por retraso: " + euros(ajuste));
        } else if (ajuste < 0) {
            salida.println("Reintegro por devolución anticipada: " + euros(Math.abs(ajuste)));
        } else {
            salida.println("Devolución en plazo. Ajuste: " + euros(ajuste));
        }
        if (confirmar("¿Liquidación revisada y devolución de todos los vehículos confirmada?")) {
            salida.println(controlador.confirmarDevolucion());
        }
    }

    private void emitirFactura() {
        int id = entero("ID de la orden finalizada");
        if (confirmar("¿Emitir la factura de la orden " + id + "?")) {
            salida.println(controlador.generarFactura(id));
        }
    }

    private void abrirSesionMecanico() {
        try {
            Empleado empleado = controlador.identificarEmpleado(leer("DNI del mecánico"));
            salida.println("Mecánico identificado: " + empleado.getNombre());
            menuMecanico();
        } catch (IllegalArgumentException | IllegalStateException e) {
            salida.println("No se pudo identificar al mecánico. " + e.getMessage());
        } finally {
            controlador.cerrarSesion();
        }
    }

    private void menuMecanico() {
        while (true) {
            salida.println("""

                    MECÁNICO
                    1. Iniciar reparación y registrar diagnóstico
                    2. Solicitar piezas
                    3. Finalizar reparación
                    4. Volver""");
            String opcion = leer("Opción");
            if (opcion.equals("4") || opcion.equals("0")) {
                return;
            }
            try {
                switch (opcion) {
                    case "1" -> {
                        controlador.identificarOrden(entero("ID de la orden"));
                        String diagnostico = leer("Diagnóstico");
                        if (confirmar("¿Iniciar la reparación?")) {
                            controlador.iniciarReparacion(diagnostico);
                            salida.println("Orden en reparación.");
                        }
                    }
                    case "2" -> solicitarPiezas();
                    case "3" -> finalizarReparacion();
                    default -> salida.println("Opción desconocida.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                salida.println("Operación rechazada. " + e.getMessage());
            } finally {
                controlador.cancelarGestion();
            }
        }
    }

    private void solicitarPiezas() {
        int idOrden = entero("ID de la orden en reparación");
        int stock = controlador.solicitarPiezas(idOrden, leer("Referencia de la pieza"));
        salida.println("Stock disponible: " + stock);
        int unidades = entero("Unidades necesarias");
        if (confirmar("¿Comprobar el faltante y registrar la solicitud si procede?")) {
            Optional<SolicitudPiezas> solicitud = controlador.introducirNumPiezas(unidades);
            if (solicitud.isPresent()) {
                SolicitudPiezas registrada = solicitud.get();
                salida.printf("Solicitud %d registrada. Unidades solicitadas: %d%n",
                        registrada.getId(), registrada.getNumPiezas());
            } else {
                salida.println("Stock suficiente.");
            }
        }
    }

    private void finalizarReparacion() {
        controlador.identificarOrden(entero("ID de la orden en reparación"));
        String intervencion = leer("Intervención realizada");
        String resultado = leer("Resultado");
        double coste = importe("Coste de la reparación en euros");
        if (confirmar("¿Finalizar la orden con un coste de " + euros(coste) + "?")) {
            controlador.finalizarReparacion(intervencion, resultado, coste);
            salida.println("Orden finalizada. El administrador puede emitir la factura.");
        }
    }

    private void mostrarLista(Collection<?> elementos) {
        if (elementos.isEmpty()) {
            salida.println("(Sin registros)");
        } else {
            elementos.forEach(salida::println);
        }
    }

    private String leer(String pregunta) {
        salida.print(pregunta + ": ");
        salida.flush();
        return entrada.nextLine().strip();
    }

    private double numero(String pregunta){
        while(true){
            try {
                return Double.parseDouble(leer(pregunta));
            } catch (NumberFormatException e){
                salida.println("Introduce un número decimal utilizando el '.' como separador");
            }
        }
    }

    private int entero(String pregunta) {
        while (true) {
            try {
                return Integer.parseInt(leer(pregunta));
            } catch (NumberFormatException e) {
                salida.println("Introduce un número entero.");
            }
        }
    }

    private double importe(String pregunta) {
        while (true) {
            try {
                return numero(pregunta);
            } catch (NumberFormatException e) {
                salida.println("Introduce un importe numérico, por ejemplo 35,50.");
            }
        }
    }

    private boolean siNo(String pregunta) {
        while (true) {
            switch (leer(pregunta + " [s/n]").toLowerCase(Locale.ROOT)) {
                case "s", "si", "sí" -> { return true; }
                case "n", "no" -> { return false; }
                default -> salida.println("Responde s o n.");
            }
        }
    }

    private boolean confirmar(String pregunta) {
        boolean aceptado = siNo(pregunta);
        if (!aceptado) {
            salida.println("Operación cancelada.");
        }
        return aceptado;
    }

    private static String euros(double importe) {
        return (importe + " €");
    }
}
