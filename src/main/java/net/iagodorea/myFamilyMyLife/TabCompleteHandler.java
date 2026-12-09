package net.iagodorea.myFamilyMyLife;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class TabCompleteHandler implements TabCompleter {
   private final MyFamilyMyLife plugin;

   public TabCompleteHandler(MyFamilyMyLife plugin) {
      this.plugin = plugin;
   }

   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      if (!(sender instanceof Player p)) {
         return new ArrayList();
      } else {
         List<String> completions = new ArrayList();
         if (command.getName().equalsIgnoreCase("f")) {
            if (args.length == 1) {
               completions.add("criar");
               completions.add("listar");
               completions.add("adicionar");
               completions.add("remover");
               completions.add("desfazer");
               completions.add("reload");
               return completions;
            }

            if (args.length == 2) {
               if (args[0].equalsIgnoreCase("remover")) {
                  String family = plugin.getDataManager().getPlayerFamily(p.getUniqueId());
                  if (family != null && p.getUniqueId().toString().equals(plugin.getDataManager().getFamilyLeader(family))) {
                     for (String id : plugin.getDataManager().getFamilyMembers(family)) {
                        if (!id.equals(p.getUniqueId().toString())) {
                           String name = plugin.getDataManager().knownName(Bukkit.getOfflinePlayer(UUID.fromString(id)));
                           if (name != null) completions.add(name);
                        };
                     }
                  }
               } else if (args[0].equalsIgnoreCase("listar")) {
                  completions.add("<nome_familia>");
               } else if (args[0].equalsIgnoreCase("criar")) {
                  completions.add("<novo_nome>");
               } else if (args[0].equalsIgnoreCase("adicionar")) {
                  for(Player online : Bukkit.getOnlinePlayers()) {
                     if (!online.equals(p)) {
                        String playerFamily = this.plugin.getDataManager().getPlayerFamily(online.getUniqueId());
                        if (playerFamily == null) {
                           completions.add(online.getName());
                        }
                     }
                  }
               }

               return completions;
            }
         }

         if (command.getName().equalsIgnoreCase("casar")) {
            if (args.length == 1) {
               for(Player online : Bukkit.getOnlinePlayers()) {
                  if (!online.equals(p)) {
                     completions.add(online.getName());
                  }
               }

               return completions;
            }

            if (args.length == 2 && p.hasPermission("mfml.admin")) {
               for(Player online : Bukkit.getOnlinePlayers()) {
                  completions.add(online.getName());
               }

               return completions;
            }
         }

         if (command.getName().equalsIgnoreCase("adotar") && args.length == 1) {
            for(Player online : Bukkit.getOnlinePlayers()) {
               if (!online.equals(p)) {
                  completions.add(online.getName());
               }
            }

            return completions;
         } else if (command.getName().equalsIgnoreCase("beijar") && args.length == 1) {
            for(Player online : Bukkit.getOnlinePlayers()) {
               if (!online.equals(p)) {
                  completions.add(online.getName());
               }
            }

            return completions;
         } else if (command.getName().equalsIgnoreCase("deserdar") && args.length == 1) {
            for(String childUUID : this.plugin.getDataManager().getChildren(p.getUniqueId())) {
               org.bukkit.OfflinePlayer child = Bukkit.getOfflinePlayer(UUID.fromString(childUUID));
               String name = plugin.getDataManager().knownName(child);
               if (name != null) {
                  completions.add(name);
               }
            }

            return completions;
         } else if (command.getName().equalsIgnoreCase("casar-padre") && p.hasPermission("mfml.padre") && (args.length == 1 || args.length == 2)) {
            for(Player online : Bukkit.getOnlinePlayers()) {
               completions.add(online.getName());
            }

            return completions;
         } else {
            if (command.getName().equalsIgnoreCase("myfml")) {
               if (args.length == 1) {
                  completions.add("log");
                  if (p.hasPermission("mfml.admin")) {
                     completions.add("reset");
                  }

                  return completions;
               }

               if (args.length == 2) {
                  if (args[0].equalsIgnoreCase("log")) {
                     completions.add("on");
                     completions.add("off");
                     completions.add("toggle");
                  } else if (args[0].equalsIgnoreCase("reset") && p.hasPermission("mfml.admin")) {
                     completions.add("all");
                  }

                  return completions;
               }
            }

            return completions;
         }
      }
   }
}
