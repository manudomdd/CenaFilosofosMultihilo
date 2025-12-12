package es.iescamas.multihilo.monitor;

/**
 * Implementación de un Monitor para resolver el problema de la Cena de los Filósofos.
 * <p>
 * He optado por el <strong>algoritmo de los estados (Tanenbaum)</strong> en lugar de semáforos
 * individuales para simplificar la sincronización y evitar interbloqueos.
 * <p>
 * <strong>Invariante del diseño:</strong>
 * Garantizo que un filósofo solo pase al estado {@code COMIENDO} si verifica atómicamente
 * que ninguno de sus dos vecinos está comiendo actualmente.
 *
 * @see Runnable
 */
public final class MonitorFilosofos {

    /** Constante: El filósofo está pensando y no requiere recursos de la mesa. */
    public static final int PENSANDO   = 0;
    
    /** Constante: El filósofo ha solicitado comer y está esperando a que sus vecinos liberen los tenedores. */
    public static final int HAMBRIENTO = 1;
    
    /** Constante: El filósofo tiene ambos tenedores asignados y está en la sección crítica. */
    public static final int COMIENDO   = 2;

    /** Número total de filósofos en la mesa. */
    private final int n;

    /** * Array que almacena el estado actual de cada filósofo.
     * Es el recurso compartido principal protegido por el monitor.
     */
    private final int[] estado;

    /**
     * Array auxiliar para depuración y pruebas.
     * Permite rastrear qué ID de filósofo posee qué ID de tenedor.
     */
    private final int[] tenedorPoseedor;

    /**
     * Constructor del Monitor.
     * Inicializa la mesa estableciendo a todos los filósofos en estado PENSANDO
     * y marcando todos los tenedores como libres (-1).
     *
     * @param n El número de filósofos (y tenedores) que tendrá la cena.
     * @throws IllegalArgumentException Si el número de filósofos es menor o igual a 1.
     */
    public MonitorFilosofos(final int n) {
        if (n <= 1) {
            throw new IllegalArgumentException("Debe haber al menos dos filósofos para cenar.");
        }

        this.n = n;
        this.estado = new int[n];
        this.tenedorPoseedor = new int[n];

        for (int id = 0; id < n; id++) {
            estado[id] = PENSANDO;
            tenedorPoseedor[id] = -1; // -1 indica tenedor libre
        }
    }

    // -----------------------------------------------------------
    //  Cálculo de vecinos y tenedores (Topología Circular)
    // -----------------------------------------------------------

    /**
     * Calcula el índice del tenedor a la izquierda del filósofo.
     * Utiliza aritmética modular para manejar la circularidad de la mesa.
     */
    private int tenedorIzquierdo(int idFilosofo) {
        return (idFilosofo - 1 + n) % n;
    }

    /**
     * Calcula el índice del tenedor a la derecha del filósofo.
     */
    private int tenedorDerecho(int idFilosofo) {
        return idFilosofo; 
    }

    /**
     * Identifica al vecino sentado a la izquierda.
     * Fórmula: {@code (id - 1 + n) % n}.
     */
    private int vecinoIzquierdo(int idFilosofo) {
        return (idFilosofo - 1 + n) % n;
    }

    /**
     * Identifica al vecino sentado a la derecha.
     * Fórmula: {@code (id + 1) % n}.
     */
    private int vecinoDerecho(int idFilosofo) {
        return (idFilosofo + 1) % n;
    }

    // -----------------------------------------------------------
    //  Lógica principal de Sincronización
    // -----------------------------------------------------------

    /**
     * Método sincronizado que permite a un filósofo solicitar los tenedores.
     * <p>
     * <strong>Funcionamiento:</strong>
     * <ol>
     * <li>El filósofo declara su intención de comer (estado HAMBRIENTO).</li>
     * <li>Intenta adquirir los recursos verificando a sus vecinos.</li>
     * <li>Si no puede comer, se bloquea en un bucle {@code wait()}.</li>
     * </ol>
     * Utilizo un bucle {@code while} en lugar de un {@code if} para garantizar que,
     * tras despertar de la espera, el filósofo vuelva a verificar la condición,
     * protegiendo el sistema contra despertares espurios.
     *
     * @param idFilosofo Identificador del hilo que solicita comer.
     * @throws InterruptedException Si el hilo es interrumpido mientras espera en el monitor.
     */
    public synchronized void tomarTenedores(final int idFilosofo) throws InterruptedException {
        // 1. Declarar intención de comer
        estado[idFilosofo] = HAMBRIENTO;
        
        // 2. Verificar si es posible comer ahora mismo
        intentarComer(idFilosofo);

        // 3. Bloqueo condicional: Mientras no se haya conseguido el estado COMIENDO, esperar.
        // Invariante de sincronización: Solo se sale del bucle si estado == COMIENDO.
        while (estado[idFilosofo] != COMIENDO) {
            wait(); // Libera el lock y pone el hilo en estado WAITING
        }
    }

