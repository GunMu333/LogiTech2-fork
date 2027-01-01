package me.matl114.logitech.manager;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class WorldUseGuard {
    private static final String FILE_NAME = "world-blacklist.yml";
    private static final Rules DEFAULT_RULES = new Rules(true, List.of("syw"), List.of("fuben"));
    private static volatile Rules rules = DEFAULT_RULES;

    private WorldUseGuard() {}

    public static boolean reload(JavaPlugin plugin) {
        try {
            File file = new File(plugin.getDataFolder(), FILE_NAME);
            if (!file.exists()) {
                plugin.saveResource(FILE_NAME, false);
            }
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.load(file);
            ConfigurationSection section = yaml.getConfigurationSection("world-blacklist");
            if (section == null || !section.isBoolean("enabled")) {
                throw new IllegalArgumentException("world-blacklist.enabled 必须为布尔值");
            }
            rules = new Rules(section.getBoolean("enabled"), readNames(section, "worlds"),
                    readNames(section, "prefix-contains"));
            return true;
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException ex) {
            rules = DEFAULT_RULES;
            plugin.getLogger().warning("世界黑名单读取失败，已恢复默认规则: " + ex.getMessage());
            return false;
        }
    }

    private static List<String> readNames(ConfigurationSection section, String key) {
        List<?> names = section.getList(key);
        if (names == null || names.stream().anyMatch(value -> !(value instanceof String name) || name.isBlank())) {
            throw new IllegalArgumentException(key + " 必须为世界名字符串列表");
        }
        return names.stream().map(value -> ((String) value).strip().toLowerCase(Locale.ROOT)).toList();
    }

    public static boolean isBlocked(Player player) {
        if (player == null || player.getWorld() == null) {
            return false;
        }
        Rules current = rules;
        String name = player.getWorld().getName().toLowerCase(Locale.ROOT);
        return current.enabled() && (current.worlds().contains(name)
                || current.fragments().stream().anyMatch(name::contains));
    }

    private record Rules(boolean enabled, List<String> worlds, List<String> fragments) {}
}
