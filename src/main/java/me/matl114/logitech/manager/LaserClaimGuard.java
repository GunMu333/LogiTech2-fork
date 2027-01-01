package me.matl114.logitech.manager;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import me.matl114.logitech.MyAddon;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class LaserClaimGuard {
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private LaserClaimGuard() {}

    public static void damage(Player target, double amount) {
        Location location = target.getLocation();
        if (!target.getWorld().getPVP() || target.getWorld().getName().toLowerCase(Locale.ROOT).contains("syw")
                || blocked("Residence", plugin -> inResidence(plugin, location))
                || blocked("WorldGuard", plugin -> inWorldGuardRegion(plugin, location))
                || blocked("PvPManager", plugin -> pvpDisabled(plugin, target))) {
            return;
        }
        target.damage(amount);
    }

    private static boolean blocked(String name, ProtectionCheck check) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(name);
        if (plugin == null || !plugin.isEnabled()) return false;
        try {
            return check.test(plugin);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            if (WARNED.add(name)) {
                MyAddon.getInstance().getLogger().warning("Laser protection lookup failed for " + name
                        + ": " + ex.getMessage());
            }
            return true;
        }
    }

    private static boolean inResidence(Plugin plugin, Location location) throws ReflectiveOperationException {
        Object manager = plugin.getClass().getMethod("getResidenceManager").invoke(plugin);
        return manager.getClass().getMethod("getByLoc", Location.class).invoke(manager, location) != null;
    }

    private static boolean inWorldGuardRegion(Plugin plugin, Location location) throws ReflectiveOperationException {
        ClassLoader loader = plugin.getClass().getClassLoader();
        Class<?> worldGuard = Class.forName("com.sk89q.worldguard.WorldGuard", true, loader);
        Object instance = worldGuard.getMethod("getInstance").invoke(null);
        Object platform = worldGuard.getMethod("getPlatform").invoke(instance);
        Class<?> platformApi = worldGuard.getMethod("getPlatform").getReturnType();
        Object container = platformApi.getMethod("getRegionContainer").invoke(platform);
        Object query = container.getClass().getMethod("createQuery").invoke(container);
        Class<?> adapter = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter", true, loader);
        Method adapt = adapter.getMethod("adapt", Location.class);
        Object adapted = adapt.invoke(null, location);
        Object regions = query.getClass().getMethod("getApplicableRegions", adapt.getReturnType()).invoke(query, adapted);
        Class<?> regionSet = Class.forName("com.sk89q.worldguard.protection.ApplicableRegionSet", true, loader);
        Class<?> protectedRegion = Class.forName("com.sk89q.worldguard.protection.regions.ProtectedRegion", true, loader);
        Method getId = protectedRegion.getMethod("getId");
        for (Object region : (Iterable<?>) regionSet.cast(regions)) {
            if (!"__global__".equals(getId.invoke(region))) return true;
        }
        return false;
    }

    private static boolean pvpDisabled(Plugin plugin, Player target) throws ReflectiveOperationException {
        Method getManager;
        try {
            getManager = plugin.getClass().getMethod("getPlayerManager");
        } catch (NoSuchMethodException olderVersion) {
            getManager = plugin.getClass().getMethod("getPlayerHandler");
        }
        Object manager = getManager.invoke(plugin);
        Object player = manager.getClass().getMethod("get", Player.class).invoke(manager, target);
        return player == null || !(Boolean) player.getClass().getMethod("hasPvPEnabled").invoke(player);
    }

    @FunctionalInterface
    private interface ProtectionCheck {
        boolean test(Plugin plugin) throws ReflectiveOperationException;
    }
}
