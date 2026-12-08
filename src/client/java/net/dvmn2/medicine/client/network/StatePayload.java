package net.dvmn2.medicine.client.network;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * S2C {@code dvmn2:med_state} from the MedicinePlugin: the full visual state of the player.
 * <pre>
 * VarInt  protocol            (must equal {@link #PROTOCOL})
 * VarInt  satiety             0..100
 * VarInt  hydration           0..100
 * VarInt  energy              0..100
 * VarInt  downedSeconds       0 when conscious, otherwise the bleed-out time left, seconds
 * VarInt  downedTotalSeconds  full bleed-out time, seconds; 0 when conscious
 * VarInt  count               0..{@value #MAX_CONDITIONS}
 * count times:
 *   String  id                condition id, max {@value #MAX_ID_LENGTH} characters, [a-z0-9_]
 *   VarInt  part              0 head, 1 torso, 2 left arm, 3 right arm, 4 left leg, 5 right leg, 6 whole body
 *   VarInt  severity          1..{@value #MAX_SEVERITY}
 *   VarInt  rgb               0xRRGGBB
 * </pre>
 * Decoding never throws: a packet with another protocol or a broken body is decoded to a payload with
 * {@link #REJECTED} protocol, which the receiver ignores. Throwing would disconnect the player.
 *
 * @param protocol           wire format version, or {@link #REJECTED}
 * @param satiety            satiety meter, 0..100
 * @param hydration          hydration meter, 0..100
 * @param energy             energy meter, 0..100
 * @param downedSeconds      bleed-out time left, 0 when conscious
 * @param downedTotalSeconds full bleed-out time, 0 when conscious
 * @param conditions         conditions to show
 */
public record StatePayload(int protocol, int satiety, int hydration, int energy, int downedSeconds,
                           int downedTotalSeconds, List<Entry> conditions) implements CustomPayload {

    /**
     * One condition on the wire.
     *
     * @param id       condition id
     * @param part     body part ordinal, 0..{@value #PART_COUNT_MINUS_ONE}
     * @param severity severity
     * @param rgb      HUD color
     */
    public record Entry(String id, int part, int severity, int rgb) {
    }

    public static final CustomPayload.Id<StatePayload> ID =
            new CustomPayload.Id<>(Identifier.of("dvmn2", "med_state"));

    /** Wire format version this mod understands. */
    public static final int PROTOCOL = 1;

    /** Protocol value of a payload that could not be decoded; never a valid protocol. */
    public static final int REJECTED = 0;

    public static final int MAX_CONDITIONS = 32;
    public static final int MAX_ID_LENGTH = 32;
    public static final int MAX_SEVERITY = 9;
    public static final int PART_COUNT_MINUS_ONE = 6;
    public static final int MAX_METER = 100;
    public static final int MAX_SECONDS = 86_400;
    public static final int MAX_RGB = 0xFFFFFF;

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]{1," + MAX_ID_LENGTH + "}");

    public static final PacketCodec<PacketByteBuf, StatePayload> CODEC =
            PacketCodec.of(StatePayload::write, StatePayload::read);

    public StatePayload {
        conditions = List.copyOf(conditions);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    private void write(PacketByteBuf buf) {
        buf.writeVarInt(protocol);
        buf.writeVarInt(satiety);
        buf.writeVarInt(hydration);
        buf.writeVarInt(energy);
        buf.writeVarInt(downedSeconds);
        buf.writeVarInt(downedTotalSeconds);
        buf.writeVarInt(conditions.size());
        for (Entry entry : conditions) {
            buf.writeString(entry.id());
            buf.writeVarInt(entry.part());
            buf.writeVarInt(entry.severity());
            buf.writeVarInt(entry.rgb());
        }
    }

    private static StatePayload read(PacketByteBuf buf) {
        try {
            if (buf.readVarInt() != PROTOCOL) {
                return reject(buf);
            }
            int satiety = clamp(buf.readVarInt(), 0, MAX_METER);
            int hydration = clamp(buf.readVarInt(), 0, MAX_METER);
            int energy = clamp(buf.readVarInt(), 0, MAX_METER);
            int downed = clamp(buf.readVarInt(), 0, MAX_SECONDS);
            int total = clamp(buf.readVarInt(), 0, MAX_SECONDS);
            int count = buf.readVarInt();
            if (count < 0 || count > MAX_CONDITIONS) {
                return reject(buf);
            }
            List<Entry> entries = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Entry entry = readEntry(buf);
                if (entry == null) {
                    return reject(buf);
                }
                entries.add(entry);
            }
            return new StatePayload(PROTOCOL, satiety, hydration, energy, downed, total, entries);
        } catch (RuntimeException ex) {
            // A truncated or malformed body (IndexOutOfBounds, DecoderException) must not disconnect the player.
            return reject(buf);
        }
    }

    private static Entry readEntry(PacketByteBuf buf) {
        String id = buf.readString(MAX_ID_LENGTH);
        int part = buf.readVarInt();
        int severity = buf.readVarInt();
        int rgb = buf.readVarInt();
        boolean valid = ID_PATTERN.matcher(id).matches() && part >= 0 && part <= PART_COUNT_MINUS_ONE
                && severity >= 1 && severity <= MAX_SEVERITY && rgb >= 0 && rgb <= MAX_RGB;
        return valid ? new Entry(id, part, severity, rgb) : null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Drops the unread rest of the buffer (the decoder requires it to be fully consumed). */
    private static StatePayload reject(PacketByteBuf buf) {
        buf.skipBytes(buf.readableBytes());
        return new StatePayload(REJECTED, 0, 0, 0, 0, 0, List.of());
    }
}
