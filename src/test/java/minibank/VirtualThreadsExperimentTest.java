package minibank;

import bank.application.VirtualThreadsExperiment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VirtualThreadsExperimentTest {
    @Test
    void runsTheSameTasksOnBothExecutors() throws Exception {
        VirtualThreadsExperiment.Comparison comparison =
                new VirtualThreadsExperiment().run(400, 5, 4);

        assertEquals(400, comparison.fixedPool().tasks());
        assertEquals(400, comparison.fixedPool().completedTasks());
        assertTrue(comparison.fixedPool().allCompleted());

        assertEquals(400, comparison.virtualThreads().tasks());
        assertEquals(400, comparison.virtualThreads().completedTasks());
        assertTrue(comparison.virtualThreads().allCompleted());

        // The fixed pool can overlap only 4 waits, while virtual threads overlap all 400.
        // The margin is large (hundreds of ms vs. a few ms), so this assertion is stable.
        assertTrue(comparison.virtualThreads().elapsedMs() < comparison.fixedPool().elapsedMs(),
                "virtual threads should hide blocking waits better than a 4-thread fixed pool");
    }

    @Test
    void rejectsInvalidExperimentParameters() {
        VirtualThreadsExperiment experiment = new VirtualThreadsExperiment();

        assertThrows(IllegalArgumentException.class, () -> experiment.run(0, 5, 4));
        assertThrows(IllegalArgumentException.class, () -> experiment.run(10, -1, 4));
        assertThrows(IllegalArgumentException.class, () -> experiment.run(10, 5, 0));
    }
}
