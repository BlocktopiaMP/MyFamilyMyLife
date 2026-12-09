package net.iagodorea.myFamilyMyLife;

import java.io.File;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

public class DebugCommand implements CommandExecutor {
   private final MyFamilyMyLife plugin;

   public DebugCommand(MyFamilyMyLife plugin) {
      this.plugin = plugin;
   }

   public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
      if (!sender.hasPermission("mfml.admin")) {
         sender.sendMessage("§cSem permissão!");
         return false;
      } else if (args.length < 2) {
         sender.sendMessage("§cUso: /debugpartner <player> <ação>");
         sender.sendMessage("§cAções: check, set, reload, validate");
         return false;
      } else {
         String playerName = args[0];
         String action = args[1];
         OfflinePlayer offPlayer = Bukkit.getOfflinePlayer(playerName);
         if (!offPlayer.hasPlayedBefore() && !offPlayer.isOnline()) {
            sender.sendMessage("§cJogador não encontrado: " + playerName);
            return false;
         } else {
            UUID playerUUID = offPlayer.getUniqueId();
            if (action.equalsIgnoreCase("check")) {
               this.plugin.getDataManager().reloadData();
               UUID partner = this.plugin.getDataManager().getPartner(playerUUID);
               sender.sendMessage("§6=== DEBUG PARTNER ===");
               sender.sendMessage("§ePlayer: " + playerName + " (" + String.valueOf(playerUUID) + ")");
               String var10001 = partner != null ? partner.toString() : "§cNULL";
               sender.sendMessage("§ePartner: " + var10001);
               if (partner != null) {
                  OfflinePlayer partnerOffline = Bukkit.getOfflinePlayer(partner);
                  var10001 = partnerOffline.getName() != null ? partnerOffline.getName() : "DESCONHECIDO";
                  sender.sendMessage("§eNome do Partner: " + var10001);
               }

               if (partner != null) {
                  UUID inversePartner = this.plugin.getDataManager().getPartner(partner);
                  sender.sendMessage("§6=== VERIFICAÇÃO BIDIRECIONAL ===");
                  sender.sendMessage("§e" + playerName + " → " + partner.toString());
                  var10001 = partner.toString();
                  sender.sendMessage("§e" + var10001 + " → " + (inversePartner != null ? inversePartner.toString() : "NULO"));
                  if (inversePartner != null && inversePartner.equals(playerUUID)) {
                     sender.sendMessage("§a✓ Bidireção CORRETA");
                  } else {
                     sender.sendMessage("§c✗ PROBLEMA: Relação é uno-direcional!");
                  }
               }

               return true;
            } else if (action.equalsIgnoreCase("reload")) {
               this.plugin.getLogger().info("[DEBUG] Recarregando dados...");
               this.plugin.getDataManager().reloadData();
               sender.sendMessage("§a✓ Dados recarregados com sucesso!");
               return true;
            } else if (action.equalsIgnoreCase("validate")) {
               sender.sendMessage("§6=== VALIDANDO ARQUIVO families.yml ===");

               try {
                  File dataFolder = this.plugin.getDataFolder();
                  File file = new File(dataFolder, "families.yml");
                  if (!file.exists()) {
                     sender.sendMessage("§cArquivo families.yml não existe!");
                     return false;
                  }

                  YamlConfiguration fileConfig = YamlConfiguration.loadConfiguration(file);
                  int relationshipCount = 0;
                  if (fileConfig.contains("players")) {
                     for(String uuidStr : fileConfig.getConfigurationSection("players").getKeys(false)) {
                        try {
                           UUID uuid = UUID.fromString(uuidStr);
                           String partnerStr = fileConfig.getString("players." + uuidStr + ".partner");
                           if (partnerStr != null && !partnerStr.isEmpty()) {
                              sender.sendMessage("§e" + uuidStr + " → " + partnerStr);
                              ++relationshipCount;
                           }
                        } catch (Exception var17) {
                           sender.sendMessage("§c[ERRO] UUID inválido: " + uuidStr);
                        }
                     }
                  }

                  sender.sendMessage("§6Total de relacionamentos: " + relationshipCount);
               } catch (Exception e) {
                  sender.sendMessage("§cErro ao ler arquivo: " + e.getMessage());
                  e.printStackTrace();
               }

               return true;
            } else if (action.equalsIgnoreCase("set") && args.length >= 3) {
               String partnerName = args[2];
               OfflinePlayer partnerOff = Bukkit.getOfflinePlayer(partnerName);
               if (!partnerOff.hasPlayedBefore() && !partnerOff.isOnline()) {
                  sender.sendMessage("§cPartner não encontrado: " + partnerName);
                  return false;
               } else {
                  UUID partnerUUID = partnerOff.getUniqueId();
                  this.plugin.getDataManager().setPartner(playerUUID, partnerUUID);
                  sender.sendMessage("§a✓ Partner definido!");
                  sender.sendMessage("§e" + playerName + " <-> " + partnerName);
                  return true;
               }
            } else {
               sender.sendMessage("§cAção desconhecida: " + action);
               return false;
            }
         }
      }
   }
}
