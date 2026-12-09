package meteorshower;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Simple JSON config at config/meteorshower.json. Restart the server to apply changes. */
public final class MeteorConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // --- scheduling ---
    public boolean randomShowers = true;
    public double averageMinutesBetweenShowers = 20.0;
    public int minDurationSeconds = 60;
    public int maxDurationSeconds = 180;
    public boolean announceShowers = true;

    // --- meteors ---
    public double meteorsPerSecondPerPlayer = 1.5;
    public int maxActiveMeteors = 150;
    public int minSpawnDistance = 30;
    public int maxSpawnDistance = 110;
    public double meteorSpeed = 1.6; // blocks per tick

    // --- impact ---
    public float explosionPower = 2.5f;
    public boolean breakBlocks = true;
    public boolean setFires = true;
    public double meteoriteChance = 0.25; // chance a normal meteor leaves a magma block in the crater

    // --- meteor types: relative spawn weights (0 turns a type off) ---
    public int weightNormal = 55;
    public int weightBig = 15;
    public int weightFast = 15;
    public int weightBlue = 10;
    public int weightRare = 5;
    public int weightNether = 8;
    public int weightBone = 6;
    public int rareOreCount = 8; // ore blocks a rare meteor scatters around its crater

    // --- special meteors, rolled for every meteor that spawns (0.01 = 1%, 0 = off) ---
    public double heatMeteorChance = 0.01;    // spawns close to the player and rushes at them
    public double motherMeteorChance = 0.001; // huge crater, aftershocks, lots of ore
    public boolean announceMotherMeteor = true;

    public static MeteorConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("meteorshower.json");
        MeteorConfig config = null;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                config = GSON.fromJson(reader, MeteorConfig.class);
            } catch (Exception e) {
                System.err.println("[meteorshower] Could not read config, using defaults: " + e);
            }
        }
        if (config == null) {
            config = new MeteorConfig();
        }
        config.sanitize();
        try {
            Files.writeString(path, GSON.toJson(config)); // rewrite so new fields appear
        } catch (IOException e) {
            System.err.println("[meteorshower] Could not write config: " + e);
        }
        return config;
    }

    public int weightOf(MeteorType type) {
        return switch (type) {
            case NORMAL -> weightNormal;
            case BIG -> weightBig;
            case FAST -> weightFast;
            case BLUE -> weightBlue;
            case RARE -> weightRare;
            case NETHER -> weightNether;
            case BONE -> weightBone;
            case HEAT, MOTHER -> 0; // these two use their own chance instead of a weight
        };
    }

    private void sanitize() {
        weightNormal = Math.max(0, weightNormal);
        weightBig = Math.max(0, weightBig);
        weightFast = Math.max(0, weightFast);
        weightBlue = Math.max(0, weightBlue);
        weightRare = Math.max(0, weightRare);
        weightNether = Math.max(0, weightNether);
        weightBone = Math.max(0, weightBone);
        rareOreCount = Math.max(0, Math.min(40, rareOreCount));
        heatMeteorChance = Math.max(0.0, Math.min(1.0, heatMeteorChance));
        motherMeteorChance = Math.max(0.0, Math.min(1.0, motherMeteorChance));

        averageMinutesBetweenShowers = Math.max(0.1, averageMinutesBetweenShowers);
        minDurationSeconds = Math.max(1, minDurationSeconds);
        maxDurationSeconds = Math.max(minDurationSeconds, maxDurationSeconds);
        meteorsPerSecondPerPlayer = Math.max(0.0, meteorsPerSecondPerPlayer);
        maxActiveMeteors = Math.max(1, maxActiveMeteors);
        minSpawnDistance = Math.max(0, minSpawnDistance);
        maxSpawnDistance = Math.max(minSpawnDistance, maxSpawnDistance);
        meteorSpeed = Math.max(0.2, meteorSpeed);
        explosionPower = Math.max(0f, explosionPower);
        meteoriteChance = Math.max(0.0, Math.min(1.0, meteoriteChance));
    }
}
