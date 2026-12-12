package cc.gediaoac.check;

import cc.gediaoac.GediaoACPlugin;
import cc.gediaoac.Settings;
import cc.gediaoac.data.PlayerData;
import cc.gediaoac.util.Geometry;
import cc.gediaoac.util.Reflect;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityVelocity;

public final class VelocityCheck {

    private static final int WALL_POS_X = 1;
    private static final int WALL_NEG_X = 2;
    private static final int WALL_POS_Z = 4;
    private static final int WALL_NEG_Z = 8;

    private final GediaoACPlugin plugin;
    private final Settings st;

    public VelocityCheck(GediaoACPlugin plugin, Settings st) {
        this.plugin = plugin;
        this.st = st;
    }

    public void begin(PlayerData d, PacketPlayOutEntityVelocity packet) {
        if (!st.velocityEnabled || d.exempt || d.fullyExempt) return;
        int entityId = Reflect.velocityEntityId(packet);
        if (entityId != d.entityId) return;
        double[] v = Reflect.velocity(packet);
        if (v == null) return;

        double h = Geometry.horizontal(v[0], v[2]);
        if (h < st.velocityMinKnockback && v[1] < 0.12D) return;

        boolean wall = false;
        if (Math.abs(v[0]) >= Math.abs(v[2])) {
            int bit = v[0] > 0 ? WALL_POS_X : WALL_NEG_X;
            wall = (d.wallMask & bit) != 0;
        } else if (Math.abs(v[2]) > 0.0001D) {
            int bit = v[2] > 0 ? WALL_POS_Z : WALL_NEG_Z;
            wall = (d.wallMask & bit) != 0;
        }
        boolean ceiling = d.headBlocked && v[1] > 0.15D;

        long ping = Math.max(0L, Math.min(d.ping, st.velocityMaxPingCompensationMs));
        long windowNanos = (st.velocityWindowMs + ping) * 1_000_000L;
        d.velocity.begin(v[0], v[1], v[2], System.nanoTime(), windowNanos,
                d.lastDeltaH, wall || ceiling);
    }

    public void tick(PlayerData d) {
        if (!st.velocityEnabled || d.exempt || d.fullyExempt) {
            d.velocity.reset();
            return;
        }
        if (!d.velocity.pending) return;
        long now = System.nanoTime();
        if (!d.velocity.expired(now)) return;

        double h = Geometry.horizontal(d.velocity.vx, d.velocity.vz);
        if (h >= st.velocityMinKnockback) {
            double required = d.velocity.preSpeed + h * st.velocityRetentionRatio;
            if (d.velocity.maxHorizontal < required) {
                plugin.alerts().raiseLevel(d, "Velocity",
                        String.format("h=%.3f/%.3f", d.velocity.maxHorizontal, required));
                plugin.requestSetback(d);
            }
        }
        if (d.velocity.vy >= 0.18D && d.velocity.maxRise < 0.06D) {
            plugin.alerts().raiseLevel(d, "Velocity",
                    String.format("vertical vy=%.2f rise=%.2f", d.velocity.vy, d.velocity.maxRise));
            plugin.requestSetback(d);
        }
        d.velocity.reset();
    }
}
