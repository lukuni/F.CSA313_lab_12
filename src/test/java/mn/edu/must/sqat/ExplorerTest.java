package mn.edu.must.sqat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Хэсэг C: мини bounded model checker.
 * Гүн 0..5 хүртэлх БҮХ event-дарааллыг 3 өөр эхлэлээс ажиллуулж,
 * дараалал бүрийн эцэст I1-I3 инвариантыг шалгана.
 * Гүнийг өсгөж хайдаг тул (iterative deepening) эхний олдсон зөрчил = хамгийн богино.
 */
class ExplorerTest {

    static final String[] EVENTS = {"insertCoin", "ejectCoin", "turnCrank", "refill(2)"};
    static final int[] INITIAL = {0, 1, 3};
    static final int MAX_DEPTH = 5;

    static void apply(GumballMachine m, int e) {
        switch (e) {
            case 0 -> m.insertCoin();
            case 1 -> m.ejectCoin();
            case 2 -> m.turnCrank();
            case 3 -> m.refill(2);
            default -> throw new IllegalArgumentException();
        }
    }

    /** Зөрчигдсөн инвариантын нэр, эсвэл null (зөрчилгүй). */
    static String violated(GumballMachine m) {
        if (!(m.getGumballs() >= 0)) return "I1 (gumballs >= 0)";
        if ((m.getState() == GumballMachine.State.SOLD_OUT) != (m.getGumballs() == 0))
            return "I2 (SOLD_OUT <=> gumballs == 0)";
        if (m.hasCoin() != (m.getState() == GumballMachine.State.READY))
            return "I3 (hasCoin <=> READY)";
        return null;
    }

    @Test
    void allSequencesUpToDepth5SatisfyInvariants() {
        int checked = 0;
        int violations = 0;
        String shortest = null;

        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            int total = (int) Math.pow(EVENTS.length, depth);
            for (int init : INITIAL) {
                for (int code = 0; code < total; code++) {
                    // code-ийг 4-тын тооллын системд задалж дараалал гаргана
                    int[] seq = new int[depth];
                    int c = code;
                    for (int i = depth - 1; i >= 0; i--) { seq[i] = c % EVENTS.length; c /= EVENTS.length; }

                    GumballMachine m = new GumballMachine(init);
                    for (int e : seq) apply(m, e);
                    checked++;

                    String bad = violated(m);
                    if (bad != null) {
                        violations++;
                        if (shortest == null) {
                            shortest = describe(init, seq, bad, m);
                        }
                    }
                }
            }
        }

        System.out.println("=== Bounded model checker (гүн 0.." + MAX_DEPTH + ") ===");
        System.out.println("Шалгасан дараалал (хоосон орсон): " + checked);
        System.out.println("Шалгасан дараалал (хоосонгүй):   " + (checked - INITIAL.length));
        System.out.println("Зөрчилтэй дараалал:              " + violations);
        if (shortest != null) {
            System.out.println("Хамгийн богино сөрөг жишээ:      " + shortest);
        } else {
            System.out.println("Гүн " + MAX_DEPTH + " хүртэл зөрчилгүй.");
        }

        assertEquals(4095, checked, "Бүх дарааллыг шалгаагүй байна");
        assertEquals(0, violations, "Инвариант зөрчигдлөө. Хамгийн богино сөрөг жишээ: " + shortest);
    }

    static String describe(int init, int[] seq, String bad, GumballMachine m) {
        List<String> names = new ArrayList<>();
        for (int e : seq) names.add(EVENTS[e]);
        return "эхний бохь=" + init + ", дараалал=" + names + ", зөрчил=" + bad
                + " [төлөв=" + m.getState() + ", hasCoin=" + m.hasCoin()
                + ", gumballs=" + m.getGumballs() + "]";
    }
}
