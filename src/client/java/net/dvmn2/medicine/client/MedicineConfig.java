package net.dvmn2.medicine.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.dvmn2.medicine.client.state.MedicineState;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Client settings stored in {@code config/medicine.json}. The emergency switch {@code enabled}, the intensity
 * limiter and the no-pulsing mode are changed with the {@code /med} commands.
 */
public final class MedicineConfig {

    public static final int MIN_SCALE = 1;
    public static final int MAX_SCALE = 3;
    public static final int MAX_PERCENT = 100;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static MedicineConfig instance;

    /** Emergency switch: false hides every element of the mod. */
    public boolean enabled = true;

    /** Darkening of the unconscious screen in percent, 0..100. */
    public int intensityPercent = MAX_PERCENT;

    /** True removes every pulsing of the HUD and of the unconscious screen. */
    public boolean reduceFlashing = false;

    /** Size of the body diagram: 1, 2 or 3 pixels per unit. */
    public int hudScale = MIN_SCALE;

    /** True draws the meters in place of the vanilla food bar. */
    public boolean replaceFoodBar = true;

    /** True draws the body diagram and the condition list. */
    public boolean showBody = true;

    private MedicineConfig() {
    }

    /** Returns the config, loading it from disk on first use. */
    public static synchronized MedicineConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    /** Changes the switch, saves the file and applies the change to the running client. */
    public synchronized void setEnabled(boolean value) {
        enabled = value;
        MedicineState.setEnabled(value);
        save();
    }

    /** Sets the darkening of the unconscious screen, clamped to 0..100, and saves. */
    public synchronized void setIntensityPercent(int value) {
        intensityPercent = clamp(value, 0, MAX_PERCENT);
        save();
    }

    /** Turns the no-pulsing mode on or off and saves. */
    public synchronized void setReduceFlashing(boolean value) {
        reduceFlashing = value;
        save();
    }

    /** Sets the size of the body diagram, clamped to 1..3, and saves. */
    public synchronized void setHudScale(int value) {
        hudScale = clamp(value, MIN_SCALE, MAX_SCALE);
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve(MedicineClient.MOD_ID + ".json");
    }

    private static MedicineConfig load() {
        Path file = file();
        if (!Files.exists(file)) {
            return new MedicineConfig();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            MedicineConfig loaded = GSON.fromJson(reader, MedicineConfig.class);
            return loaded == null ? new MedicineConfig() : loaded.clamped();
        } catch (IOException | JsonParseException ex) {
            MedicineClient.LOGGER.warn("Could not read {}, using defaults", file.getFileName(), ex);
            return new MedicineConfig();
        }
    }

    /** Limits every value of a loaded file to its valid range. */
    private MedicineConfig clamped() {
        intensityPercent = clamp(intensityPercent, 0, MAX_PERCENT);
        hudScale = clamp(hudScale, MIN_SCALE, MAX_SCALE);
        return this;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void save() {
        Path file = file();
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            MedicineClient.LOGGER.warn("Could not save {}", file.getFileName(), ex);
        }
    }
}
