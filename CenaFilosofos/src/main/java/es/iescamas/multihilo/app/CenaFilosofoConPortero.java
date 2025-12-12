package es.iescamas.multihilo.app;

import java.util.Scanner;

import es.iescamas.multihilo.monitor.MonitorFilosofos;
import es.iescamas.multihilo.monitor.MonitorFilosofoConPortero;
import es.iescamas.multihilo.monitor.hilo.FilosofoConPortero;
import es.iescamas.multihilo.util.Utilidad;

/**
 * Punto de entrada (Main) para la variante de la "Solución del Portero".
 * <p>
 * Esta clase orquesta la ejecución instanciando una versión decorada del monitor
 * que introduce un semáforo para limitar el aforo de la mesa.
 * <p>
 * <strong>Objetivo:</strong> Demostrar la prevención del interbloqueo (Deadlock)
 * garantizando que al menos un filósofo siempre tenga acceso a los recursos.
 */
public final class CenaFilosofoConPortero {

    /** * Cardinalidad del sistema. 
     * Se define el número total de filósofos (y tenedores) en 5.
     */
    private static final int N = 5;

    /**
     * Constructor privado para evitar la instanciación de la clase de utilidad.
     */
    private CenaFilosofoConPortero() {
        // Evitar instanciación
    }

    /**
     * Método principal de ejecución.
     * @param args Argumentos de consola (no utilizados).
     */
    public static void main(final String[] args) {
        System.out.println("=== Cena de los Filósofos con PORTERO ===");
        System.out.println("Se crearán " + N + " filósofos.");
        // Explicación teórica: N-1 garantiza que no haya ciclo de espera
        System.out.println("El portero solo permite que se sienten " 
                + (N - 1) + " a la vez.");
        System.out.println("Pulsa ENTER para detener la simulación.\n");

        // 1. Instancia del Monitor Base (Lógica de estados y tenedores)
        final MonitorFilosofos monitorBase = new MonitorFilosofos(N);

        // 2. Instancia del Monitor Decorador (Lógica del Portero/Semáforo)
        // Se envuelve 'monitorBase' para añadir la restricción de acceso (maxSentados).
        final MonitorFilosofoConPortero monitorConPortero =
                new MonitorFilosofoConPortero(monitorBase);

        // Array para gestionar el ciclo de vida de los hilos
        final Thread[] hilos = new Thread[N];
        
        // 3. Hilo de visualización (Utilidad)
        // Observa el monitor base para pintar el estado de la mesa en consola.
        Thread hiloUtilidad = new Thread(new Utilidad(monitorBase), "Monitor-Utilidad");
        hiloUtilidad.start();

        // 4. Creación y lanzamiento de hilos trabajadores
        for (int i = 0; i < N; i++) {
            // Inyectamos el monitor con portero, no el base.
            final FilosofoConPortero filosofo = new FilosofoConPortero(i, monitorConPortero);
            
            final Thread hilo = new Thread(filosofo, "FilosofoPortero-" + i);
            hilos[i] = hilo;
            
            hilo.start(); // Estado: NEW -> RUNNABLE
        }

        // 5. Espera activa de interacción del usuario
        // Bloqueamos el hilo main hasta que el usuario decida terminar.
        try (Scanner sc = new Scanner(System.in)) {
            sc.nextLine();
        }

        System.out.println("\nDeteniendo simulación...");

        // 6. Protocolo de Apagado Suave (Graceful Shutdown)
        
        // Paso A: Interrupción (Señalización)
        // Despertamos a todos los hilos que estén durmiendo (sleep) o esperando (wait/acquire).
        for (Thread hilo : hilos) {
            if (hilo != null && hilo.isAlive()) {
                hilo.interrupt();
            }
        }

        // Paso B: Sincronización (Join)
        // Esperamos a que cada hilo termine sus tareas de limpieza y finalice su ejecución.
        for (Thread hilo : hilos) {
            if (hilo != null) {
                try {
                    hilo.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    // Si el main es interrumpido durante el join, salimos del bucle
                    break;
                }
            }
        }

        System.out.println("Simulación finalizada correctamente.");
    }
}
