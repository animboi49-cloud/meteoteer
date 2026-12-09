package meteorshower;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** The kinds of meteor. Each has its own look, speed, impact strength and debris. */
public enum MeteorType {
    //     id       label              head particle                 count spread speed  tail particle                  count spread  speedMul powerMul fire
    NORMAL("normal", "Meteor",         ParticleTypes.FLAME,           3,    0.20,  0.02, ParticleTypes.LARGE_SMOKE,     2,    0.35,   1.0f,    1.0f,    true),
    BIG   ("big",    "Giant meteor",   ParticleTypes.FLAME,           12,   0.80,  0.04, ParticleTypes.LARGE_SMOKE,     6,    1.00,   0.8f,    2.4f,    true),
    FAST  ("fast",   "Fast meteor",    ParticleTypes.END_ROD,         3,    0.05,  0.00, ParticleTypes.FLAME,           2,    0.10,   2.2f,    0.7f,    true),
    BLUE  ("blue",   "Frost meteor",   ParticleTypes.SOUL_FIRE_FLAME, 6,    0.30,  0.03, ParticleTypes.SNOWFLAKE,       4,    0.50,   1.0f,    1.3f,    false),
    RARE  ("rare",   "Rare meteor",    ParticleTypes.END_ROD,         6,    0.30,  0.03, ParticleTypes.FIREWORK,        3,    0.40,   1.0f,    1.1f,    false),
    NETHER("nether", "Nether meteor",  ParticleTypes.LAVA,            4,    0.30,  0.00, ParticleTypes.CRIMSON_SPORE,   8,    0.70,   1.0f,    1.5f,    true),
    BONE  ("bone",   "Bone meteor",    ParticleTypes.CLOUD,           4,    0.25,  0.01, ParticleTypes.ASH,             8,    0.60,   1.1f,    1.0f,    false),
    HEAT  ("heat",   "Heat meteor",    ParticleTypes.FLAME,           14,   0.50,  0.05, ParticleTypes.LAVA,            4,    0.50,   2.8f,    1.8f,    true),
    MOTHER("mother", "Mother meteor",  ParticleTypes.FLAME,           45,   2.60,  0.08, ParticleTypes.LARGE_SMOKE,     30,   3.20,   0.5f,    5.0f,    true);

    private final String id;
    private final String label;
    private final ParticleOptions head;
    private final int headCount;
    private final double headSpread;
    private final double headSpeed;
    private final ParticleOptions tail;
    private final int tailCount;
    private final double tailSpread;
    private final float speedMul;
    private final float powerMul;
    private final boolean fire;

    MeteorType(String id, String label,
               ParticleOptions head, int headCount, double headSpread, double headSpeed,
               ParticleOptions tail, int tailCount, double tailSpread,
               float speedMul, float powerMul, boolean fire) {
        this.id = id;
        this.label = label;
        this.head = head;
        this.headCount = headCount;
        this.headSpread = headSpread;
        this.headSpeed = headSpeed;
        this.tail = tail;
        this.tailCount = tailCount;
        this.tailSpread = tailSpread;
        this.speedMul = speedMul;
        this.powerMul = powerMul;
        this.fire = fire;
    }

    public String id() { return id; }
    public String label() { return label; }
    public ParticleOptions head() { return head; }
    public int headCount() { return headCount; }
    public double headSpread() { return headSpread; }
    public double headSpeed() { return headSpeed; }
    public ParticleOptions tail() { return tail; }
    public int tailCount() { return tailCount; }
    public double tailSpread() { return tailSpread; }
    public float speedMul() { return speedMul; }
    public float powerMul() { return powerMul; }
    public boolean fire() { return fire; }
}
