package cc.gediaoac.data;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

public final class PlayerData {

    public final UUID uuid;
    public final String name;
    public volatile int entityId;

    public volatile double x, y, z;
    public volatile float yaw, pitch;
    public volatile boolean onGround;
    public volatile long lastMoveNanos;

    public volatile int airTicks;
    public volatile int groundTicks;
    public volatile double takeoffY = Double.NaN;
    public volatile long sprintJumpUntil;
    public volatile double lastDeltaY;
    public volatile double lastDeltaH;

    public volatile double safeX, safeY, safeZ;
    public volatile float safeYaw, safePitch;

    public volatile long teleportUntil;
    public volatile double tpX, tpY, tpZ;
    public volatile double tpFromX, tpFromY, tpFromZ;
    public volatile long lastSetbackMs;

    public volatile boolean inLiquid;
    public volatile boolean onLadder;
    public volatile boolean inVehicle;
    public volatile boolean allowFlight;
    public volatile boolean sprinting;
    public volatile boolean sneaking;
    public volatile boolean onIce;
    public volatile boolean nearSlime;
    public volatile boolean headBlocked;
    public volatile int speedAmp = -1;
    public volatile int jumpAmp = -1;
    public volatile int foodLevel = 20;
    public volatile int ping;
    public volatile int wallMask;
    public volatile double serverX, serverY, serverZ;
    public volatile double supportY = Double.NaN;
    public volatile double pendingNoFallY = Double.NaN;
    public volatile long pendingNoFallNanos;
    public volatile boolean exempt;
    public volatile boolean dead;

    public volatile double speedBuffer;

    public volatile int cheatLevel;
    public volatile boolean fullyExempt;
    public volatile long lastLevelRaiseMs;

    public final ConcurrentLinkedDeque<Long> positionPackets = new ConcurrentLinkedDeque<Long>();
    public final ConcurrentLinkedDeque<Long> burstPackets = new ConcurrentLinkedDeque<Long>();
    public final ConcurrentLinkedDeque<Long> attackTimes = new ConcurrentLinkedDeque<Long>();

    public final PositionHistory history = new PositionHistory(10);
    public final VelocityState velocity = new VelocityState();

    private final Map<String, Violation> violations = new ConcurrentHashMap<String, Violation>();

    public PlayerData(Player p) {
        this.uuid = p.getUniqueId();
        this.name = p.getName();
        this.entityId = p.getEntityId();
        Location loc = p.getLocation();
        this.x = loc.getX();
        this.y = loc.getY();
        this.z = loc.getZ();
        this.serverX = this.x;
        this.serverY = this.y;
        this.serverZ = this.z;
        this.yaw = loc.getYaw();
        this.pitch = loc.getPitch();
        this.onGround = p.isOnGround();
        this.safeX = this.x;
        this.safeY = this.y;
        this.safeZ = this.z;
        this.safeYaw = this.yaw;
        this.safePitch = this.pitch;
        this.lastMoveNanos = System.nanoTime();
        this.history.record(this.x, this.y, this.z, System.nanoTime());
    }

    public Player player() {
        return Bukkit.getPlayer(uuid);
    }

    public int flag(String check, long nowNanos, long windowMs) {
        Violation v = violations.get(check);
        if (v == null) {
            v = new Violation();
            violations.put(check, v);
        }
        long nowMs = nowNanos / 1_000_000L;
        synchronized (v) {
            if (nowMs - v.windowStartMs > windowMs) {
                v.count = 0;
                v.windowStartMs = nowMs;
            }
            v.count++;
            v.lastFlagMs = nowMs;
            return v.count;
        }
    }

    public int violationLevel(String check) {
        Violation v = violations.get(check);
        if (v == null) return 0;
        synchronized (v) { return v.count; }
    }

    public int totalViolationLevel() {
        int total = 0;
        for (Violation v : violations.values()) {
            synchronized (v) { total += v.count; }
        }
        return total;
    }

    public Map<String, Violation> violations() {
        return violations;
    }

    public void clearMovementState() {
        airTicks = 0;
        groundTicks = 0;
        takeoffY = Double.NaN;
        sprintJumpUntil = 0L;
        lastDeltaY = 0D;
        lastDeltaH = 0D;
        speedBuffer = 0D;
        pendingNoFallY = Double.NaN;
        pendingNoFallNanos = 0L;
        burstPackets.clear();
        positionPackets.clear();
        attackTimes.clear();
        velocity.reset();
    }

    public static final class Violation {
        public int count;
        public long windowStartMs;
        public long lastFlagMs;
    }
}
