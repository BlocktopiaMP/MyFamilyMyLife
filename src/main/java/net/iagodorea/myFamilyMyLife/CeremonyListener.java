package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class CeremonyListener implements Listener {

    private final MyFamilyMyLife plugin;

    public static final HashMap<UUID, UUID> activeCeremonies = new HashMap<>();

    private final Set<UUID> saidYes = new HashSet<>();

    public CeremonyListener(MyFamilyMyLife plugin) {
        this.plugin = plugin;
    }

    public void startCeremony(Player p1, Player p2, Player priest) {
        activeCeremonies.put(p1.getUniqueId(), p2.getUniqueId());
        activeCeremonies.put(p2.getUniqueId(), p1.getUniqueId());

        String msg = "§e§l[Casamento] §aO Juiz " + priest.getName() + " está realizando a união de " + p1.getName() + " e " + p2.getName() + "!";
        p1.sendMessage(msg);
        p2.sendMessage(msg);
        priest.sendMessage(msg);

        p1.sendMessage("§6§lVOCÊ ACEITA SE CASAR? §eDigite §nSIM§r §e no chat para confirmar.");
        p2.sendMessage("§6§lVOCÊ ACEITA SE CASAR? §eDigite §nSIM§r §e no chat para confirmar.");
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player p = event.getPlayer();
        if (!activeCeremonies.containsKey(p.getUniqueId())) return;

        if (event.getMessage().equalsIgnoreCase("sim")) {
            event.setCancelled(true);

            if (saidYes.contains(p.getUniqueId())) {
                p.sendMessage("§cVocê já disse sim! Aguardando o parceiro...");
                return;
            }

            saidYes.add(p.getUniqueId());
            UUID partnerUUID = activeCeremonies.get(p.getUniqueId());
            Player partner = Bukkit.getPlayer(partnerUUID);

            p.sendMessage("§aVocê aceitou o casamento!");
            if (partner != null) partner.sendMessage("§d" + p.getName() + " disse SIM!");

            if (saidYes.contains(partnerUUID)) {
                finalizeMarriage(p, partner);
            } else {
                p.sendMessage("§7Aguardando " + (partner != null ? partner.getName() : "o parceiro") + " dizer sim...");
            }
        }
    }

    private void finalizeMarriage(Player p1, Player p2) {
        plugin.getDataManager().setPartner(p1.getUniqueId(), p2.getUniqueId());

        activeCeremonies.remove(p1.getUniqueId());
        activeCeremonies.remove(p2.getUniqueId());
        saidYes.remove(p1.getUniqueId());
        saidYes.remove(p2.getUniqueId());

        String msg = "§d§l❤ CASADOS! §r§d" + p1.getName() + " e " + p2.getName() + " agora estão casados! ❤";
        Bukkit.broadcastMessage(msg);

        p1.playSound(p1.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
        p2.playSound(p2.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
        p1.getWorld().spawnParticle(org.bukkit.Particle.HEART, p1.getLocation().add(0, 2, 0), 10);
        p2.getWorld().spawnParticle(org.bukkit.Particle.HEART, p2.getLocation().add(0, 2, 0), 10);
    }
}