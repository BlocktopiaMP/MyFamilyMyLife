package net.iagodorea.myFamilyMyLife;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

/** Slots are mapped to server-side identities, never to item names supplied by clients. */
public final class FamilyAdminCommand implements CommandExecutor, TabCompleter, Listener {
    private final MyFamilyMyLife plugin;
    public FamilyAdminCommand(MyFamilyMyLife plugin) { this.plugin = plugin; }
    private DataManager data() { return plugin.getDataManager(); }

    private static final class Menu implements InventoryHolder {
        final UUID viewer;
        final Map<Integer, Runnable> actions = new HashMap<>();
        final Inventory inventory;
        Menu(Player player) {
            viewer = player.getUniqueId();
            inventory = Bukkit.createInventory(this, 54, "Painel de familias");
        }
        public Inventory getInventory() { return inventory; }
        void button(int slot, Material material, String name, Runnable action, String... lore) {
            item(slot, material, name, lore);
            actions.put(slot, action);
        }
        void item(int slot, Material material, String name, String... lore) {
            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
            inventory.setItem(slot, item);
        }
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("mfml.admin")) {
            sender.sendMessage("§cSem permissao.");
            return true;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("remover")) {
            String family = args[1];
            OfflinePlayer target = OfflineMembers.resolve(data(), data().getFamilyMembers(family), args[2]);
            if (target == null) sender.sendMessage("Membro nao encontrado nessa familia.");
            else remove(sender, family, target.getUniqueId());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("converter")) {
            try {
                var backup = data().convertStorage(args[1]);
                sender.sendMessage("§aArmazenamento ativo: " + data().getStorageType() + ". Backup: " + backup.getFileName());
                plugin.getLogger().info(sender.getName() + " converteu armazenamento para " + data().getStorageType());
            } catch (Exception e) {
                // Driver exceptions may contain credentials/connection strings. Do not echo them.
                sender.sendMessage("§cConversao falhou. Confira configuracao, conexao e se o destino esta vazio. A origem foi preservada.");
                plugin.getLogger().warning("Conversao falhou: " + e.getClass().getSimpleName());
            }
        } else if (args.length != 0) {
            sender.sendMessage("§e/familiaadmin [remover <familia> <nome> | converter <yaml|mysql|mongodb>]");
        } else if (sender instanceof Player player) {
            families(player, 0);
        } else sender.sendMessage("A interface requer um jogador. A conversao pode ser feita pelo console.");
        return true;
    }

    private Menu page(Player player, String heading) {
        Inventory current = player.getOpenInventory().getTopInventory();
        Menu menu;
        if (current.getHolder() instanceof Menu open && open.viewer.equals(player.getUniqueId())) {
            menu = open;
            menu.actions.clear();
            menu.inventory.clear();
        } else {
            menu = new Menu(player);
        }
        menu.item(48, Material.PAPER, heading);
        return menu;
    }

    private void show(Player player, Menu menu) {
        if (player.getOpenInventory().getTopInventory().getHolder() != menu) {
            player.openInventory(menu.inventory);
        }
    }

    private void families(Player player, int requestedPage) {
        List<String> names = data().getFamilyNames();
        names.sort(String.CASE_INSENSITIVE_ORDER);
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (names.size() - 1) / 45)));
        Menu menu = page(player, "Familias - " + (page + 1));
        for (int i = page * 45; i < Math.min(names.size(), (page + 1) * 45); i++) {
            String family = names.get(i);
            menu.button(i % 45, Material.CHEST, "§a" + family, () -> members(player, family, 0),
                    "§7Membros: " + data().getFamilyMembers(family).size());
        }
        if (page > 0) menu.button(45, Material.ARROW, "Anterior", () -> families(player, page - 1));
        if ((page + 1) * 45 < names.size()) menu.button(53, Material.ARROW, "Proxima", () -> families(player, page + 1));
        show(player, menu);
    }

    private void members(Player player, String family, int requestedPage) {
        if (!data().familyExists(family)) { families(player, 0); return; }
        List<String> members = data().getFamilyMembers(family);
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (members.size() - 1) / 45)));
        Menu menu = page(player, family + " - Membros - " + (page + 1));
        for (int i = page * 45; i < Math.min(members.size(), (page + 1) * 45); i++) {
            UUID id = UUID.fromString(members.get(i));
            OfflinePlayer member = Bukkit.getOfflinePlayer(id);
            menu.button(i % 45, Material.PLAYER_HEAD, "§e" + OfflineMembers.name(data(), member),
                    () -> memberActions(player, family, id),
                    member.isOnline() ? "§aOnline" : "§7Offline",
                    id.toString().equals(data().getFamilyLeader(family)) ? "§6Lider" : "§7Membro");
        }
        menu.button(49, Material.BARRIER, "Voltar", () -> families(player, 0));
        menu.button(50, Material.TNT, "§cExcluir familia " + family,
                () -> confirm(player, "Excluir " + family, () -> {
                    if (data().familyExists(family)) {
                        data().deleteFamily(family);
                        audit(player, "excluiu familia " + family);
                    }
                    families(player, 0);
                }, () -> members(player, family, page)));
        if (page > 0) menu.button(45, Material.ARROW, "Anterior", () -> members(player, family, page - 1));
        if ((page + 1) * 45 < members.size()) menu.button(53, Material.ARROW, "Proxima", () -> members(player, family, page + 1));
        show(player, menu);
    }

    private boolean stillMember(String family, UUID id) {
        return data().familyExists(family) && data().getFamilyMembers(family).contains(id.toString())
                && family.equals(data().getPlayerFamily(id));
    }

    private void memberActions(Player player, String family, UUID id) {
        if (!stillMember(family, id)) { members(player, family, 0); return; }
        String name = OfflineMembers.name(data(), Bukkit.getOfflinePlayer(id));
        Menu menu = page(player, name);
        menu.button(20, Material.BARRIER, "§cRemover membro", () -> confirm(player, "Remover " + name, () -> {
            remove(player, family, id);
            members(player, family, 0);
        }, () -> memberActions(player, family, id)));
        menu.button(24, Material.GOLDEN_HELMET, "§eTransferir lideranca", () -> confirm(player, "Transferir lideranca", () -> {
            if (stillMember(family, id)) {
                data().setFamilyLeader(family, id);
                audit(player, "transferiu lideranca de " + family + " para " + name);
            }
            members(player, family, 0);
        }, () -> memberActions(player, family, id)));
        menu.button(49, Material.ARROW, "Voltar", () -> members(player, family, 0));
        show(player, menu);
    }

    private void confirm(Player player, String action, Runnable yes, Runnable no) {
        Menu menu = page(player, "Confirmar acao");
        menu.button(20, Material.LIME_WOOL, "§aConfirmar: " + action, yes);
        menu.button(24, Material.RED_WOOL, "§cCancelar", no);
        show(player, menu);
    }

    private void remove(CommandSender sender, String family, UUID id) {
        if (!stillMember(family, id)) {
            sender.sendMessage("Membro nao encontrado nessa familia.");
            return;
        }
        if (id.toString().equals(data().getFamilyLeader(family))) {
            sender.sendMessage("Transfira a lideranca antes de remover o lider.");
            return;
        }
        String name = OfflineMembers.name(data(), Bukkit.getOfflinePlayer(id));
        data().deleteFamilyMember(id);
        audit(sender, "removeu " + name + " da familia " + family);
    }

    private void audit(CommandSender player, String action) {
        plugin.getLogger().info("[Moderacao] " + player.getName() + " " + action);
        player.sendMessage("§aAcao realizada.");
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true); // Also blocks shift-click, hotbar swaps, double-click and bottom inventory.
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!player.getUniqueId().equals(menu.viewer) || !player.hasPermission("mfml.admin")) {
            Bukkit.getScheduler().runTask(plugin, player::closeInventory);
            return;
        }
        if (!event.isLeftClick() || event.getRawSlot() < 0 || event.getRawSlot() >= 54) return;
        int slot = event.getRawSlot();
        Runnable action = menu.actions.get(slot);
        if (action == null) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !player.hasPermission("mfml.admin")
                    || player.getOpenInventory().getTopInventory().getHolder() != menu
                    || menu.actions.get(slot) != action) return;
            try { action.run(); }
            catch (RuntimeException e) {
                player.closeInventory();
                player.sendMessage("§cNao foi possivel concluir a acao.");
                plugin.getLogger().warning("Acao administrativa falhou: " + e.getClass().getSimpleName());
            }
        });
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("mfml.admin")) return List.of();
        List<String> options = args.length == 1 ? List.of("converter", "remover") :
                args.length == 2 && args[0].equalsIgnoreCase("converter") ? List.of("yaml", "mysql", "mongodb") : List.of();
        if (args.length == 2 && args[0].equalsIgnoreCase("remover")) options = data().getFamilyNames();
        if (args.length == 3 && args[0].equalsIgnoreCase("remover")) {
            options = data().getFamilyMembers(args[1]).stream().filter(id -> !id.equals(data().getFamilyLeader(args[1])))
                    .map(UUID::fromString).map(Bukkit::getOfflinePlayer).map(data()::knownName)
                    .filter(Objects::nonNull).toList();
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.startsWith(prefix)).toList();
    }
}
