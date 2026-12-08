package net.dvmn2.medicine.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fail-safe for render hooks. A hook that throws is logged once and then switched off for the rest of the
 * session, so a Minecraft or mod incompatibility cannot crash the client every frame.
 * <p>
 * Usage in a hook: skip if {@link #isDisabled}, wrap the body in {@code try/catch (RuntimeException)} and call
 * {@link #fail} from the catch.
 */
public final class FeatureGuard {

    /** Independently switched-off parts of the mod. */
    public enum Feature {
        BODY_HUD,
        METERS,
        OVERLAY
    }

    private static final Set<Feature> DISABLED = ConcurrentHashMap.newKeySet();

    private FeatureGuard() {
    }

    public static boolean isDisabled(Feature feature) {
        return DISABLED.contains(feature);
    }

    /** Switches the feature off and logs the cause the first time. */
    public static void fail(Feature feature, RuntimeException cause) {
        if (DISABLED.add(feature)) {
            MedicineClient.LOGGER.error("Feature {} failed and is disabled until restart", feature, cause);
        }
    }
}
