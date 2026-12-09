package net.iagodorea.myFamilyMyLife;

import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class EnderChestListener implements Listener {
   private final MyFamilyMyLife plugin;

   public EnderChestListener(MyFamilyMyLife plugin) {
      this.plugin = plugin;
   }

   @EventHandler
   public void onPlayerInteractEnderChest(PlayerInteractEvent event) {
      Player player = event.getPlayer();
      if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
         if (event.getClickedBlock() != null && event.getClickedBlock().getType() == Material.ENDER_CHEST) {
            if (player.isSneaking()) {
               event.setCancelled(true);
               this.plugin.getDataManager().reloadData();
               UUID playerUUID = player.getUniqueId();
               UUID partnerUUID = this.plugin.getDataManager().getPartner(playerUUID);
               Logger var10000 = this.plugin.getLogger();
               String var10001 = player.getName();
               var10000.info("[EnderChest] " + var10001 + " (UUID: " + String.valueOf(playerUUID) + ") tentou abrir enderchest");
               this.plugin.getLogger().info("[EnderChest] Parceiro encontrado: " + String.valueOf(partnerUUID != null ? partnerUUID : "NULO"));
               if (partnerUUID == null) {
                  player.sendMessage("§cVocê não tem um parceiro!");
               } else {
                  OfflinePlayer partnerOffline = Bukkit.getOfflinePlayer(partnerUUID);
                  String partnerName = partnerOffline.getName();
                  this.plugin.getLogger().info("[EnderChest] Nome do parceiro: " + partnerName);
                  if (partnerName == null) {
                     player.sendMessage("§cNão foi possível encontrar o nome do seu parceiro!");
                     this.plugin.getLogger().warning("[EnderChest] Parceiro offline ou não encontrado!");
                  } else {
                     try {
                        boolean luckpermsSuccess = this.plugin.getServer().dispatchCommand(this.plugin.getServer().getConsoleSender(), "lp user " + player.getName() + " permission settemp openinv.enderchest.open.other true 1s");
                        this.plugin.getLogger().info("[EnderChest] Permissão LuckPerms enviada: " + luckpermsSuccess);
                        this.plugin.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
                           boolean oeSuccess = player.performCommand("oe " + partnerName);
                           this.plugin.getLogger().info("[EnderChest] Comando /oe executado: " + oeSuccess);
                           player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 1.0F, 1.0F);
                           Logger var10000 = this.plugin.getLogger();
                           String var10001 = player.getName();
                           var10000.info("[EnderChest] ✓ " + var10001 + " abriu o enderchest de " + partnerName);
                        }, 2L);
                     } catch (Exception e) {
                        this.plugin.getLogger().warning("Erro ao abrir enderchest: " + e.getMessage());
                        player.sendMessage("§cErro ao abrir o enderchest!");
                        e.printStackTrace();
                     }

                  }
               }
            }
         }
      }
   }
}
