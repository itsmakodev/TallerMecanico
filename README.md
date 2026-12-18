# Taller Mecánico

Proyecto académico grupal de Ingeniería del Software (Universidad Pablo de Olavide). Aplicación de consola orientada a objetos para gestionar las operaciones de un taller mecánico.

## Funcionalidades

- Gestión de clientes, empleados y vehículos.
- Órdenes de reparación, diagnóstico, intervención, solicitudes de piezas y facturación.
- Vehículos de cortesía, alquileres, mantenimiento y liquidación de devoluciones.
- Programa de socios: cuota anual, vigencia, historial y saldo de fidelización.
- Plazos de reparación de 3 o 7 días hábiles, compensaciones por demora y canje de saldo.
- Registro de ventas y reparaciones con abono del 15 % del importe neto cobrado, evitando duplicidades.
- Persistencia local y modo de demostración independiente.

## Tecnologías

Java 17+, Maven y JUnit 5. Diseño orientado a objetos con separación de interfaz, controlador y dominio.

## Compilación y pruebas

Requisitos: JDK 17 o posterior y Maven.

```bash
mvn clean test
mvn package
java -jar target/taller-mecanico-1.0.0.jar --demo
```

La versión contiene 115 pruebas automatizadas (15 específicas del programa de socios). La batería completa se ha verificado compilando las fuentes para Java 17 y ejecutando JUnit 5.

Sin `--demo`, la aplicación carga y guarda el estado local en `taller.dat` al salir normalmente. El modo demo no modifica ese archivo.

## Estructura

- `src/main/java/taller/` — entidades, lógica de negocio, controlador y menú de consola.
- `src/test/java/test/` — pruebas unitarias y de integración.
- `src/test/java/Pruebas.java` — lanzador JUnit independiente.

Los binarios y datos de ejecución no se versionan. El repositorio conserva el historial de las entregas anteriores.
