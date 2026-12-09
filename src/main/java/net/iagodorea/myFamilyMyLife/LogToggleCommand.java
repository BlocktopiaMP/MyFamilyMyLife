package net.iagodorea.myFamilyMyLife;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class LogToggleCommand implements CommandExecutor, TabCompleter {
   private MyFamilyMyLife plugin;
   private final Map<UUID, Boolean> playerLogState = new HashMap();

   public void setPlugin(MyFamilyMyLife plugin) {
      this.plugin = plugin;
   }

   public boolean playerCanSeeLog(UUID uuid, boolean hasPermission) {
      return this.playerLogState.containsKey(uuid) ? (Boolean)this.playerLogState.get(uuid) : false;
   }

   public void setLogState(UUID uuid, boolean enabled) {
      this.playerLogState.put(uuid, enabled);
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (!(sender instanceof Player p)) {
         sender.sendMessage(this.plugin.getMessageManager().get("error.only-players"));
         return true;
      } else if (command.getName().equalsIgnoreCase("myfml")) {
         if (args.length == 0) {
            p.sendMessage(this.plugin.getMessageManager().get("myfml.help-line1"));
            p.sendMessage(this.plugin.getMessageManager().get("myfml.help-line2"));
            if (p.hasPermission("mfml.admin")) {
               p.sendMessage(this.plugin.getMessageManager().get("myfml.help-line3"));
            }

            return true;
         } else if (args[0].equalsIgnoreCase("reset")) {
            if (!p.hasPermission("mfml.admin")) {
               p.sendMessage(this.plugin.getMessageManager().get("error.no-permission"));
               return true;
            } else if (args.length >= 2 && args[1].equalsIgnoreCase("all")) {
               p.sendMessage(this.plugin.getMessageManager().get("myfml.reset.warning"));
               this.plugin.getDataManager().resetAllData();
               p.sendMessage(this.plugin.getMessageManager().get("myfml.reset.success"));
               return true;
            } else {
               p.sendMessage(this.plugin.getMessageManager().get("myfml.reset.usage"));
               return true;
            }
         } else if (args[0].equalsIgnoreCase("log")) {
            if (args.length < 2) {
               boolean temLog = (Boolean)this.playerLogState.getOrDefault(p.getUniqueId(), p.hasPermission("mfml.log"));
               String status = temLog ? this.plugin.getMessageManager().get("myfml.log.status-on") : this.plugin.getMessageManager().get("myfml.log.status-off");
               p.sendMessage(this.plugin.getMessageManager().get("myfml.log.status-header", "status", status));
               p.sendMessage(this.plugin.getMessageManager().get("myfml.log.on-help"));
               p.sendMessage(this.plugin.getMessageManager().get("myfml.log.off-help"));
               p.sendMessage(this.plugin.getMessageManager().get("myfml.log.toggle-help"));
               return true;
            } else {
               String acao = args[1].toLowerCase();
               if (acao.equals("on")) {
                  if ((Boolean)this.playerLogState.getOrDefault(p.getUniqueId(), p.hasPermission("mfml.log"))) {
                     p.sendMessage(this.plugin.getMessageManager().get("myfml.log.already-on"));
                     return true;
                  } else {
                     this.setLogState(p.getUniqueId(), true);
                     p.sendMessage(this.plugin.getMessageManager().get("myfml.log.turned-on"));
                     return true;
                  }
               } else if (acao.equals("off")) {
                  if (!(Boolean)this.playerLogState.getOrDefault(p.getUniqueId(), p.hasPermission("mfml.log"))) {
                     p.sendMessage(this.plugin.getMessageManager().get("myfml.log.already-off"));
                     return true;
                  } else {
                     this.setLogState(p.getUniqueId(), false);
                     p.sendMessage(this.plugin.getMessageManager().get("myfml.log.turned-off"));
                     return true;
                  }
               } else if (acao.equals("toggle")) {
                  boolean estadoAtual = (Boolean)this.playerLogState.getOrDefault(p.getUniqueId(), p.hasPermission("mfml.log"));
                  this.setLogState(p.getUniqueId(), !estadoAtual);
                  if (estadoAtual) {
                     p.sendMessage(this.plugin.getMessageManager().get("myfml.log.toggled-off"));
                  } else {
                     p.sendMessage(this.plugin.getMessageManager().get("myfml.log.toggled-on"));
                  }

                  return true;
               } else {
                  p.sendMessage(this.plugin.getMessageManager().get("myfml.log.usage"));
                  return true;
               }
            }
         } else {
            p.sendMessage(this.plugin.getMessageManager().get("error.unknown-command"));
            return true;
         }
      } else {
         return false;
      }
   }

   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      List<String> completions = new ArrayList();
      if (!(sender instanceof Player)) {
         return completions;
      } else if (args.length == 1) {
         completions.add("log");
         return completions;
      } else if (args.length == 2 && args[0].equalsIgnoreCase("log")) {
         completions.add("on");
         completions.add("off");
         completions.add("toggle");
         return completions;
      } else {
         return completions;
      }
   }
}
