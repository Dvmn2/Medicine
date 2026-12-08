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
 * Draws a body diagram in the bottom left corner, coloured by the injuries of every body part, and the list of
 * conditions next to it. Visual only.
 */
public final class BodyHud implements HudElement {

    /** Rectangles of the diagram in units: x, y, width, height. Index = body part ordinal. */
    private static final int[][] PARTS = {
            {4, 0, 4, 4},    // head
            {3, 5, 6, 8},    // torso
            {10, 5, 2, 8},   // left arm (the character's left is the viewer's right)
            {0, 5, 2, 8},    // right arm
            {7, 14, 2, 8},   // left leg
            {3, 14, 2, 8},   // right leg
    };
    private static final int WHOLE_BODY = 6;
    private static final int FIGURE_WIDTH = 12;
    private static final int FIGURE_HEIGHT = 22;

    private static final int MARGIN = 6;
    private static final int LIST_GAP = 6;
    private static final int LINE_HEIGHT = 11;
    private static final int SWATCH = 6;
    private static final int SWATCH_TEXT_GAP = 3;

    private static final int HEALTHY_RGB = 0x55AA55;
    private static final int SEVERE = 3;
    private static final int ALPHA_SHIFT = 24;
    private static final int OPAQUE = 0xFF;
    private static final int BASE_ALPHA = 0xC0;
    private static final long PULSE_PERIOD_MS = 1000L;
    private static final double PULSE_DEPTH = 0.35;
    private static final int TEXT_COLOR = 0xFFE0E0E0;

    @Override
    public void render(DrawContext context, RenderTickCounter tickCounter) {
        MedicineState.Snapshot state = MedicineState.active();
        MedicineConfig config = MedicineConfig.get();
        boolean hidden = state == null || !config.showBody || state.isDowned()
                || FeatureGuard.isDisabled(FeatureGuard.Feature.BODY_HUD);
        if (hidden) {
            return;
        }
        try {
            draw(context, state, config);
        } catch (RuntimeException ex) {
            FeatureGuard.fail(FeatureGuard.Feature.BODY_HUD, ex);
        }
    }

    private void draw(DrawContext context, MedicineState.Snapshot state, MedicineConfig config) {
        int scale = config.hudScale;
        int originX = MARGIN;
        int originY = context.getScaledWindowHeight() - MARGIN - FIGURE_HEIGHT * scale;
        double pulse = pulse(config.reduceFlashing);
        for (int part = 0; part < PARTS.length; part++) {
            int[] r = PARTS[part];
            int x = originX + r[0] * scale;
            int y = originY + r[1] * scale;
            context.fill(x, y, x + r[2] * scale, y + r[3] * scale, partColor(state, part, pulse));
        }
        if (state.partSeverity()[WHOLE_BODY] > 0) {
            frame(context, originX, originY, FIGURE_WIDTH * scale, FIGURE_HEIGHT * scale,
                    partColor(state, WHOLE_BODY, pulse));
        }
        drawList(context, state, originX + FIGURE_WIDTH * scale + LIST_GAP, originY, scale);
    }

    private void drawList(DrawContext context, MedicineState.Snapshot state, int x, int top, int scale) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int total = state.lines().size() + (state.hiddenLines() > 0 ? 1 : 0);
        int y = top + FIGURE_HEIGHT * scale - total * LINE_HEIGHT;
        for (MedicineState.Line line : state.lines()) {
            context.fill(x, y + 1, x + SWATCH, y + 1 + SWATCH, argb(OPAQUE, line.rgb()));
            Text text = Text.empty().append(line.name()).append(" " + line.severity());
            context.drawTextWithShadow(font, text, x + SWATCH + SWATCH_TEXT_GAP, y, TEXT_COLOR);
            y += LINE_HEIGHT;
        }
        if (state.hiddenLines() > 0) {
            context.drawTextWithShadow(font, Text.translatable("medicine.hud.more", state.hiddenLines()),
                    x + SWATCH + SWATCH_TEXT_GAP, y, TEXT_COLOR);
        }
    }

    private static void frame(DrawContext context, int x, int y, int width, int height, int color) {
        context.fill(x - 1, y - 1, x + width + 1, y, color);
        context.fill(x - 1, y + height, x + width + 1, y + height + 1, color);
        context.fill(x - 1, y, x, y + height, color);
        context.fill(x + width, y, x + width + 1, y + height, color);
    }

    private static int partColor(MedicineState.Snapshot state, int part, double pulse) {
        int severity = state.partSeverity()[part];
        if (severity == 0) {
            return argb(BASE_ALPHA, HEALTHY_RGB);
        }
        int alpha = severity >= SEVERE ? (int) (OPAQUE * pulse) : OPAQUE;
        return argb(alpha, state.partRgb()[part]);
    }

    /** Returns 1 for a steady diagram; otherwise a slow wave between {@code 1 - PULSE_DEPTH} and 1. */
    private static double pulse(boolean reduceFlashing) {
        if (reduceFlashing) {
            return 1.0;
        }
        double phase = (Util.getMeasuringTimeMs() % PULSE_PERIOD_MS) / (double) PULSE_PERIOD_MS;
        return 1.0 - PULSE_DEPTH * (0.5 + 0.5 * Math.sin(phase * 2 * Math.PI));
    }

    private static int argb(int alpha, int rgb) {
        return (alpha << ALPHA_SHIFT) | rgb;
    }
}
