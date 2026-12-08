package net.dvmn2.medicine.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.dvmn2.medicine.client.MedicineConfig;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

/**
 * Client-side settings and emergency switch.
 * <pre>
 * /med off                 hide the body diagram, the meters and the unconscious screen
 * /med on                  show them again
 * /med status              show the current state
 * /med intensity &lt;0..100&gt;  darkening of the unconscious screen, percent
 * /med calm on|off         remove (on) or allow (off) every pulsing
 * /med scale &lt;1..3&gt;        size of the body diagram
 * </pre>
 * The switch only affects this client. The server keeps applying its rules either way.
 * <p>
 * The root is {@code med}, not {@code medicine}: that name belongs to the server plugin, and a client command
 * with the same root would swallow its sub-commands instead of passing them to the server.
 */
public final class MedicineClientCommand {

    private static final String ROOT = "med";
    private static final String ARG_PERCENT = "percent";
    private static final String ARG_SCALE = "scale";

    private MedicineClientCommand() {
    }

    /** Registers the command; call once from the client entrypoint. */
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal(ROOT)
                        .then(ClientCommandManager.literal("off").executes(ctx -> setEnabled(ctx, false)))
                        .then(ClientCommandManager.literal("on").executes(ctx -> setEnabled(ctx, true)))
                        .then(ClientCommandManager.literal("status").executes(MedicineClientCommand::status))
                        .then(ClientCommandManager.literal("intensity")
                                .then(ClientCommandManager.argument(ARG_PERCENT,
                                                IntegerArgumentType.integer(0, MedicineConfig.MAX_PERCENT))
                                        .executes(MedicineClientCommand::intensity)))
                        .then(ClientCommandManager.literal("calm")
                                .then(ClientCommandManager.literal("on").executes(ctx -> calm(ctx, true)))
                                .then(ClientCommandManager.literal("off").executes(ctx -> calm(ctx, false))))
                        .then(ClientCommandManager.literal("scale")
                                .then(ClientCommandManager.argument(ARG_SCALE,
                                                IntegerArgumentType.integer(MedicineConfig.MIN_SCALE,
                                                        MedicineConfig.MAX_SCALE))
                                        .executes(MedicineClientCommand::scale)))));
    }

    private static int setEnabled(CommandContext<FabricClientCommandSource> ctx, boolean enabled) {
        MedicineConfig.get().setEnabled(enabled);
        ctx.getSource().sendFeedback(Text.translatable(enabled ? "medicine.enabled" : "medicine.disabled"));
        return Command.SINGLE_SUCCESS;
    }

    private static int status(CommandContext<FabricClientCommandSource> ctx) {
        boolean enabled = MedicineConfig.get().enabled;
        ctx.getSource().sendFeedback(Text.translatable(enabled ? "medicine.status_on" : "medicine.status_off"));
        return Command.SINGLE_SUCCESS;
    }

    private static int intensity(CommandContext<FabricClientCommandSource> ctx) {
        int percent = IntegerArgumentType.getInteger(ctx, ARG_PERCENT);
        MedicineConfig.get().setIntensityPercent(percent);
        ctx.getSource().sendFeedback(Text.translatable("medicine.intensity", percent));
        return Command.SINGLE_SUCCESS;
    }

    private static int calm(CommandContext<FabricClientCommandSource> ctx, boolean calm) {
        MedicineConfig.get().setReduceFlashing(calm);
        ctx.getSource().sendFeedback(Text.translatable(calm ? "medicine.calm_on" : "medicine.calm_off"));
        return Command.SINGLE_SUCCESS;
    }

    private static int scale(CommandContext<FabricClientCommandSource> ctx) {
        int scale = IntegerArgumentType.getInteger(ctx, ARG_SCALE);
        MedicineConfig.get().setHudScale(scale);
        ctx.getSource().sendFeedback(Text.translatable("medicine.scale", scale));
        return Command.SINGLE_SUCCESS;
    }
}
