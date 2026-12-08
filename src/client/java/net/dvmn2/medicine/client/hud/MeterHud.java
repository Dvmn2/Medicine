package net.dvmn2.medicine.client.hud;

import net.dvmn2.medicine.client.FeatureGuard;
import net.dvmn2.medicine.client.MedicineConfig;
import net.dvmn2.medicine.client.state.MedicineState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

/**
 * Draws the satiety, hydration and energy meters where the vanilla food bar is. Visual only.
 */
public final class MeterHud {

    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 3;
    private static final int BAR_STEP = 4;
    private static final int LEFT_OFFSET = 10;
    private static final int BOTTOM_OFFSET = 39;
    private static final int FULL = 100;

    private static final int BACKGROUND = 0x80000000;
    private static final int SATIETY_COLOR = 0xFFC8A02A;
    private static final int HYDRATION_COLOR = 0xFF3A8FD9;
    private static final int ENERGY_COLOR = 0xFF8A6FD9;

    private MeterHud() {
    }

    /**
     * Returns true if the meters replace the food bar for this frame; the caller then skips the vanilla bar.
     * A failed draw switches the feature off and gives the vanilla bar back.
     */
    public static boolean tryRender(DrawContext context) {
        MedicineState.Snapshot state = MedicineState.active();
        boolean skipped = state == null || !MedicineConfig.get().replaceFoodBar
                || FeatureGuard.isDisabled(FeatureGuard.Feature.METERS);
        if (skipped) {
            return false;
        }
        try {
            draw(context, state);
        } catch (RuntimeException ex) {
            FeatureGuard.fail(FeatureGuard.Feature.METERS, ex);
            return false;
        }
        return true;
    }

    private static void draw(DrawContext context, MedicineState.Snapshot state) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean hasBars = client.interactionManager != null && client.interactionManager.hasStatusBars();
        boolean riding = client.player != null && client.player.getVehicle() instanceof LivingEntity;
        if (!hasBars || riding) {
            return;
        }
        int x = context.getScaledWindowWidth() / 2 + LEFT_OFFSET;
        int y = context.getScaledWindowHeight() - BOTTOM_OFFSET;
        bar(context, x, y, state.satiety(), SATIETY_COLOR);
        bar(context, x, y + BAR_STEP, state.hydration(), HYDRATION_COLOR);
        bar(context, x, y + 2 * BAR_STEP, state.energy(), ENERGY_COLOR);
    }

    private static void bar(DrawContext context, int x, int y, int value, int color) {
        context.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, BACKGROUND);
        int width = Math.round(BAR_WIDTH * Math.min(value, FULL) / (float) FULL);
        if (width > 0) {
            context.fill(x, y, x + width, y + BAR_HEIGHT, color);
        }
    }
}