    /**
     * Método sincronizado para liberar los recursos tras terminar de comer.
     * <p>
     * Además de cambiar el estado a PENSANDO, este método es crucial para la
     * <strong>vivacidad (liveness)</strong> del sistema: invoca a {@code intentarComer()}
     * para los vecinos adyacentes y notifica a todos los hilos esperando.
     * Esto asegura que si un vecino estaba bloqueado esperando estos tenedores,
     * pueda despertar y proceder a comer.
     *
     * @param idFilosofo Identificador del filósofo que libera los tenedores.
     */
    public synchronized void dejarTenedores(final int idFilosofo) {

        // 1. Soltar tenedores físicamente (para debug)
        liberarTenedor(tenedorIzquierdo(idFilosofo));
        liberarTenedor(tenedorDerecho(idFilosofo));

        // 2. Cambiar estado a PENSANDO
        estado[idFilosofo] = PENSANDO;

        // 3. Despertar vecinos: Comprobar si el vecino izquierdo o derecho pueden comer ahora
        // al haber liberado yo los recursos.
        intentarComer(vecinoIzquierdo(idFilosofo));
        intentarComer(vecinoDerecho(idFilosofo));

        // 4. Notificar a todos los hilos esperando en wait() para que re-evalúen su condición.
        notifyAll();
    }

    /**
     * Método auxiliar (privado) que verifica la condición lógica de comer.
     * <p>
     * Implementa la regla central del algoritmo: Un filósofo pasa a {@code COMIENDO}
     * sí y solo sí él está {@code HAMBRIENTO} y sus dos vecinos <strong>NO</strong>
     * están comiendo.
     *
     * @param idFilosofo El filósofo para el cual se verifica la disponibilidad de tenedores.
     */
    private void intentarComer(final int idFilosofo) {

        if (estado[idFilosofo] == HAMBRIENTO &&
            estado[vecinoIzquierdo(idFilosofo)] != COMIENDO &&
            estado[vecinoDerecho(idFilosofo)] != COMIENDO) {

            estado[idFilosofo] = COMIENDO;

            // Actualizar array de debug
            ocuparTenedor(tenedorIzquierdo(idFilosofo), idFilosofo);
            ocuparTenedor(tenedorDerecho(idFilosofo), idFilosofo);
        }
    }

    // -----------------------------------------------------------
    // Gestión auxiliar de tenedores (Para Debug/Pruebas)
    // -----------------------------------------------------------

    private void ocuparTenedor(final int idTenedor, final int idFilosofo) {
        tenedorPoseedor[idTenedor] = idFilosofo;
    }

    private void liberarTenedor(final int idTenedor) {
        tenedorPoseedor[idTenedor] = -1;
    }

    // -----------------------------------------------------------
    // Getters de consulta (Synchronized para lectura consistente)
    // -----------------------------------------------------------

    /**
     * Consulta el estado actual de un filósofo de manera segura (hilo-segura).
     * @param idFilosofo ID del filósofo.
     * @return El estado actual (0=PENSANDO, 1=HAMBRIENTO, 2=COMIENDO).
     */
    public synchronized int getEstado(final int idFilosofo) {
        return estado[idFilosofo];
    }

    /**
     * Consulta quién posee un tenedor específico. Útil para tests unitarios.
     * @param idTenedor ID del tenedor.
     * @return El ID del filósofo que lo tiene, o -1 si está libre.
     */
    public synchronized int getPoseedorTenedor(final int idTenedor) {
        return tenedorPoseedor[idTenedor];
    }

    /**
     * Devuelve el número total de filósofos configurados en la mesa.
     * @return Número entero de comensales.
     */
    public int getNumFilosofos() {
        return n;
    }
}
