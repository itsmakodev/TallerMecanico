package taller;

import java.io.PrintStream;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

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
        while (true) {
            try {
                salida.println("""

                        TALLER MECÁNICO
                        1. Administrador
                        2. Mecánico
                        0. Salir""");
                switch (leer("Opción")) {
                    case "1" -> menuAdministrador();
                    case "2" -> abrirSesionMecanico();
                    case "0" -> {
                        return;
                    }
                    default -> salida.println("Opción desconocida.");
                }
            } catch (NoSuchElementException ex) {
                salida.println("\nFin de la entrada.");
                return;
            } finally {
                controlador.cerrarSesion();
                salida.println("Sesión cerrada.");
            }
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
                    17. Consultar órdenes        18. Actualizar stock
                    19. Consultar bajas de clientes     20. Socios, ventas y cobros""");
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
                    case "20" -> menuSocios();
                    case "19" -> mostrarLista(controlador.clientesDeBaja());
                    default -> salida.println("Opción desconocida.");
                }
            } catch (IllegalStateException | IllegalArgumentException e) {
                salida.println("Operación rechazada. " + e.getMessage());
            } finally {
                controlador.cancelarGestion();
            }
        }
    }

    private void menuSocios() {
        while (true) {
            salida.println("""

                    SOCIOS, VENTAS Y COBROS
                    14. Alta o renovación          15. Baja de socio
                    16. Descontar saldo y cobrar   17. Registrar venta en fidelidad
                    18. Registrar reparación       1. Abrir venta
                     2. Cobrar sin canje           3. Consultar socios y movimientos
                     4. Consultar documentos       0. Volver""");
            String opcion = leer("Opción");
            try {
                switch (opcion) {
                    case "0" -> { return; }
                    case "1" -> {
                        String ticket = leerObligatorio("Número de ticket sin prefijo");
                        String dni = leer("DNI del cliente");
                        double bruto = importe("Importe de la venta");
                        if (confirmar("¿Abrir venta por " + Importes.euros(bruto) + "?")) {
                            salida.println(controlador.abrirVenta(ticket, dni, bruto).resumen());
                        }
                    }
                    case "2" -> {
                        DocumentoCobro doc = seleccionarDocumento();
                        if (confirmar("¿Cobro externo confirmado sin canje?")) {
                            salida.println(controlador.cobrar(doc.getClave()).resumen());
                        }
                    }
                    case "3" -> {
                        mostrarLista(controlador.listarSocios());
                        int id = entero("ID para ver el detalle (0 para volver)");
                        if (id != 0) {
                            Socio socio = controlador.consultarSocio(id);
                            salida.println(controlador.vigente(id) ? "Vigente" : "Inactivo o vencido");
                            mostrarLista(socio.getCuotas());
                            mostrarLista(socio.getMovimientos());
                        }
                    }
                    case "4" -> controlador.listarDocumentos().forEach(d -> salida.println(d.resumen()));
                    case "14" -> {
                        Cliente cliente = controlador.consultarCliente(leer("DNI del cliente"));
                        salida.println(cliente);
                        boolean vigente = controlador.listarSocios().stream()
                                .anyMatch(s -> s.getCliente() == cliente && controlador.vigente(s.getId()));
                        if (vigente) throw new IllegalStateException("El socio ya está vigente.");
                        if (confirmar("¿Cuota anual de 40,00 € cobrada y alta confirmada?")) {
                            salida.println(controlador.altaSocio(cliente.getDni(), true));
                        }
                    }
                    case "15" -> {
                        Socio socio = seleccionarSocio();
                        if (confirmar("¿Dar de baja y bloquear el saldo sin eliminar al cliente?")) {
                            controlador.bajaSocio(socio.getId());
                            salida.println("Socio dado de baja.");
                        }
                    }
                    case "16" -> {
                        Socio socio = seleccionarSocio();
                        DocumentoCobro doc = seleccionarDocumento();
                        double valor = importe("Saldo que desea canjear");
                        double neto = controlador.preverDescuento(socio.getId(), doc.getClave(), valor);
                        if (confirmar("¿Confirmar canje y cobro externo de " + Importes.euros(neto) + "?")) {
                            salida.println(controlador.descontar(socio.getId(), doc.getClave(), valor).resumen());
                            salida.println("Saldo restante: " + Importes.euros(socio.getSaldo()));
                        }
                    }
                    case "17", "18" -> {
                        Socio socio = seleccionarSocio();
                        DocumentoCobro doc = seleccionarDocumento();
                        if (confirmar("¿Registrar el documento en fidelidad?")) {
                            double valor = opcion.equals("17")
                                    ? controlador.registrarVenta(socio.getId(), doc.getClave())
                                    : controlador.registrarReparacion(socio.getId(), doc.getClave());
                            salida.println("Abono: " + Importes.euros(valor) + " · saldo: "
                                    + Importes.euros(socio.getSaldo()));
                        }
                    }
                    default -> salida.println("Opción desconocida.");
                }
            } catch (IllegalStateException | IllegalArgumentException error) {
                salida.println("Operación rechazada. " + error.getMessage());
            } finally {
                controlador.cancelarGestion();
            }
        }
    }

    private Socio seleccionarSocio() {
        int id = entero("ID de socio");
        Socio socio = controlador.consultarSocio(id);
        if (!controlador.vigente(id)) throw new IllegalStateException("Socio inactivo o vencido.");
        salida.println(socio);
        return socio;
    }

    private DocumentoCobro seleccionarDocumento() {
        DocumentoCobro doc = controlador.consultarDocumento(leer("Documento (V-ticket o F-número)"));
        salida.println(doc.resumen());
        return doc;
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
            } catch (IllegalStateException | IllegalArgumentException e) {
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
        while (true) {
            String dni = leer("DNI o NIE del nuevo cliente");
            String nombre = leerObligatorio("Nombre");
            String apellido = leerObligatorio("Apellido");
            String telefono = leer("Teléfono");
            String direccion = leerObligatorio("Dirección");
            try {
                if (controlador.existeCliente(dni)) {
                    salida.println("Ese DNI o NIE ya está registrado.");
                    return;
                }
                controlador.IDCliente(nombre, apellido, dni, telefono, direccion);
            } catch (IllegalArgumentException ex) {
                salida.println(ex.getMessage());
                if (!siNo("¿Volver a introducir los datos?")) {
                    return;
                }
                continue;
            }

            salida.printf("Datos de alta: %s %s · %s · %s · %s%n", nombre, apellido, dni, telefono, direccion);
            if (confirmar("¿Confirmar el alta?")) {
                salida.println("Cliente registrado: " + controlador.confirmarAlta());
            }
            return;
        }
    }

    private void bajaCliente() {
        Cliente cliente;
        while (true) {
            String dni = leer("DNI del cliente (0 para volver)");
            if (dni.equals("0")) {
                return;
            }
            try {
                cliente = controlador.introducirDNI(dni);
                break;
            } catch (IllegalArgumentException ex) {
                salida.println(ex.getMessage());
            }
        }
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
        String nombre = leerObligatorio("Nombre");
        String apellido = leerObligatorio("Apellido");
        String telefono = leer("Teléfono");
        String direccion = leerObligatorio("Dirección");
        if (confirmar("¿Dar de alta a " + nombre + " " + apellido + "?")) {
            Empleado registro = controlador.altaEmpleado(nombre, apellido, dni, telefono, direccion);
            salida.println("Empleado registrado: " + registro);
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
        Cliente propietario = controlador.consultarCliente(dni);
        do {
            String marca = leerObligatorio("Marca");
            String modelo = leerObligatorio("Modelo");
            String color = leerObligatorio("Color");
            String matricula = leerObligatorio("Matrícula");
            if (!confirmar("¿Registrar el vehículo " + matricula + " a nombre de " + propietario.getDni() + "?")) {
                return;
            }
            try {
                Vehiculo registro = controlador.registrarVehiculo(dni, marca, modelo, color, matricula);
                salida.println("Vehículo registrado: " + registro);
                return;
            } catch (IllegalArgumentException ex) {
                salida.println(ex.getMessage());
            }
        } while (siNo("¿Volver a introducir los datos del vehículo?"));
    }

    private void asignarOrden() {
        String dni = leer("DNI del mecánico");
        String matricula = leer("Matrícula del vehículo del cliente");
        if (confirmar("¿Crear y asignar esta orden?")) {
            Orden_Reparacion orden = controlador.asignarOrden(dni, matricula);
            salida.println("Orden asignada. ID " + orden.getId() + " · plazo " + orden.getPlazo().dias()
                    + " días hábiles · límite " + orden.getPlazo().limite());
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
        List<Vehiculo_Cortesia> disponibles = controlador.vehiculosDisponibles();
        salida.println("Vehículos de cortesía disponibles");
        mostrarLista(disponibles);
        if (disponibles.isEmpty()) {
            salida.println("No hay vehículos disponibles.");
            return;
        }
        if (!iniciarPrestamo()) {
            return;
        }

        double total;
        do {
            String id = leer("ID del vehículo de cortesía");
            while (true) {
                try {
                    total = controlador.introducirVehiculo(id);
                    break;
                } catch (IllegalArgumentException | IllegalStateException error) {
                    salida.println(error.getMessage());
                    id = leer("Otro ID de vehículo (0 para cancelar)");
                    if (id.equals("0")) return;
                }
            }
            salida.println("Vehículo seleccionado: " + controlador.consultarVehiculoCortesia(id));
            salida.println("Total provisional: " + Importes.euros(total));
        } while (siNo("¿Añadir otro vehículo?"));

        if (confirmar("¿Pago de " + Importes.euros(total) + " gestionado y préstamo confirmado?")) {
            salida.println(controlador.confirmarAlquiler());
        }
    }

    private boolean iniciarPrestamo() {
        while (true) {
            String dni = leer("DNI del cliente");
            int dias = entero("Número de días");
            try {
                controlador.iniciarAlquiler(dni, dias);
                return true;
            } catch (IllegalArgumentException ex) {
                salida.println(ex.getMessage());
                if (!siNo("¿Corregir los datos del préstamo?")) {
                    return false;
                }
            }
        }
    }

    private void registrarDevolucion() {
        double ajuste;
        while (true) {
            int id = entero("ID del alquiler (0 para volver)");
            if (id == 0) {
                return;
            }
            try {
                ajuste = controlador.introducirIDAlquiler(id);
                break;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                salida.println(ex.getMessage());
            }
        }
        salida.println(controlador.reciboAlquilerEnCurso());
        if (ajuste > 0.0) {
            salida.println("Recargo por retraso: " + Importes.euros(ajuste));
        } else if (ajuste < 0.0) {
            salida.println("Reintegro por devolución anticipada: " + Importes.euros(Math.abs(ajuste)));
        } else {
            salida.println("Devolución en plazo. Ajuste: " + Importes.euros(ajuste));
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
        } catch (IllegalStateException | IllegalArgumentException e) {
            salida.println("No se pudo identificar al mecánico. " + e.getMessage());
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
                    case "1" -> iniciarReparacion();
                    case "2" -> solicitarPiezas();
                    case "3" -> finalizarReparacion();
                    default -> salida.println("Opción desconocida.");
                }
            } catch (IllegalStateException | IllegalArgumentException e) {
                salida.println("Operación rechazada. " + e.getMessage());
            } finally {
                controlador.cancelarGestion();
            }
        }
    }

    private void iniciarReparacion() {
        Orden_Reparacion orden = controlador.identificarOrden(entero("ID de la orden"));
        if (orden.getEstado() == EstadoOrden.EN_REPARACION) {
            salida.println("Diagnóstico registrado: " + orden.getDiagnostico() + ". Continúe en Finalizar.");
            return;
        }
        String diagnostico = leerObligatorio("Diagnóstico");
        if (confirmar("¿Iniciar la reparación?")) {
            controlador.iniciarReparacion(diagnostico);
            salida.println("Orden en reparación.");
        }
    }

    private void solicitarPiezas() {
        while (true) {
            int idOrden = entero("ID de la orden en reparación (0 para volver)");
            if (idOrden == 0) {
                return;
            }
            try {
                int stock = controlador.solicitarPiezas(idOrden, leer("Referencia de la pieza"));
                salida.println("Stock disponible: " + stock);
                break;
            } catch (IllegalArgumentException ex) {
                salida.println(ex.getMessage());
            }
        }
        int unidades = entero("Unidades necesarias");
        while (unidades <= 0) {
            salida.println("Indique una cantidad positiva.");
            unidades = entero("Unidades necesarias");
        }
        if (!confirmar("¿Comprobar el faltante y registrar la solicitud si procede?")) {
            return;
        }
        Optional<SolicitudPiezas> solicitud = controlador.introducirNumPiezas(unidades);
        if (solicitud.isEmpty()) {
            salida.println("Stock suficiente.");
            return;
        }
        SolicitudPiezas registrada = solicitud.get();
        salida.printf("Solicitud %d registrada. Unidades solicitadas: %d%n",
                registrada.getId(), registrada.getNumPiezas());
    }

    private void finalizarReparacion() {
        Orden_Reparacion orden = controlador.identificarOrden(entero("ID de la orden en reparación"));
        if (orden.getEstado() == EstadoOrden.ASIGNADA) {
            salida.println("Registre el diagnóstico desde Iniciar reparación antes de finalizar.");
            return;
        }
        String intervencion = leerObligatorio("Intervención realizada");
        String resultado = leerObligatorio("Resultado");
        double coste = importe("Coste de la reparación en euros");
        if (confirmar("¿Finalizar la orden con un coste de " + Importes.euros(coste) + "?")) {
            controlador.finalizarReparacion(intervencion, resultado, coste);
            salida.println("Orden finalizada. El administrador puede emitir la factura.");
            salida.println("Retraso hábil: " + orden.getRetraso()
                    + " · compensación " + Importes.euros(orden.getCompensacion()));
        }
    }

    private void mostrarLista(Collection<?> elementos) {
        if (elementos.isEmpty()) {
            salida.println("(Sin registros)");
            return;
        }
        elementos.forEach(salida::println);
    }

    private String leer(String pregunta) {
        salida.print(pregunta + ": ");
        salida.flush();
        return entrada.nextLine().strip();
    }

    private String leerObligatorio(String pregunta) {
        String valor = leer(pregunta);
        while (valor.isBlank()) {
            salida.println("Falta el campo " + pregunta + ".");
            valor = leer(pregunta);
        }
        return valor;
    }

    private int entero(String pregunta) {
        while (true) {
            try {
                return Integer.parseInt(leer(pregunta));
            } catch (NumberFormatException ex) {
                salida.println("Introduce un número entero.");
            }
        }
    }

    private double importe(String pregunta) {
        while (true) {
            try {
                String texto = leer(pregunta).replace(',', '.');
                if (texto.matches("[0-9]+([.][0-9]+)?")) {
                    return Importes.validar(Double.parseDouble(texto));
                }
            } catch (IllegalArgumentException entradaInvalida) {
                // Volver a pedir el importe sin perder la orden.
            }
            salida.println("Introduce un importe numérico, por ejemplo 35,50.");
        }
    }

    private boolean siNo(String pregunta) {
        while (true) {
            switch (leer(pregunta + " [s/n]").toLowerCase(Locale.ROOT)) {
                case "s", "si", "sí" -> {
                    return true;
                }
                case "n", "no" -> {
                    return false;
                }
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
}
