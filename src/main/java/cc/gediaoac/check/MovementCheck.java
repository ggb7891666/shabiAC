package cc.gediaoac.check;

import cc.gediaoac.GediaoACPlugin;
import cc.gediaoac.Settings;
import cc.gediaoac.data.PlayerData;
import cc.gediaoac.util.Geometry;
import net.minecraft.server.v1_8_R3.PacketPlayInFlying;

public final class MovementCheck {

    private final GediaoACPlugin plugin;
    private final Settings st;

    public MovementCheck(GediaoACPlugin plugin, Settings st) {
        this.plugin = plugin;
        this.st = st;
    }

    public boolean handle(PlayerData d, PacketPlayInFlying p) {
        double px = p.a();
        double py = p.b();
        double pz = p.c();
        float yaw = p.d();
        float pitch = p.e();
        boolean ground = p.f();
        boolean hasPos = p.g();
        boolean hasLook = p.h();
        long now = System.nanoTime();
        if (d.dead) return false;

        if (hasLook) {
            if (!Geometry.finite(yaw, pitch)) {
                alerts(d, "BadPackets", "non-finite rotation");
                return true;
            }
            if (pitch < -90.0001F || pitch > 90.0001F) {
                alerts(d, "BadPackets", "pitch=" + pitch);
                return true;
            }
            if (Math.abs(yaw) > 1000.0F) {
                alerts(d, "BadPackets", "yaw=" + yaw);
                return true;
            }
        }

        if (!hasPos) {
            if (ground) {
                if (d.onGround) {
                    d.airTicks = 0;
                    d.groundTicks++;
                    d.takeoffY = Double.NaN;
                }
                d.onGround = true;
            } else {
                d.onGround = false;
            }
            if (hasLook) {
                d.yaw = yaw;
                d.pitch = pitch;
            }
            return false;
        }

        if (!Geometry.finite(px, py, pz)) {
            alerts(d, "BadPackets", "non-finite position");
            return true;
        }
        if (Math.abs(px) > 30_000_000D || Math.abs(pz) > 30_000_000D) {
            alerts(d, "BadPackets", "position out of world x/z");
            return true;
        }
        if (py < -100D || py > 320D) {
            alerts(d, "BadPackets", "position out of world y=" + py);
            return true;
        }

        if (d.teleportUntil > 0L && now < d.teleportUntil) {
            double toTp = Geometry.horizontal(px - d.tpX, pz - d.tpZ);
            if (toTp <= 2.0D && Math.abs(py - d.tpY) <= 2.0D) {
                d.x = px; d.y = py; d.z = pz;
                d.yaw = yaw; d.pitch = pitch;
                d.onGround = ground;
                d.lastMoveNanos = now;
                d.airTicks = 0;
                d.groundTicks = 1;
                d.takeoffY = Double.NaN;
                d.velocity.reset();
                d.speedBuffer = 0D;
                updateSafe(d);
                d.teleportUntil = 0L;
                return false;
            }
            double toFrom = Geometry.horizontal(px - d.tpFromX, pz - d.tpFromZ);
            if (toFrom <= 2.0D) {
                return true;
            }
            d.fullyExempt = true;
            alerts(d, "Teleport", String.format("jump=%.2f", Geometry.horizontal(px - d.tpX, pz - d.tpZ)));
            return true;
        }
        if (d.teleportUntil > 0L) d.teleportUntil = 0L;

        double dx = px - d.x;
        double dy = py - d.y;
        double dz = pz - d.z;
        double dh = Geometry.horizontal(dx, dz);

        if (st.teleportEnabled && (dh > st.maxTeleportDistance || Math.abs(dy) > st.maxTeleportVertical)) {
            d.fullyExempt = true;
            alerts(d, "Teleport", String.format("d=%.2f dy=%.2f", dh, dy));
            return true;
        }

        boolean skipPhysics = d.inLiquid || d.onLadder || d.inVehicle || d.allowFlight;
        long dtMs = Math.max(1L, (now - d.lastMoveNanos) / 1_000_000L);
        double dtTicks = Math.max(1.0D, Math.min(3.0D, Math.round(dtMs / 50.0D)));

        boolean landed = ground && !Double.isNaN(d.supportY) && Math.abs(py - d.supportY) <= 0.1D;
        boolean airborne = !landed || dy > 0.05D;
        if (airborne) {
            if (d.airTicks == 0) d.takeoffY = d.y;
            d.airTicks++;
            d.groundTicks = 0;
        } else {
            d.airTicks = 0;
            d.groundTicks++;
            d.takeoffY = Double.NaN;
        }

        if (st.flyEnabled && !skipPhysics) {
            double rise = Double.isNaN(d.takeoffY) ? 0D : py - d.takeoffY;
            double jumpLimit = 1.35D + 0.45D * Math.max(0, d.jumpAmp + 1);
            boolean fly = false;
            if (d.airTicks > 2 && rise > jumpLimit && !d.velocity.pending) {
                fly = true;
            } else if (d.airTicks > 8 && dy > 0.03D) {
                fly = true;
            } else if (d.airTicks > 12 && dy > -0.25D && dh > 0.12D) {
                fly = true;
            }
            if (fly) {
                d.fullyExempt = true;
                d.x = px; d.y = py; d.z = pz;
                d.yaw = yaw; d.pitch = pitch;
                d.onGround = ground;
                d.lastMoveNanos = now;
                d.lastDeltaH = dh; d.lastDeltaY = dy;
                return false;
            }
        }

        if (st.movementEnabled && !skipPhysics && !d.onIce && !d.nearSlime) {
            double pot = 1.0D + st.speedPotion * (d.speedAmp + 1);
            double base = st.maxSpeed * pot;
            if (now < d.sprintJumpUntil) {
                base = Math.max(base, st.sprintJumpSpeed * pot);
            } else if (d.airTicks > 0 && d.airTicks <= 4) {
                base = Math.max(base, 0.40D * pot);
            }
            double allowed = base * dtTicks + 0.03D;
            if (d.velocity.pending && now - d.velocity.startNanos <= d.velocity.windowNanos) {
                double kb = Geometry.horizontal(d.velocity.vx, d.velocity.vz);
                allowed += kb * (d.velocity.maxHorizontal <= 0D ? 0.95D : 0.50D);
            }
            if (dh > allowed) {
                d.speedBuffer += dh - allowed;
            } else {
                d.speedBuffer *= 0.7D;
            }
            if (d.speedBuffer > st.speedBufferLimit) {
                d.speedBuffer = 0D;
                d.fullyExempt = true;
                d.x = px; d.y = py; d.z = pz;
                d.yaw = yaw; d.pitch = pitch;
                d.onGround = ground;
                d.lastMoveNanos = now;
                d.lastDeltaH = dh; d.lastDeltaY = dy;
                return false;
            }
        }

        if (d.onLadder) {
            double wrongAllowed = st.ladderWrongBudget * Math.abs(dy);
            if (dh > wrongAllowed) {
                plugin.alerts().raiseLevel(d, "Ladder", String.format("dh=%.3f budget=%.3f", dh, wrongAllowed));
                plugin.requestSetback(d);
            }
            d.x = px; d.y = py; d.z = pz;
            d.yaw = yaw; d.pitch = pitch;
            d.onGround = ground;
            d.lastMoveNanos = now;
            d.lastDeltaH = dh; d.lastDeltaY = dy;
            updateSafe(d);
            return false;
        }

        if (d.inLiquid) {
            double wrongAllowed = st.liquidWrongBudget;
            if (dh > wrongAllowed) {
                plugin.alerts().raiseLevel(d, "Liquid", String.format("dh=%.3f budget=%.3f", dh, wrongAllowed));
                plugin.requestSetback(d);
            }
            d.x = px; d.y = py; d.z = pz;
            d.yaw = yaw; d.pitch = pitch;
            d.onGround = ground;
            d.lastMoveNanos = now;
            d.lastDeltaH = dh; d.lastDeltaY = dy;
            updateSafe(d);
            return false;
        }

        if (d.velocity.pending) {
            double h = Geometry.horizontal(d.velocity.vx, d.velocity.vz);
            double required = d.velocity.preSpeed + h * st.velocityRetentionRatio;
            if (d.velocity.maxHorizontal < required) {
                plugin.alerts().raiseLevel(d, "Velocity", String.format("h=%.3f/%.3f", d.velocity.maxHorizontal, required));
                plugin.requestSetback(d);
            }
            d.velocity.observe(dh, dy, now);
        }

        long nowMs = System.currentTimeMillis();
        if (nowMs - d.lastLevelRaiseMs >= st.cleanLevelIntervalMs) {
            plugin.alerts().raiseLevel(d, "Clean", String.format("dh=%.3f dy=%.3f", dh, dy));
        }
        plugin.requestSetback(d);

        d.x = px; d.y = py; d.z = pz;
        d.yaw = yaw; d.pitch = pitch;
        d.onGround = ground;
        d.lastMoveNanos = now;
        d.lastDeltaY = dy;
        d.lastDeltaH = dh;
        updateSafe(d);

        if (st.timerEnabled) {
            d.burstPackets.addLast(now);
            pruneBurst(d, now);
            if (d.burstPackets.size() > st.timerBurstPackets) {
                alerts(d, "Timer", "burst " + d.burstPackets.size() + "/" + st.timerBurstWindowMs + "ms");
                while (d.burstPackets.size() > st.timerBurstPackets) d.burstPackets.pollFirst();
            }

            d.positionPackets.addLast(now);
            prunePackets(d, now);
            while (d.positionPackets.size() > st.timerMaxPackets3s) {
                d.positionPackets.pollFirst();
                alerts(d, "Timer", "position packets > " + st.timerMaxPackets3s + "/3s");
            }
        }
        return false;
    }

    public void tick(PlayerData d) {
    }

    private void pruneBurst(PlayerData d, long now) {
        Long head;
        while ((head = d.burstPackets.peekFirst()) != null
                && now - head > st.timerBurstWindowMs * 1_000_000L) {
            d.burstPackets.pollFirst();
        }
    }

    private void prunePackets(PlayerData d, long now) {
        Long head;
        while ((head = d.positionPackets.peekFirst()) != null
                && now - head > 3_000_000_000L) {
            d.positionPackets.pollFirst();
        }
    }

    private void updateSafe(PlayerData d) {
        d.safeX = d.x;
        d.safeY = d.y;
        d.safeZ = d.z;
        d.safeYaw = d.yaw;
        d.safePitch = d.pitch;
    }

    private void alerts(PlayerData d, String check, String detail) {
        plugin.alerts().flag(d, check, detail);
    }
}
