package es.iescamas.multihilo.app;

import java.util.Scanner;

import es.iescamas.multihilo.monitor.MonitorFilosofos;
import es.iescamas.multihilo.monitor.hilo.Filosofo;
import es.iescamas.multihilo.util.Utilidad;

/**
 * Punto de entrada de la aplicación (Main).
 * <p>
 * Esta clase es responsable de inicializar el entorno de simulación concurrente.
 * Sus responsabilidades son:
 * <ol>
 * <li>Instanciar el recurso compartido ({@link MonitorFilosofos}).</li>
 * <li>Iniciar el hilo de visualización/utilidad.</li>
 * <li>Crear y arrancar los hilos trabajadores ({@link Filosofo}).</li>
 * </ol>
 *
 * @author Tu Nombre
 * @version 1.0
 */
public final class CenaFilosofo {

    /**
     * Define la cardinalidad del sistema.
     * Número total de filósofos y tenedores en la mesa circular.
     * Por defecto se establece en 5 (problema clásico).
     */
    final private static int N = 5;
    
    /**
     * Constructor privado para evitar la instanciación de la clase principal.
     */
    private CenaFilosofo() {
        // Evitamos instanciación
    }

    /**
     * Método principal que arranca la simulación.
     *
     * @param args Argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        
        // 1. Creación del Recurso Compartido (Monitor)
        // Este objeto gestionará la exclusión mutua y la sincronización.
        final MonitorFilosofos monitor = new MonitorFilosofos(N);

        // 2. Hilo Auxiliar de Visualización
        // Se encarga de pintar periódicamente el estado de la mesa (Utilidad).
        // Se ejecuta en paralelo a los filósofos.
        Thread utilidad = new Thread(new Utilidad(monitor), "Consola-Tabla");
        utilidad.start();

        // 3. Creación y ejecución de los Hilos Trabajadores (Filósofos)
        for (int i = 0; i < N; i++) {
            // Inyección de dependencias: cada filósofo recibe su ID y el monitor compartido
            final Filosofo f = new Filosofo(i, monitor);
            
            // Creación del objeto Thread (Estado: NEW)
            final Thread t = new Thread(f, "Filosofo-" + i);

            // Opcional: Manipulación de prioridades del planificador (Scheduler)
            // Se podría descomentar para favorecer a ciertos hilos (criterio de evaluación g).
            // t.setPriority(Thread.NORM_PRIORITY + (i % 2));

            // Paso al estado RUNNABLE. El planificador de hilos decidirá cuándo ejecutarlo.
            t.start(); 
        }
    }
}
