package net.iagodorea.myFamilyMyLife;

import java.util.HashMap;
import java.util.UUID;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;

public class InteractListener implements Listener {
   private final MyFamilyMyLife plugin;
   private final HashMap<UUID, Long> kissCooldown = new HashMap();
   private static final long KISS_COOLDOWN_MS = 3000L;

   public InteractListener(MyFamilyMyLife plugin) {
      this.plugin = plugin;
   }

   @EventHandler
   public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
      Player player = event.getPlayer();
      if (event.getRightClicked() instanceof Player) {
         if (player.isSneaking()) {
            event.setCancelled(true);
            Player target = (Player)event.getRightClicked();
            UUID playerUUID = player.getUniqueId();
            UUID targetUUID = target.getUniqueId();
            UUID playerPartner = this.plugin.getDataManager().getPartner(playerUUID);
            if (this.canKiss(player)) {
               if (playerPartner != null && playerPartner.equals(targetUUID)) {
                  this.executeKiss(player, target);
               }

            }
         }
      }
   }

   private boolean canKiss(Player p) {
      Long lastKiss = (Long)this.kissCooldown.get(p.getUniqueId());
      if (lastKiss == null) {
         return true;
      } else {
         long timeLeft = System.currentTimeMillis() - lastKiss;
         return timeLeft >= 3000L;
      }
   }

   private void setKissCooldown(Player p) {
      this.kissCooldown.put(p.getUniqueId(), System.currentTimeMillis());
   }

   private long getKissTimeLeft(Player p) {
      Long lastKiss = (Long)this.kissCooldown.get(p.getUniqueId());
      if (lastKiss == null) {
         return 0L;
      } else {
         long timeLeft = 3000L - (System.currentTimeMillis() - lastKiss);
         return Math.max(0L, timeLeft);
      }
   }

   private void executeKiss(Player p1, Player p2) {
      this.setKissCooldown(p1);
      p1.getWorld().spawnParticle(Particle.HEART, p1.getLocation().add((double)0.0F, (double)1.5F, (double)0.0F), 15);
      p2.getWorld().spawnParticle(Particle.HEART, p2.getLocation().add((double)0.0F, (double)1.5F, (double)0.0F), 15);
      p1.sendTitle("§c❤", "");
      p2.sendTitle("§c❤", "");
      p1.sendMessage(this.plugin.getMessageManager().get("family.beijar.success", "player", p2.getName()));
      p2.sendMessage(this.plugin.getMessageManager().get("family.beijar.kissed", "player", p1.getName()));
   }
}
