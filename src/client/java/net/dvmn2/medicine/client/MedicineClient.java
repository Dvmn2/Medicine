package net.dvmn2.medicine.client;

import net.dvmn2.medicine.client.command.MedicineClientCommand;
import net.dvmn2.medicine.client.hud.BodyHud;
import net.dvmn2.medicine.client.hud.MeterHud;
import net.dvmn2.medicine.client.hud.UnconsciousOverlay;
import net.dvmn2.medicine.client.network.StatePayload;
import net.dvmn2.medicine.client.state.MedicineState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client entrypoint: registers the payload receiver, the HUD elements, the commands and the disconnect cleanup.
 */
public final class MedicineClient implements ClientModInitializer {

    public static final String MOD_ID = "medicine";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final AtomicBoolean PROTOCOL_MISMATCH_LOGGED = new AtomicBoolean();

    @Override
    public void onInitializeClient() {
        MedicineState.setEnabled(MedicineConfig.get().enabled);

        // Registering the receiver also tells the server (minecraft:register) that the mod is installed.
        PayloadTypeRegistry.playS2C().register(StatePayload.ID, StatePayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(StatePayload.ID, (payload, context) ->
                context.client().execute(() -> handlePayload(payload)));

        // Without this the state would leak into singleplayer or the next server.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MedicineState.clear());

        HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, vanilla -> (context, tickCounter) -> {
            if (!MeterHud.tryRender(context)) {
                vanilla.render(context, tickCounter);
            }
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.of(MOD_ID, "body"), new BodyHud());
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.of(MOD_ID, "unconscious"),
                new UnconsciousOverlay());

        MedicineClientCommand.register();
    }

    private static void handlePayload(StatePayload payload) {
        if (payload.protocol() != StatePayload.PROTOCOL) {
            if (PROTOCOL_MISMATCH_LOGGED.compareAndSet(false, true)) {
                LOGGER.warn("Ignoring {} packets: unsupported protocol (server is not compatible with this mod "
                        + "version, expected {})", StatePayload.ID.id(), StatePayload.PROTOCOL);
            }
            return;
        }
        MedicineState.replace(payload);
    }
}
