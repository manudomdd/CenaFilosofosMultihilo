# 🍽️ Problema de la Cena de los Filósofos

Implementación en Java del clásico problema de sincronización de procesos utilizando monitores y el algoritmo de estados de Tanenbaum.

## 📖 Descripción

Este repositorio contiene una solución al problema de la Cena de los Filósofos que evita interbloqueos y garantiza que todos los filósofos puedan comer eventualmente. La implementación utiliza el patrón Monitor para gestionar la sincronización entre hilos.

## 🚀 Instalación

### Clonar el repositorio

```bash
git clone https://github.com/tu-usuario/cena-filosofos.git
cd CenaFilosofos
```

### Requisitos previos

- Java JDK 8 o superior
- Maven 3.6+

## ▶️ Ejecución

### Compilar con Maven

```bash
mvn clean compile
```

### Ejecutar la aplicación

```bash
mvn exec:java -Dexec.mainClass="es.iescamas.multihilo.app.CenaFilosofo"
```

### Ejecutar los tests

```bash
mvn test
```

## 📁 Estructura del proyecto

```
CenaFilosofos/
├── src/
│   ├── main/java/
│   │   └── es/iescamas/multihilo/
│   │       ├── app/
│   │       │   ├── CenaFilosofo.java
│   │       │   └── CenaFilosofoConPortero.java
│   │       ├── monitor/
│   │       │   ├── MonitorFilosofos.java
│   │       │   └── MonitorFilosofoConPortero.java
│   │       ├── monitorhilo/
│   │       │   └── Filosofo.java
│   │       │   └── FilosofoConPortero.java
│   │       └── util/
│   └── test/java/
│       └── es/iescamas/multihilo/
│           ├── monitor/
│           │   └── MonitorFilosofosTest.java
│           ├── monitorhilo/
│           │   └── FilosofoTest.java
│           └── util/
│               └── UtilidadTest.java
├── pom.xml
└── README.md
```

## 🛠️ Tecnologías utilizadas

- Java 21
- Maven
- JUnit (para testing)
- Programación concurrente (Threads, Synchronized, Wait/Notify)

## 📝 Licencia

Este proyecto es de uso educativo.

## 👤 Autor

Desarrollado como proyecto de Programación de Servicios y Procesos.
