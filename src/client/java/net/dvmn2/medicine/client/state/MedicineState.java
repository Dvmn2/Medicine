package net.dvmn2.medicine.client.state;

import net.dvmn2.medicine.client.network.StatePayload;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * The last state received from the server, plus the local on/off switch.
 * <p>
 * Visual state only: the server applies the real rules. The snapshot is replaced as a whole on the client thread
 * and read from the render thread, so it is published through a volatile reference. Switched off by
 * {@code /med off}, {@link #active()} answers {@code null} and nothing is drawn.
 */
public final class MedicineState {

    /** Number of body parts including the whole-body pseudo part. */
    public static final int PART_COUNT = 7;

    /** Most condition lines shown in the list. */
    public static final int MAX_LINES = 6;

    private static volatile Snapshot snapshot = Snapshot.EMPTY;
    private static volatile boolean enabled = true;

    private MedicineState() {
    }

    // ---------- Updates ----------

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /** Replaces the whole state and prepares everything the HUD needs, so rendering allocates nothing. */
    public static void replace(StatePayload payload) {
        int[] severity = new int[PART_COUNT];
        int[] rgb = new int[PART_COUNT];
        List<Line> lines = new ArrayList<>();
        for (StatePayload.Entry entry : payload.conditions()) {
            if (entry.severity() > severity[entry.part()]) {
                severity[entry.part()] = entry.severity();
                rgb[entry.part()] = entry.rgb();
            }
            if (lines.size() < MAX_LINES) {
                lines.add(new Line(Text.translatableWithFallback("medicine.condition." + entry.id(),
                        entry.id().replace('_', ' ')), entry.severity(), entry.rgb()));
            }
        }
        snapshot = new Snapshot(true, payload.satiety(), payload.hydration(), payload.energy(),
                payload.downedSeconds(), payload.downedTotalSeconds(), severity, rgb, lines,
                Math.max(0, payload.conditions().size() - lines.size()));
    }

    public static void clear() {
        snapshot = Snapshot.EMPTY;
    }

    // ---------- Queries ----------

    /** Returns true unless the mod was switched off with {@code /med off}. */
    public static boolean isEnabled() {
        return enabled;
    }

    /** Returns the snapshot to draw, or {@code null} when the mod is off or the server sent nothing yet. */
    public static Snapshot active() {
        Snapshot current = snapshot;
        return enabled && current.present() ? current : null;
    }

    /**
     * One line of the condition list.
     *
     * @param name     translated name
     * @param severity severity
     * @param rgb      color
     */
    public record Line(Text name, int severity, int rgb) {
    }

    /**
     * Immutable state to draw.
     *
     * @param present       false for the empty state
     * @param satiety       satiety meter, 0..100
     * @param hydration     hydration meter, 0..100
     * @param energy        energy meter, 0..100
     * @param downedSeconds bleed-out time left, 0 when conscious
     * @param downedTotal   full bleed-out time
     * @param partSeverity  highest severity per body part ordinal
     * @param partRgb       color of that condition per body part ordinal
     * @param lines         condition lines, at most {@link #MAX_LINES}
     * @param hiddenLines   conditions that did not fit into the list
     */
    public record Snapshot(boolean present, int satiety, int hydration, int energy, int downedSeconds,
                           int downedTotal, int[] partSeverity, int[] partRgb, List<Line> lines,
                           int hiddenLines) {

        private static final Snapshot EMPTY = new Snapshot(false, 0, 0, 0, 0, 0, new int[PART_COUNT],
                new int[PART_COUNT], List.of(), 0);

        /** Returns true if the player is unconscious. */
        public boolean isDowned() {
            return downedSeconds > 0;
        }
    }
}
