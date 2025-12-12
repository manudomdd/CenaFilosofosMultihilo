package es.iescamas.multihilo.monitor;

import java.util.concurrent.Semaphore;

/**
 * Decorador que implementa la "Solución del Portero" (Footman) para el problema
 * de los Filósofos.
 * <p>
 * Esta clase envuelve un {@link MonitorFilosofos} y añade una restricción de acceso
 * mediante un semáforo. Limita el número de filósofos que pueden intentar comer
 * simultáneamente a (N-1), lo cual garantiza matemáticamente la ausencia de Deadlock.
 */
public final class MonitorFilosofoConPortero {

    /** El monitor subyacente que gestiona los tenedores. */
    private final MonitorFilosofos monitor;
    
    /** Semáforo que actúa como portero limitando el aforo de la mesa. */
    private final Semaphore portero;
    
    /** Número máximo de filósofos permitidos en la mesa simultáneamente (generalmente N-1). */
    private final int maxSentados;

    // NUEVO: quién está esperando al portero
    /** Array auxiliar para trazar qué filósofos están bloqueados por el semáforo. */
    private final boolean[] esperandoPortero;

    /**
     * Constructor por defecto. Configura el aforo máximo a N-1.
     * * @param monitor El monitor de filósofos a decorar.
     */
    public MonitorFilosofoConPortero(final MonitorFilosofos monitor) {
        this(monitor, Math.max(1, monitor.getNumFilosofos() - 1));
    }

    /**
     * Constructor parametrizado.
     * * @param monitor El monitor de filósofos a decorar.
     * @param maxSentados Número máximo de permisos del semáforo.
     * @throws IllegalArgumentException Si el monitor es null o maxSentados es inválido.
     */
    public MonitorFilosofoConPortero(final MonitorFilosofos monitor,
                                     final int maxSentados) {
        if (monitor == null) {
            throw new IllegalArgumentException("El monitor de filósofos no puede ser null");
        }
        final int n = monitor.getNumFilosofos();
        if (maxSentados < 1 || maxSentados > n) {
            throw new IllegalArgumentException(
                    "maxSentados debe estar entre 1 y " + n + ", recibido: " + maxSentados);
        }
        this.monitor = monitor;
        this.maxSentados = maxSentados;
        // true indica política FIFO (justicia) para el semáforo
        this.portero = new Semaphore(maxSentados, true);
        this.esperandoPortero = new boolean[n];
    }

    /**
     * Devuelve el aforo máximo configurado.
     * @return Número de permisos del semáforo.
     */
    public int getMaxSentados() {
        return maxSentados;
    }

    // ========= NUEVOS MÉTODOS DE CONSULTA PARA UTILIDAD =========

    public int getNumFilosofos() {
        return monitor.getNumFilosofos();
    }

    /** * Consulta si un filósofo está actualmente bloqueado por el portero.
     * Útil para interfaces gráficas o logs de estado.
     * * @param idFilosofo ID del filósofo.
     * @return true si el filósofo está esperando turno en el portero (footman). 
     */
    public synchronized boolean isEsperandoPortero(final int idFilosofo) {
        return esperandoPortero[idFilosofo];
    }

    // ============================================================

    /**
     * Intenta sentar al filósofo a la mesa y tomar los tenedores.
     * <p>
     * Flujo:
     * <ol>
     * <li>Solicita permiso al {@code portero} (Semáforo). Si la mesa está llena, se bloquea aquí.</li>
     * <li>Una vez sentado, delega en {@code monitor.tomarTenedores} para comer.</li>
     * </ol>
     * * @param idFilosofo Identificador del filósofo.
     * @throws InterruptedException Si el hilo es interrumpido durante la espera.
     */
    public void sentarse(final int idFilosofo) throws InterruptedException {
        validarFilosofo(idFilosofo);

        // Marca que está esperando al portero
        setEsperandoPortero(idFilosofo, true);

        portero.acquire();   // bloquea si ya hay maxSentados sentados
        boolean exito = false;
        try {
            monitor.tomarTenedores(idFilosofo);
            exito = true;
        } finally {
            // Pase lo que pase, ya no está esperando al portero (o entró o falló)
            setEsperandoPortero(idFilosofo, false);

            // Si falló al tomar tenedores (excepción), debemos liberar el permiso del portero
            // para no dejar un hueco "fantasma" ocupado.
            if (!exito) {
                portero.release();
            }
        }
    }

    /**
     * El filósofo deja de comer y se levanta de la mesa.
     * <p>
     * Libera primero los tenedores (Monitor) y luego libera su sitio en la mesa (Semáforo).
     * * @param idFilosofo Identificador del filósofo.
     */
    public void levantarse(final int idFilosofo) {
        validarFilosofo(idFilosofo);
        monitor.dejarTenedores(idFilosofo);
        portero.release(); // Libera un permiso, permitiendo entrar a otro
    }

    /**
     * Actualiza el estado de espera del portero de forma sincronizada.
     */
    private synchronized void setEsperandoPortero(final int idFilosofo, final boolean valor) {
        esperandoPortero[idFilosofo] = valor;
    }

    /**
     * Valida que el ID del filósofo esté dentro del rango permitido.
     */
    private void validarFilosofo(final int idFilosofo) {
        final int n = monitor.getNumFilosofos();
        if (idFilosofo < 0 || idFilosofo >= n) {
            throw new IllegalArgumentException(
                    "Índice de filósofo fuera de rango: " + idFilosofo
                    + " (debe estar entre 0 y " + (n - 1) + ")");
        }
    }
}
