package pl.motykagen;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class MotykaGen extends JavaPlugin implements Listener {
    private NamespacedKey key;
    private final Set<UUID> busy = new HashSet<>();

    @Override
    public void onEnable() {
        key = new NamespacedKey(this, "rozmiar");
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length < 1 || !args[0].matches("[357]")) {
            sender.sendMessage("§eUżycie: /motyka <3|5|7> [gracz]");
            return true;
        }
        Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1])
                : sender instanceof Player p ? p : null;
        if (target == null) {
            sender.sendMessage("§cNie znaleziono gracza.");
            return true;
        }
        int size = Integer.parseInt(args[0]);
        ItemStack hoe = new ItemStack(Material.NETHERITE_HOE);
        ItemMeta meta = hoe.getItemMeta();
        meta.setDisplayName("§aMotyka " + size + "x" + size);
        meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, size);
        hoe.setItemMeta(meta);
        target.getInventory().addItem(hoe).values()
                .forEach(rest -> target.getWorld().dropItem(target.getLocation(), rest));
        sender.sendMessage("§aDano motykę " + size + "x" + size + " dla " + target.getName());
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (busy.contains(p.getUniqueId())) return;
        ItemStack item = p.getInventory().getItemInMainHand();
        if (!item.hasItemMeta()) return;
        Integer size = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        if (size == null) return;
        BlockFace face = p.getTargetBlockFace(6);
        if (face == null) return;

        Block center = e.getBlock();
        Material type = center.getType();
        int r = size / 2;
        busy.add(p.getUniqueId());
        try {
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    if (a == 0 && b == 0) continue;
                    Block block = switch (face) {
                        case UP, DOWN -> center.getRelative(a, 0, b);
                        case NORTH, SOUTH -> center.getRelative(a, b, 0);
                        default -> center.getRelative(0, b, a);
                    };
                    // tylko ten sam typ bloku; breakBlock szanuje zabezpieczenia terenu
                    if (block.getType() == type) p.breakBlock(block);
                }
            }
        } finally {
            busy.remove(p.getUniqueId());
        }
    }
}
