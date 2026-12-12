package cc.gediaoac.check;

import cc.gediaoac.GediaoACPlugin;
import cc.gediaoac.Settings;
import cc.gediaoac.data.PlayerData;
import cc.gediaoac.util.Geometry;

public final class CombatCheck {

    private final GediaoACPlugin plugin;
    private final Settings st;

    public CombatCheck(GediaoACPlugin plugin, Settings st) {
        this.plugin = plugin;
        this.st = st;
    }

    public boolean handleAttack(PlayerData d, int targetEntityId) {
        if (d.exempt || d.fullyExempt || d.dead) return false;
        long now = System.nanoTime();

        if (st.cpsEnabled && !d.allowFlight && !d.inVehicle) {
            d.attackTimes.addLast(now);
            while (true) {
                Long head = d.attackTimes.peekFirst();
                if (head == null || now - head < 1_000_000_000L) break;
                d.attackTimes.pollFirst();
            }
            if (d.attackTimes.size() > st.maxCps) {
                plugin.alerts().raiseLevel(d, "CPS", d.attackTimes.size() + " attacks/1s");
                d.fullyExempt = true;
                return false;
            }
        }

        if (st.reachEnabled && !d.allowFlight && !d.inVehicle) {
            PlayerData target = plugin.dataByEntityId(targetEntityId);
            if (target != null && !target.exempt && !target.inVehicle && !target.dead && target.history.size() > 0) {
                int count = Math.max(1, st.reachLagCompTicks + 1);
                double[] xs = new double[count];
                double[] ys = new double[count];
                double[] zs = new double[count];
                int n = target.history.copyNewest(count, xs, ys, zs);

                double eye = d.y + (d.sneaking ? Geometry.EYE_HEIGHT_SNEAK : Geometry.EYE_HEIGHT);
                double min = Double.MAX_VALUE;
                for (int i = 0; i < n; i++) {
                    double dist = Geometry.eyeToPlayerBox(d.x, eye, d.z, xs[i], ys[i], zs[i]);
                    if (dist < min) min = dist;
                }
                if (min > st.maxReach + 0.01D) {
                    plugin.alerts().raiseLevel(d, "Reach", String.format("%.3f > %.2f", min, st.maxReach));
                    d.fullyExempt = true;
                    return false;
                }
            }
        }
        return false;
    }
}
