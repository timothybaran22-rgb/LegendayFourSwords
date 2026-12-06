package swords;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

final class SwordResourcePack implements Listener {
    private static final UUID ID = UUID.fromString("c1a8cd8e-66f9-4cca-8d0d-b5af3e7d28f1");
    private static final String FILE = "LegendaryFourSwords-ResourcePack.zip";
    private final JavaPlugin plugin;
    private final String url;
    private final byte[] hash;
    private final boolean required;

    private SwordResourcePack(JavaPlugin plugin, String url, byte[] hash, boolean required) {
        this.plugin = plugin;
        this.url = url;
        this.hash = hash;
        this.required = required;
    }

    static void enable(JavaPlugin plugin) {
        if (!plugin.getConfig().getBoolean("resource-pack.enabled", true)) return;
        try (InputStream pack = plugin.getResource(FILE);
             InputStream urlFile = plugin.getResource("sword-pack-url.txt")) {
            if (pack == null) {
                plugin.getLogger().warning("Sword resource pack not bundled. Upload " + FILE + " to the repository root and rebuild.");
                return;
            }
            String fallback = urlFile == null ? "" : new String(urlFile.readAllBytes(), StandardCharsets.UTF_8).trim();
            String url = plugin.getConfig().getString("resource-pack.url", fallback);
            if (url == null || url.isBlank()) url = fallback;
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                plugin.getLogger().warning("No valid sword resource pack URL configured.");
                return;
            }
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(pack.readAllBytes());
            SwordResourcePack listener = new SwordResourcePack(plugin, url, hash, plugin.getConfig().getBoolean("resource-pack.required", false));
            Bukkit.getPluginManager().registerEvents(listener, plugin);
            for (Player player : Bukkit.getOnlinePlayers()) listener.sendLater(player);
            plugin.getLogger().info("Automatic sword resource pack enabled.");
        } catch (Exception e) {
            plugin.getLogger().warning("Could not initialize sword resource pack: " + e.getMessage());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        sendLater(event.getPlayer());
    }

    private void sendLater(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) player.addResourcePack(ID, url, hash, "Load the four legendary sword textures?", required);
        }, 20L);
    }
}
