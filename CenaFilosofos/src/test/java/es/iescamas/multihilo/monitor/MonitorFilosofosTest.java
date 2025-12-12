package es.iescamas.multihilo.monitor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Clase de pruebas unitarias para verificar la robustez y corrección del Monitor.
 * <p>
 * Verifica las tres condiciones fundamentales del problema:
 * 1. Exclusión Mutua (seguridad).
 * 2. Ausencia de Deadlock (progreso).
 * 3. Correcta gestión de recursos (tenedores).
 */
class MonitorFilosofosTest {

    private MonitorFilosofos monitor;

    @BeforeEach
    void setUp() {
        // Se reinicia el monitor con 5 filósofos antes de cada test para garantizar aislamiento.
        monitor = new MonitorFilosofos(5);
    }

    // ============================================================
    // TEST DE INICIALIZACIÓN
    // ============================================================

    @Test
    @DisplayName("Todos los filósofos empiezan pensando y los tenedores están libres")
    void testInicializacion() {
        for (int i = 0; i < monitor.getNumFilosofos(); i++) {
            // Invariante inicial: Nadie come, nadie tiene tenedores.
            assertEquals(MonitorFilosofos.PENSANDO, monitor.getEstado(i), 
                "El estado inicial del filósofo " + i + " debe ser PENSANDO");
            assertEquals(-1, monitor.getPoseedorTenedor(i), 
                "El tenedor " + i + " debería estar libre al inicio (-1)");
        }
    }

    @Test
    @DisplayName("Constructor lanza excepción si n <= 1")
    void testConstructorInvalido() {
        // Prueba de robustez: evita configuraciones imposibles.
        assertThrows(IllegalArgumentException.class, () -> new MonitorFilosofos(1));
    }

    // ============================================================
    // TEST LÓGICA TOMAR Y DEJAR TENEDORES
    // ============================================================

    @Test
    @DisplayName("Un filósofo puede tomar tenedores si sus vecinos no comen")
    void testTomarTenedoresSinConflicto() throws InterruptedException {
        // Simulamos un hilo que intenta comer sin competencia
        Thread t = new Thread(() -> {
            try {
                monitor.tomarTenedores(0);
            } catch (InterruptedException ignored) {}
        });
        t.start();
        t.join(200); // Esperamos a que el hilo termine su acción

        // Verificamos que el estado ha cambiado a COMIENDO
        assertEquals(MonitorFilosofos.COMIENDO, monitor.getEstado(0));
        
        // Verificamos la posesión física de los recursos (tenedor der e izq)
        assertEquals(0, monitor.getPoseedorTenedor(0), "Tenedor derecho debe ser del filósofo 0");
        assertEquals(0, monitor.getPoseedorTenedor(4), "Tenedor izquierdo debe ser del filósofo 0");
    }

    @Test
    @DisplayName("Al dejar los tenedores se liberan y el estado vuelve a PENSANDO")
    void testDejarTenedores() throws InterruptedException {
        // Preparación: El filósofo coge los tenedores
        monitor.tomarTenedores(0);
        assertEquals(MonitorFilosofos.COMIENDO, monitor.getEstado(0));

        // Acción: Los suelta
        monitor.dejarTenedores(0);
        
        // Verificación: Recursos liberados
        assertEquals(MonitorFilosofos.PENSANDO, monitor.getEstado(0));
        assertEquals(-1, monitor.getPoseedorTenedor(0));
        assertEquals(-1, monitor.getPoseedorTenedor(4));
    }

    // ============================================================
    // TEST EXCLUSIÓN MUTUA ENTRE VECINOS (CRÍTICO)
    // ============================================================

    @Test
    @DisplayName("Dos vecinos no pueden comer al mismo tiempo")
    void testVecinosNoComenSimultaneamente() throws InterruptedException {
        // CountDownLatch sirve para sincronizar el inicio exacto de los dos hilos
        // y forzar la condición de carrera (race condition).
        CountDownLatch latch = new CountDownLatch(2);

        Thread t0 = new Thread(() -> {
            try {
                latch.countDown(); // Aviso que estoy listo
                latch.await();     // Espero al otro hilo para arrancar a la vez
                monitor.tomarTenedores(0);
            } catch (Exception ignored) {}
        });

        Thread t1 = new Thread(() -> {
            try {
                latch.countDown();
                latch.await();
                monitor.tomarTenedores(1);
            } catch (Exception ignored) {}
        });

        t0.start();
        t1.start();

        // Damos un tiempo prudencial para que ocurra el conflicto
        TimeUnit.MILLISECONDS.sleep(300);

        boolean f0Come = monitor.getEstado(0) == MonitorFilosofos.COMIENDO;
        boolean f1Come = monitor.getEstado(1) == MonitorFilosofos.COMIENDO;

        // INVARIANTE: Es imposible que f0 y f1 sean true a la vez.
        assertFalse(f0Come && f1Come, "FALLO DE SEGURIDAD: Dos vecinos están comiendo simultáneamente");
    }

    // ============================================================
    // TEST PROGRESO DE VECINOS
    // ============================================================

    @Test
    @DisplayName("Si un filósofo deja de comer, su vecino puede comer")
    void testProgresoVecino() throws InterruptedException {
        // 1. Filósofo 0 empieza a comer
        monitor.tomarTenedores(0);
        assertEquals(MonitorFilosofos.COMIENDO, monitor.getEstado(0));

        // 2. Filósofo 1 intenta comer en hilo separado (se debe bloquear en wait())
        Thread t1 = new Thread(() -> {
            try {
                monitor.tomarTenedores(1);
            } catch (InterruptedException ignored) {}
        });
        t1.start();

        Thread.sleep(200);
        // 3. Verificamos el bloqueo: Mientras 0 come, 1 NO puede comer
        assertNotEquals(MonitorFilosofos.COMIENDO, monitor.getEstado(1));

        // 4. Filósofo 0 libera recursos (esto debe lanzar notifyAll)
        monitor.dejarTenedores(0);
        Thread.sleep(200);

        // 5. Verificamos reactivación: Ahora 1 debería haber despertado y estar comiendo
        assertEquals(MonitorFilosofos.COMIENDO, monitor.getEstado(1));
    }

    // ============================================================
    // TEST LÍMITE
    // ============================================================

    @Test
    @DisplayName("Verifica que los tenedores se asignan correctamente (circularidad implícita)")
    void testCircularidadPublica() throws InterruptedException {
        int last = monitor.getNumFilosofos() - 1; // El último filósofo (ej: 4)

        // El último filósofo toma tenedores
        monitor.tomarTenedores(last);

        // Verifica que toma su derecho (4) y su izquierdo (0) -> Circularidad
        assertEquals(last, monitor.getPoseedorTenedor(last), "Tenedor derecho del último filósofo");
        assertEquals(last, monitor.getPoseedorTenedor((last - 1 + monitor.getNumFilosofos()) % monitor.getNumFilosofos()), "Tenedor izquierdo del último filósofo");

        monitor.dejarTenedores(last);
    }
}
