package cc.gediaoac;

import cc.gediaoac.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;

public final class AlertService {

    private final GediaoACPlugin plugin;
    private final Settings settings;
    private final Map<String, Long> lastAlertMs = new ConcurrentHashMap<String, Long>();
    private final Set<UUID> muted = new ConcurrentSkipListSet<UUID>();

    public AlertService(GediaoACPlugin plugin, Settings settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void raiseLevel(final PlayerData d, final String check, final String detail) {
        final int vl = d.flag(check, System.nanoTime(), settings.violationWindowMs);
        d.cheatLevel += settings.cleanLevelStep;
        d.lastLevelRaiseMs = System.currentTimeMillis();
        final long now = System.currentTimeMillis();
        String key = d.uuid + ":" + check;
        Long last = lastAlertMs.get(key);
        boolean announce = last == null || now - last >= 750L;
        if (announce) lastAlertMs.put(key, now);

        if (announce) {
            plugin.queue(new Runnable() {
                @Override
                public void run() {
                    if (settings.alertConsole) {
                        Bukkit.getLogger().warning("[gediaoAC] " + d.name + " failed " + check
                                + " VL=" + vl + " level=" + d.cheatLevel + " (" + detail + ")");
                    }
                    if (settings.alertStaff) {
                        String msg = color(settings.prefix) + " &c" + d.name + " &7failed &e" + check
                                + " &7VL=&c" + vl + " &7level=&c" + d.cheatLevel
                                + " &8(" + detail + ")";
                        for (Player p : Bukkit.getOnlinePlayers()) {
                            if (muted.contains(p.getUniqueId())) continue;
                            if (p.hasPermission("gediaoac.alerts")) {
                                p.sendMessage(color(msg));
                            }
                        }
                    }
                }
            });
        }

        if (settings.playerVlNotify) {
            plugin.queue(new Runnable() {
                @Override
                public void run() {
                    Player p = Bukkit.getPlayer(d.uuid);
                    if (p != null && p.isOnline()) {
                        p.sendMessage(color(settings.prefix + " &7作弊等级上升: &c" + d.cheatLevel
                                + " &8(" + check + ")"));
                    }
                }
            });
        }
    }

    public void flag(final PlayerData d, final String check, final String detail) {
        final int vl = d.flag(check, System.nanoTime(), settings.violationWindowMs);
        final long now = System.currentTimeMillis();
        String key = d.uuid + ":" + check;
        Long last = lastAlertMs.get(key);
        boolean announce = last == null || now - last >= 750L;
        if (announce) lastAlertMs.put(key, now);

        if (announce) {
            final String line = d.name + " failed " + check + " VL=" + vl + " (" + detail + ")";
            plugin.queue(new Runnable() {
                @Override
                public void run() {
                    if (settings.alertConsole) {
                        Bukkit.getLogger().warning("[gediaoAC] " + line);
                    }
                    if (settings.alertStaff) {
                        String msg = color(settings.prefix) + " &c" + d.name + " &7failed &e" + check
                                + " &7VL=&c" + vl + " &8(" + detail + ")";
                        for (Player p : Bukkit.getOnlinePlayers()) {
                            if (muted.contains(p.getUniqueId())) continue;
                            if (p.hasPermission("gediaoac.alerts")) {
                                p.sendMessage(color(msg));
                            }
                        }
                    }
                }
            });
        }
    }

    public boolean toggle(UUID uuid) {
        if (muted.contains(uuid)) {
            muted.remove(uuid);
            return true;
        }
        muted.add(uuid);
        return false;
    }

    public static String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
