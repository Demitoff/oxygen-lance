import org.junit.jupiter.api.Test;
import ru.course.lance.model.LanceInput;
import ru.course.lance.model.LavalResult;
import ru.course.lance.service.LanceCalculationService;

import static org.junit.jupiter.api.Assertions.*;

class LanceCalculationServiceTest {
    private final LanceCalculationService service = new LanceCalculationService();

    @Test
    void betaKrForOxygenIsApproximately0528() {
        LanceInput in = new LanceInput(600, 1_000_000, 100_000, 300, 0.95, 4, 15, 50);
        LavalResult r = service.calculate(in);
        assertEquals(0.528, r.betaKr(), 0.002);
    }

    @Test
    void criticalModeWhenPressureRatioBelowCritical() {
        LanceInput in = new LanceInput(600, 1_000_000, 100_000, 300, 0.95, 4, 15, 50);
        assertTrue(service.calculate(in).criticalMode());
    }

    @Test
    void invalidPressureThrows() {
        LanceInput in = new LanceInput(600, 100_000, 200_000, 300, 0.95, 4, 15, 50);
        assertThrows(IllegalArgumentException.class, () -> service.calculate(in));
    }
}