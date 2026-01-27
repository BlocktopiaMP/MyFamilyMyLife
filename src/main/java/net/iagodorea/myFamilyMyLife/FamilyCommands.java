package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class FamilyCommands implements CommandExecutor {

    private final MyFamilyMyLife plugin;

    private final HashMap<UUID, Request> pendingRequests = new HashMap<>();

    public FamilyCommands(MyFamilyMyLife plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) return true;
        Player p = (Player) sender;

        if (command.getName().equalsIgnoreCase("familia")) {
            if (args.length == 0) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "command_family_usage"));
                return true;
            }
            if (args[0].equalsIgnoreCase("criar")) {
                if (args.length < 2) {
                    p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "command_family_create_usage"));
                    return true;
                }
                String name = args[1];
                if (plugin.getDataManager().familyExists(name)) {
                    p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "family_already_exists"));
                    return true;
                }
                plugin.getDataManager().createFamily(name, p.getUniqueId());
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "family_created", name));
                return true;
            }
            if (args[0].equalsIgnoreCase("listar")) {
                if (args.length < 2) {
                    p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "command_family_create_usage"));
                    return true;
                }
                String name = args[1];
                if (!plugin.getDataManager().familyExists(name)) {
                    p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "family_not_found", name));
                    return true;
                }
                List<String> members = plugin.getDataManager().getFamilyMembers(name);
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "family_list_header", name));
                for (String uuidStr : members) {
                    OfflinePlayer off = Bukkit.getOfflinePlayer(UUID.fromString(uuidStr));
                    p.sendMessage("§7- " + (off.getName() != null ? off.getName() : "Desconhecido"));
                }
                return true;
            }
        }

        if (command.getName().equalsIgnoreCase("tree")) {
            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_header"));
            UUID partnerID = plugin.getDataManager().getPartner(p.getUniqueId());
            String partnerName = (partnerID != null) ? Bukkit.getOfflinePlayer(partnerID).getName() : "Ninguém";

            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_partner", partnerName));

            List<String> parents = plugin.getDataManager().getParents(p.getUniqueId());
            if (parents.isEmpty()) p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_parents_empty"));
            else {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_parents_header"));
                for(String s : parents) p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_member", Bukkit.getOfflinePlayer(UUID.fromString(s)).getName()));
            }

            List<String> children = plugin.getDataManager().getChildren(p.getUniqueId());
            if (children.isEmpty()) p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_children_empty"));
            else {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_children_header"));
                for(String s : children) p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "tree_member", Bukkit.getOfflinePlayer(UUID.fromString(s)).getName()));
            }
            return true;
        }

        if (command.getName().equalsIgnoreCase("casar")) {
            if (args.length != 1 && args.length != 2) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_usage"));
                return true;
            }

            if (args.length == 2) {
                if (!p.hasPermission("mfml.admin")) {
                    p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "no_permission"));
                    return true;
                }
                Player p1 = Bukkit.getPlayer(args[0]);
                Player p2 = Bukkit.getPlayer(args[1]);
                if (p1 == null || p2 == null) {
                    p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_player_not_found"));
                    return true;
                }
                plugin.getCeremonyListener().startCeremony(p1, p2, p);
                return true;
            }

            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_player_not_found"));
                return true;
            }
            if (target.equals(p)) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_player_not_found"));
                return true;
            }

            pendingRequests.put(target.getUniqueId(), new Request(p.getUniqueId(), "marry"));
            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_request_sent", target.getName()));
            target.sendMessage(plugin.getLanguageManager().getMessage(target.getUniqueId(), "marry_request_received", p.getName()));
            return true;
        }


        if (command.getName().equalsIgnoreCase("adotar")) {
            if (args.length != 1) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "adopt_usage"));
                return true;
            }
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_player_not_found"));
                return true;
            }
            pendingRequests.put(target.getUniqueId(), new Request(p.getUniqueId(), "adopt"));
            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "adopt_request_sent", target.getName()));
            target.sendMessage(plugin.getLanguageManager().getMessage(target.getUniqueId(), "adopt_request_received", p.getName()));
            return true;
        }

        if (command.getName().equalsIgnoreCase("beijar")) {
            if (args.length != 1) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "kiss_usage"));
                return true;
            }
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) return true;

            pendingRequests.put(target.getUniqueId(), new Request(p.getUniqueId(), "kiss"));
            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "kiss_request_sent", target.getName()));
            target.sendMessage(plugin.getLanguageManager().getMessage(target.getUniqueId(), "kiss_request_received", p.getName()));
            return true;
        }

        if (command.getName().equalsIgnoreCase("divorciar")) {
            UUID partnerID = plugin.getDataManager().getPartner(p.getUniqueId());
            if (partnerID == null) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "divorce_not_married"));
                return true;
            }
            plugin.getDataManager().setPartner(p.getUniqueId(), null); // Remove link
            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "divorce_success", Bukkit.getOfflinePlayer(partnerID).getName()));
            Player partner = Bukkit.getPlayer(partnerID);
            if (partner != null) partner.sendMessage(plugin.getLanguageManager().getMessage(partner.getUniqueId(), "divorce_partner_notification", p.getName()));
            return true;
        }

        if (command.getName().equalsIgnoreCase("aceitar")) {
            if (!pendingRequests.containsKey(p.getUniqueId())) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "accept_no_requests"));
                return true;
            }

            Request req = pendingRequests.remove(p.getUniqueId());
            Player senderPlayer = Bukkit.getPlayer(req.sender);

            if (senderPlayer == null) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_player_not_found"));
                return true;
            }

            if (req.type.equals("marry")) {
                plugin.getDataManager().setPartner(p.getUniqueId(), senderPlayer.getUniqueId());
                Bukkit.broadcastMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "marry_success", p.getName(), senderPlayer.getName()));
            } else if (req.type.equals("adopt")) {
                plugin.getDataManager().addChild(senderPlayer.getUniqueId(), p.getUniqueId());
                String family = plugin.getDataManager().getPlayerFamily(senderPlayer.getUniqueId());
                if (family != null) plugin.getDataManager().setPlayerFamily(p.getUniqueId(), family);

                Bukkit.broadcastMessage("§a👶 " + p.getName() + " foi adotado por " + senderPlayer.getName() + "!");
            } else if (req.type.equals("kiss")) {
                p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 1.5, 0), 10);
                senderPlayer.getWorld().spawnParticle(Particle.HEART, senderPlayer.getLocation().add(0, 1.5, 0), 10);
                Bukkit.broadcastMessage("§d😚 " + senderPlayer.getName() + " beijou " + p.getName() + "!");
            }
            return true;
        }

        if (command.getName().equalsIgnoreCase("lang")) {
            if (args.length == 0) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "language_usage"));
                return true;
            }

            String langCode = args[0].toLowerCase();

            if (!plugin.getLanguageManager().isValidLanguage(langCode)) {
                p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "language_invalid"));
                return true;
            }

            plugin.getLanguageManager().setPlayerLanguage(p.getUniqueId(), langCode);
            p.sendMessage(plugin.getLanguageManager().getMessage(p.getUniqueId(), "language_set"));
            return true;
        }

        return false;
    }

    private static class Request {
        UUID sender;
        String type;
        Request(UUID s, String t) { sender = s; type = t; }
    }
}