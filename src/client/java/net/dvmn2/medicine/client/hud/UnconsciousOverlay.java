package net.dvmn2.medicine.client.hud;

import net.dvmn2.medicine.client.FeatureGuard;
import net.dvmn2.medicine.client.MedicineConfig;
import net.dvmn2.medicine.client.state.MedicineState;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/**
 * Darkens the screen while the player is unconscious and shows the time left before death. Visual only.
 */
public final class UnconsciousOverlay implements HudElement {

    private static final double MAX_DARKNESS = 0.85;
    private static final double PULSE_DEPTH = 0.07;
    private static final long PULSE_PERIOD_MS = 2000L;
    private static final int ALPHA_SHIFT = 24;
    private static final int OPAQUE = 0xFF;
    private static final int PERCENT = 100;

    private static final int TITLE_OFFSET = -24;
    private static final int TIMER_OFFSET = -8;
    private static final int HELP_OFFSET = 24;
    private static final int BAR_OFFSET = 8;
    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 4;
    private static final int TITLE_COLOR = 0xFFFF5555;
    private static final int TEXT_COLOR = 0xFFE0E0E0;
    private static final int BAR_BACKGROUND = 0x80000000;
    private static final int BAR_COLOR = 0xFFAA0000;

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        MedicineState.Snapshot state = MedicineState.active();
        if (state == null || !state.isDowned() || FeatureGuard.isDisabled(FeatureGuard.Feature.OVERLAY)) {
            return;
        }
        try {
            draw(context, state, MedicineConfig.get());
        } catch (RuntimeException ex) {
            FeatureGuard.fail(FeatureGuard.Feature.OVERLAY, ex);
        }
    }

    private void draw(DrawContext context, MedicineState.Snapshot state, MedicineConfig config) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        double darkness = MAX_DARKNESS * config.intensityPercent / PERCENT;
        if (!config.reduceFlashing) {
            double phase = (Util.getMeasuringTimeMs() % PULSE_PERIOD_MS) / (double) PULSE_PERIOD_MS;
            darkness = Math.min(MAX_DARKNESS, darkness + PULSE_DEPTH * Math.sin(phase * 2 * Math.PI) * darkness);
        }
        int alpha = (int) Math.round(OPAQUE * darkness);
        if (alpha > 0) {
            context.fill(0, 0, width, height, alpha << ALPHA_SHIFT);
        }
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int centerX = width / 2;
        int centerY = height / 2;
        context.drawCenteredTextWithShadow(font, Text.translatable("medicine.hud.unconscious"), centerX,
                centerY + TITLE_OFFSET, TITLE_COLOR);
        context.drawCenteredTextWithShadow(font, Text.translatable("medicine.hud.bleedout", state.downedSeconds()),
                centerX, centerY + TIMER_OFFSET, TEXT_COLOR);
        drawBar(context, state, centerX - BAR_WIDTH / 2, centerY + BAR_OFFSET);
        context.drawCenteredTextWithShadow(font, Text.translatable("medicine.hud.help"), centerX,
                centerY + HELP_OFFSET, TEXT_COLOR);
    }

    private void drawBar(DrawContext context, MedicineState.Snapshot state, int x, int y) {
        context.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, BAR_BACKGROUND);
        if (state.downedTotal() > 0) {
            float fraction = Math.min(1.0f, state.downedSeconds() / (float) state.downedTotal());
            int filled = Math.round(BAR_WIDTH * fraction);
            if (filled > 0) {
                context.fill(x, y, x + filled, y + BAR_HEIGHT, BAR_COLOR);
            }
        }
    }
}
