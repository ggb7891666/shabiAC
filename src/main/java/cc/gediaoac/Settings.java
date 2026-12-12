package cc.gediaoac;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class Settings {

    public String prefix = "&8[&cgediaoAC&8]&r";

    public boolean alertConsole = true;
    public boolean alertStaff = true;
    public boolean playerVlNotify = true;

    public boolean setback = true;
    public long violationWindowMs = 60_000L;

    public String bypassPermission = "gediaoac.bypass";
    public Set<String> exemptPlayers = new HashSet<String>();
    public Set<String> exemptUuids = new HashSet<String>();

    public boolean movementEnabled = true;
    public double maxSpeed = 0.36D;
    public double speedPotion = 0.20D;
    public double sprintJumpSpeed = 0.52D;
    public double speedBufferLimit = 0.10D;

    public boolean flyEnabled = true;

    public double ladderWrongBudget = 0.05D;
    public double liquidWrongBudget = 0.05D;

    public boolean velocityEnabled = true;
    public double velocityRetentionRatio = 1.00D;
    public double velocityMinKnockback = 0.10D;
    public long velocityWindowMs = 100L;
    public long velocityMaxPingCompensationMs = 300L;

    public int cleanLevelStep = 1;
    public long cleanLevelIntervalMs = 250L;

    public boolean timerEnabled = true;
    public int timerMaxPackets3s = 63;
    public int timerBurstPackets = 6;
    public int timerBurstWindowMs = 100;

    public boolean teleportEnabled = true;
    public double maxTeleportDistance = 3.0D;
    public double maxTeleportVertical = 2.0D;

    public boolean badPacketsEnabled = true;

    public boolean reachEnabled = true;
    public double maxReach = 3.10D;
    public boolean reachBlock = true;
    public int reachLagCompTicks = 1;

    public boolean cpsEnabled = true;
    public int maxCps = 15;
    public boolean cpsBlock = true;

    public static Settings load(FileConfiguration c) {
        Settings s = new Settings();
        s.prefix = c.getString("prefix", s.prefix);
        s.alertConsole = c.getBoolean("alerts.console", s.alertConsole);
        s.alertStaff = c.getBoolean("alerts.staff", s.alertStaff);
        s.playerVlNotify = c.getBoolean("alerts.player-vl", s.playerVlNotify);

        s.setback = c.getBoolean("punish.setback", s.setback);
        s.violationWindowMs = Math.max(1000L, c.getLong("punish.violation-window-seconds", 60L) * 1000L);

        s.bypassPermission = c.getString("exempt.permission", s.bypassPermission);
        s.exemptPlayers.clear();
        List<String> names = c.getStringList("exempt.players");
        if (names != null) {
            for (String n : names) {
                if (n != null) s.exemptPlayers.add(n.toLowerCase(Locale.ROOT));
            }
        }
        s.exemptUuids.clear();
        List<String> uuids = c.getStringList("exempt.uuids");
        if (uuids != null) {
            for (String u : uuids) {
                if (u != null) s.exemptUuids.add(u.toLowerCase(Locale.ROOT));
            }
        }

        s.movementEnabled = c.getBoolean("checks.movement.enabled", s.movementEnabled);
        s.maxSpeed = clamp(c.getDouble("checks.movement.max-speed", s.maxSpeed), 0.1D, 2.0D);
        s.speedPotion = clamp(c.getDouble("checks.movement.speed-potion", s.speedPotion), 0.0D, 1.0D);
        s.sprintJumpSpeed = clamp(c.getDouble("checks.movement.sprint-jump-speed", s.sprintJumpSpeed), 0.1D, 2.0D);
        s.speedBufferLimit = clamp(c.getDouble("checks.movement.buffer", s.speedBufferLimit), 0.01D, 10.0D);

        s.flyEnabled = c.getBoolean("checks.fly.enabled", s.flyEnabled);

        s.ladderWrongBudget = clamp(c.getDouble("checks.ladder.wrong-budget", s.ladderWrongBudget), 0.01D, 1.0D);
        s.liquidWrongBudget = clamp(c.getDouble("checks.liquid.wrong-budget", s.liquidWrongBudget), 0.01D, 1.0D);

        s.velocityEnabled = c.getBoolean("checks.velocity.enabled", s.velocityEnabled);
        s.velocityRetentionRatio = clamp(c.getDouble("checks.velocity.retention-ratio", s.velocityRetentionRatio), 0.05D, 1.0D);
        s.velocityMinKnockback = clamp(c.getDouble("checks.velocity.min-knockback", s.velocityMinKnockback), 0.01D, 10.0D);
        s.velocityWindowMs = Math.max(50L, c.getLong("checks.velocity.window-ms", s.velocityWindowMs));
        s.velocityMaxPingCompensationMs = Math.max(0L, c.getLong("checks.velocity.max-ping-compensation-ms", s.velocityMaxPingCompensationMs));

        s.cleanLevelStep = Math.max(1, c.getInt("checks.clean.level-step", s.cleanLevelStep));
        s.cleanLevelIntervalMs = Math.max(50L, c.getLong("checks.clean.interval-ms", s.cleanLevelIntervalMs));

        s.timerEnabled = c.getBoolean("checks.timer.enabled", s.timerEnabled);
        s.timerMaxPackets3s = Math.max(20, c.getInt("checks.timer.max-position-packets-3s", s.timerMaxPackets3s));
        s.timerBurstPackets = Math.max(2, c.getInt("checks.timer.max-burst-packets", s.timerBurstPackets));
        s.timerBurstWindowMs = Math.max(50, c.getInt("checks.timer.burst-window-ms", s.timerBurstWindowMs));

        s.teleportEnabled = c.getBoolean("checks.teleport.enabled", s.teleportEnabled);
        s.maxTeleportDistance = clamp(c.getDouble("checks.teleport.max-distance", s.maxTeleportDistance), 1.0D, 1000.0D);
        s.maxTeleportVertical = clamp(c.getDouble("checks.teleport.max-vertical", s.maxTeleportVertical), 0.5D, 1000.0D);

        s.badPacketsEnabled = c.getBoolean("checks.badpackets.enabled", s.badPacketsEnabled);

        s.reachEnabled = c.getBoolean("checks.reach.enabled", s.reachEnabled);
        s.maxReach = clamp(c.getDouble("checks.reach.max-reach", s.maxReach), 1.0D, 10.0D);
        s.reachBlock = c.getBoolean("checks.reach.block", s.reachBlock);
        s.reachLagCompTicks = Math.max(0, Math.min(4, c.getInt("checks.reach.lag-comp-ticks", s.reachLagCompTicks)));

        s.cpsEnabled = c.getBoolean("checks.cps.enabled", s.cpsEnabled);
        s.maxCps = Math.max(1, c.getInt("checks.cps.max-cps", s.maxCps));
        s.cpsBlock = c.getBoolean("checks.cps.block", s.cpsBlock);

        return s;
    }

    private static double clamp(double v, double min, double max) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return min;
        return Math.max(min, Math.min(max, v));
    }
}
