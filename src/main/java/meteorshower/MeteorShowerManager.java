package meteorshower;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Owns the shower state and every in-flight meteor.
 * Meteors are pure simulation (no entities): a position, a velocity, and particles.
 */
public final class MeteorShowerManager {
    private static final int MAX_AGE_TICKS = 1200;
    private static final double PARTICLE_RANGE = 256.0;

    private record Drop(Block block, int weight) {
    }

    private static final List<Drop> BIG_DEBRIS = List.of(
            new Drop(Blocks.MAGMA_BLOCK, 55),
            new Drop(Blocks.OBSIDIAN, 25),
            new Drop(Blocks.IRON_ORE, 10),
            new Drop(Blocks.COAL_ORE, 10));

    private static final List<Drop> BLUE_DEBRIS = List.of(
            new Drop(Blocks.PACKED_ICE, 50),
            new Drop(Blocks.BLUE_ICE, 40),
            new Drop(Blocks.LAPIS_ORE, 10));

    private static final List<Drop> RARE_ORES = List.of(
            new Drop(Blocks.IRON_ORE, 24),
            new Drop(Blocks.GOLD_ORE, 20),
            new Drop(Blocks.COPPER_ORE, 14),
            new Drop(Blocks.LAPIS_ORE, 12),
            new Drop(Blocks.REDSTONE_ORE, 12),
            new Drop(Blocks.DIAMOND_ORE, 9),
            new Drop(Blocks.EMERALD_ORE, 7),
            new Drop(Blocks.ANCIENT_DEBRIS, 2));

    private final MeteorConfig config;
    private final RandomSource random = RandomSource.create();
    private final List<Meteor> meteors = new ArrayList<>();

    private int ticksRemaining = 0;
    private double intensity = 1.0;

    public MeteorShowerManager(MeteorConfig config) {
        this.config = config;
    }

    // ---------------------------------------------------------------- state

    public boolean isActive() {
        return ticksRemaining > 0;
    }

    public int secondsRemaining() {
        return ticksRemaining / 20;
    }

    public int activeMeteors() {
        return meteors.size();
    }

    public int randomDurationTicks() {
        int seconds = config.minDurationSeconds
                + random.nextInt(config.maxDurationSeconds - config.minDurationSeconds + 1);
        return seconds * 20;
    }

    public void start(MinecraftServer server, int durationTicks, double intensity) {
        boolean wasActive = isActive();
        this.ticksRemaining = Math.max(1, durationTicks);
        this.intensity = intensity;
        if (!wasActive && config.announceShowers) {
            say(server, "A meteor shower has begun. Look to the sky!", ChatFormatting.GOLD);
        }
    }

    public boolean stop(MinecraftServer server) {
        if (!isActive()) {
            return false;
        }
        ticksRemaining = 0;
        if (config.announceShowers) {
            say(server, "The meteor shower has ended.", ChatFormatting.GOLD);
        }
        return true;
    }

    public void reset() {
        ticksRemaining = 0;
        meteors.clear();
    }

    // ----------------------------------------------------------------- tick

    public void tick(MinecraftServer server) {
        if (isActive()) {
            ticksRemaining--;
            spawnMeteors(server);
            if (ticksRemaining == 0 && config.announceShowers) {
                say(server, "The meteor shower has ended.", ChatFormatting.GOLD);
            }
        } else if (config.randomShowers && !server.getPlayerList().getPlayers().isEmpty()) {
            double perTick = 1.0 / (config.averageMinutesBetweenShowers * 60.0 * 20.0);
            if (random.nextDouble() < perTick) {
                start(server, randomDurationTicks(), 0.75 + random.nextDouble() * 0.75);
            }
        }

        Iterator<Meteor> it = meteors.iterator();
        while (it.hasNext()) {
            if (tickMeteor(it.next())) {
                it.remove();
            }
        }
    }

    // -------------------------------------------------------------- spawning

    private void spawnMeteors(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        double chance = config.meteorsPerSecondPerPlayer * intensity / 20.0;
        for (ServerPlayer player : overworld.players()) {
            if (meteors.size() >= config.maxActiveMeteors) {
                return;
            }
            if (random.nextDouble() < chance) {
                spawnMeteorNear(overworld, player, pickType());
            }
        }
    }

    private MeteorType pickType() {
        int total = 0;
        for (MeteorType t : MeteorType.values()) {
            total += config.weightOf(t);
        }
        if (total <= 0) {
            return MeteorType.NORMAL;
        }
        int roll = random.nextInt(total);
        for (MeteorType t : MeteorType.values()) {
            roll -= config.weightOf(t);
            if (roll < 0) {
                return t;
            }
        }
        return MeteorType.NORMAL;
    }

    /** Also used by the /meteorshower spawn command. */
    public void spawnMeteorNear(ServerLevel level, ServerPlayer player, MeteorType type) {
        // Where it should land: a random spot in a ring around the player.
        double angle = random.nextDouble() * Math.PI * 2.0;
        double dist = Mth.lerp(random.nextDouble(), config.minSpawnDistance, config.maxSpawnDistance);
        double targetX = player.getX() + Math.cos(angle) * dist;
        double targetZ = player.getZ() + Math.sin(angle) * dist;

        // Fall direction: mostly down, with a random sideways drift.
        double driftAngle = random.nextDouble() * Math.PI * 2.0;
        double drift = 0.25 + random.nextDouble() * 0.6;
        Vec3 dir = new Vec3(Math.cos(driftAngle) * drift, -1.0, Math.sin(driftAngle) * drift).normalize();
        Vec3 velocity = dir.scale(config.meteorSpeed * type.speedMul() * (0.8 + random.nextDouble() * 0.5));

        // Back-project from the landing spot so it comes down from high in the sky.
        double startY = Math.min(player.getY() + 140.0, level.getMaxY() - 2);
        double fallHeight = Math.max(20.0, startY - player.getY());
        double t = fallHeight / -dir.y;
        double startX = targetX - dir.x * t;
        double startZ = targetZ - dir.z * t;

        meteors.add(new Meteor(level, type, startX, startY, startZ, velocity));

        if (type == MeteorType.RARE && config.announceRareMeteors) {
            say(level.getServer(), "A rare meteor is streaking across the sky!", ChatFormatting.AQUA);
        }
    }

