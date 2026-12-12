package cc.gediaoac.check;

import cc.gediaoac.GediaoACPlugin;
import cc.gediaoac.Settings;
import cc.gediaoac.data.PlayerData;
import cc.gediaoac.util.Geometry;
import cc.gediaoac.util.Reflect;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.PacketPlayInAbilities;
import net.minecraft.server.v1_8_R3.PacketPlayInBlockPlace;
import net.minecraft.server.v1_8_R3.PacketPlayInHeldItemSlot;
import net.minecraft.server.v1_8_R3.PacketPlayInSteerVehicle;
import net.minecraft.server.v1_8_R3.PacketPlayInTransaction;
import net.minecraft.server.v1_8_R3.PacketPlayInUseEntity;

public final class MiscPacketCheck {

    private final GediaoACPlugin plugin;
    private final Settings st;

    public MiscPacketCheck(GediaoACPlugin plugin, Settings st) {
        this.plugin = plugin;
        this.st = st;
    }

    public boolean onUseEntity(PlayerData d, PacketPlayInUseEntity p) {
        if (!st.badPacketsEnabled || d.exempt || d.fullyExempt) return false;
        int id = Reflect.useEntityId(p);
        if (id == Integer.MIN_VALUE || id == d.entityId) {
            plugin.alerts().raiseLevel(d, "BadPackets", id == d.entityId ? "attacked self" : "invalid entity id");
            d.fullyExempt = true;
            return true;
        }
        return false;
    }

    public boolean onBlockPlace(PlayerData d, PacketPlayInBlockPlace p) {
        if (!st.badPacketsEnabled || d.exempt || d.fullyExempt) return false;
        BlockPosition pos = Reflect.blockPlacePosition(p);
        int face = Reflect.blockPlaceFace(p);
        if (pos == null) {
            plugin.alerts().raiseLevel(d, "BadPackets", "place with null position");
            d.fullyExempt = true;
            return true;
        }
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();

        if (face == 255 && x == -1 && y == -1 && z == -1) return false;

        if (face < 0 || face > 5) {
            plugin.alerts().raiseLevel(d, "BadPackets", "place face=" + face);
            d.fullyExempt = true;
            return true;
        }
        if (y < 0 || y > 255 || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) {
            plugin.alerts().raiseLevel(d, "BadPackets", "place pos=" + x + "," + y + "," + z);
            d.fullyExempt = true;
            return true;
        }
        return false;
    }

    public boolean onAbilities(PlayerData d, PacketPlayInAbilities p) {
        if (!st.badPacketsEnabled || d.exempt || d.fullyExempt) return false;
        if (p.isFlying() && !d.allowFlight) {
            plugin.alerts().raiseLevel(d, "BadPackets", "flying without allow-flight");
            d.fullyExempt = true;
            return true;
        }
        return false;
    }

    public boolean onTransaction(PlayerData d, PacketPlayInTransaction p) {
        if (!st.badPacketsEnabled || d.exempt || d.fullyExempt) return false;
        short action = p.b();
        if (action < 0) {
            plugin.alerts().raiseLevel(d, "BadPackets", "transaction action=" + action);
            d.fullyExempt = true;
            return true;
        }
        return false;
    }

    public boolean onHeldSlot(PlayerData d, PacketPlayInHeldItemSlot p) {
        if (!st.badPacketsEnabled || d.exempt || d.fullyExempt) return false;
        if (p.a() < 0 || p.a() > 8) {
            plugin.alerts().raiseLevel(d, "BadPackets", "slot=" + p.a());
            d.fullyExempt = true;
            return true;
        }
        return false;
    }

    public boolean onSteerVehicle(PlayerData d, PacketPlayInSteerVehicle p) {
        if (!st.badPacketsEnabled || d.exempt || d.fullyExempt) return false;
        float forward = p.a();
        float strafe = p.b();
        if (!Geometry.finite(forward, strafe) || Math.abs(forward) > 1.0F || Math.abs(strafe) > 1.0F) {
            plugin.alerts().raiseLevel(d, "BadPackets", "vehicle input=" + forward + "/" + strafe);
            d.fullyExempt = true;
            return true;
        }
        return false;
    }
}
