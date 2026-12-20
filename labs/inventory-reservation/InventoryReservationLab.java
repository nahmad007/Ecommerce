import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

/**
 * AI-assisted, illustrative single-process inventory reservation learning lab.
 * No proprietary data, product APIs or external dependencies.
 */
public class InventoryReservationLab {
    record Reservation(int quantity, boolean accepted, boolean released) {}

    static final class ReservationService {
        private int available;
        private final Map<String, Reservation> decisions = new HashMap<>();

        ReservationService(int initialStock) {
            if (initialStock < 0) throw new IllegalArgumentException("Negative stock");
            this.available = initialStock;
        }

        synchronized boolean reserve(String id, int quantity) {
            Objects.requireNonNull(id, "reservation id");
            if (id.isBlank() || quantity <= 0) {
                throw new IllegalArgumentException("Invalid reservation request");
            }
            Reservation existing = decisions.get(id);
            if (existing != null) {
                if (existing.quantity() != quantity) {
                    throw new IllegalArgumentException("Key reused with different quantity");
                }
                // Replay the initial decision, even after release. A new hold needs a new ID.
                return existing.accepted();
            }
            boolean accepted = available >= quantity;
            if (accepted) available -= quantity;
            decisions.put(id, new Reservation(quantity, accepted, false));
            return accepted;
        }

        synchronized boolean release(String id) {
            Reservation existing = decisions.get(id);
            if (existing == null || !existing.accepted()) return false;
            if (!existing.released()) {
                available += existing.quantity();
                decisions.put(id, new Reservation(existing.quantity(), true, true));
            }
            return true;
        }

        synchronized int available() {
            return available;
        }
    }

    static void check(boolean expression, String description) {
        if (!expression) throw new AssertionError(description);
    }

    public static void main(String[] args) throws Exception {
        ReservationService service = new ReservationService(10);
        check(service.reserve("r1", 4), "First reservation succeeds");
        check(service.reserve("r1", 4), "Duplicate returns prior decision");
        check(service.available() == 6, "Duplicate does not reduce availability");
        check(!service.reserve("r2", 7), "Insufficient stock is rejected");
        check(service.release("r1"), "Release succeeds");
        check(service.release("r1"), "Duplicate release is idempotent");
        check(service.available() == 10, "Release restores stock only once");
        check(!service.reserve("r2", 7), "Rejected request replays original decision");
        check(service.reserve("r1", 4), "Released key replays initial decision");
        check(service.available() == 10, "Replayed key does not create a new hold");

        boolean conflictRejected = false;
        try {
            service.reserve("r1", 5);
        } catch (IllegalArgumentException expected) {
            conflictRejected = true;
        }
        check(conflictRejected, "Conflicting key reuse is rejected");

        ReservationService contested = new ReservationService(25);
        List<Callable<Boolean>> requests = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            String id = "contender-" + i;
            requests.add(() -> contested.reserve(id, 1));
        }
        int successes = 0;
        try (var executor = Executors.newFixedThreadPool(12)) {
            for (var result : executor.invokeAll(requests)) {
                if (result.get()) successes++;
            }
        }
        check(successes == 25, "Exactly 25 of 80 unique requests succeed");
        check(contested.available() == 0, "No overselling or negative stock");
        System.out.println("PASS: sequential invariants, idempotency, key conflict and concurrency.");
        System.out.println("Accepted reservations: " + successes + "/80; remaining stock: "
                + contested.available());
    }
}