    // ------------------------------------------------------------ simulation

    /** @return true when the meteor is finished and should be removed. */
    private boolean tickMeteor(Meteor m) {
        if (++m.age > MAX_AGE_TICKS) {
            return true;
        }
        ServerLevel level = m.level;

        // Sub-step so a fast meteor can't skip through a wall.
        int steps = Math.max(1, (int) Math.ceil(m.velocity.length()));
        int trailStride = steps > 2 ? 2 : 1; // fewer particle packets for very fast meteors
        double sx = m.velocity.x / steps;
        double sy = m.velocity.y / steps;
        double sz = m.velocity.z / steps;

        for (int i = 0; i < steps; i++) {
            m.x += sx;
            m.y += sy;
            m.z += sz;

            if (m.y < level.getMinY()) {
                return true; // fell into the void / unloaded area, fizzles out
            }
            BlockPos pos = BlockPos.containing(m.x, m.y, m.z);
            if (level.hasChunkAt(pos) && !level.getBlockState(pos).isAir()) {
                impact(m, pos);
                return true;
            }
            if (i % trailStride == 0) {
                trail(m);
            }
        }
        return false;
    }

    private void trail(Meteor m) {
        MeteorType type = m.type;
        for (ServerPlayer player : m.level.players()) {
            if (player.distanceToSqr(m.x, m.y, m.z) > PARTICLE_RANGE * PARTICLE_RANGE) {
                continue;
            }
            // overrideLimiter + alwaysShow so high-altitude meteors are visible from far away
            m.level.sendParticles(player, type.head(), true, true, m.x, m.y, m.z,
                    type.headCount(), type.headSpread(), type.headSpread(), type.headSpread(), type.headSpeed());
            m.level.sendParticles(player, type.tail(), true, true, m.x, m.y, m.z,
                    type.tailCount(), type.tailSpread(), type.tailSpread(), type.tailSpread(), 0.0);
        }
    }

    private void impact(Meteor m, BlockPos pos) {
        ServerLevel level = m.level;
        MeteorType type = m.type;

        Level.ExplosionInteraction interaction = config.breakBlocks
                ? Level.ExplosionInteraction.TNT
                : Level.ExplosionInteraction.NONE;
        level.explode(null, m.x, m.y, m.z, config.explosionPower * type.powerMul(),
                config.setFires && type.fire(), interaction);

        leaveDebris(level, pos, type);

        if (type == MeteorType.RARE && config.announceRareMeteors) {
            say(level.getServer(), "A rare meteor landed near " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()
                    + ". Ore!", ChatFormatting.AQUA);
        }
    }

    private void leaveDebris(ServerLevel level, BlockPos pos, MeteorType type) {
        switch (type) {
            case NORMAL -> {
                if (random.nextDouble() < config.meteoriteChance && level.getBlockState(pos).isAir()) {
                    level.setBlockAndUpdate(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
                }
            }
            case BIG -> scatter(level, pos, BIG_DEBRIS, 10, 3);
            case BLUE -> scatter(level, pos, BLUE_DEBRIS, 12, 3);
            case RARE -> scatter(level, pos, RARE_ORES, config.rareOreCount, 2);
            case FAST -> {
                // leaves nothing but a small crater
            }
        }
    }

    /** Places up to {@code count} blocks from the table on the ground around the crater. */
    private void scatter(ServerLevel level, BlockPos center, List<Drop> table, int count, int radius) {
        int totalWeight = 0;
        for (Drop d : table) {
            totalWeight += d.weight();
        }
        int placed = 0;
        for (int attempt = 0; attempt < count * 4 && placed < count; attempt++) {
            BlockPos p = center.offset(
                    random.nextInt(radius * 2 + 1) - radius,
                    random.nextInt(3) - 1,
                    random.nextInt(radius * 2 + 1) - radius);
            if (!level.hasChunkAt(p) || !level.getBlockState(p).isAir()) {
                continue;
            }
            if (level.getBlockState(p.below()).isAir()) {
                continue; // don't leave blocks floating in mid-air
            }
            int roll = random.nextInt(totalWeight);
            Block chosen = table.get(0).block();
            for (Drop d : table) {
                roll -= d.weight();
                if (roll < 0) {
                    chosen = d.block();
                    break;
                }
            }
            level.setBlockAndUpdate(p, chosen.defaultBlockState());
            placed++;
        }
    }

    // ------------------------------------------------------------------ misc

    private void say(MinecraftServer server, String message, ChatFormatting color) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(message).withStyle(color), false);
    }

    private static final class Meteor {
        final ServerLevel level;
        final MeteorType type;
        final Vec3 velocity;
        double x, y, z;
        int age;

        Meteor(ServerLevel level, MeteorType type, double x, double y, double z, Vec3 velocity) {
            this.level = level;
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
            this.velocity = velocity;
        }
    }
}
