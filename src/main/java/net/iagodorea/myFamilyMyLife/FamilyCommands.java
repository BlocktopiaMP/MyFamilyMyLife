package net.iagodorea.myFamilyMyLife;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FamilyCommands implements CommandExecutor {
   private final MyFamilyMyLife plugin;
   private final LogToggleCommand logToggle;
   private final HashMap<UUID, UUID> pendingMarriage = new HashMap();
   private final HashMap<UUID, UUID> pendingAdoption = new HashMap();
   private final HashMap<UUID, Long> kissCooldown = new HashMap();
   private final HashMap<UUID, Long> marriageCooldown = new HashMap();
   private final HashMap<UUID, Long> divorceCooldown = new HashMap();
   private final HashMap<String, PendingPriestMarriage> pendingPriestMarriages = new HashMap();
   private final HashMap<UUID, PendingTeleport> pendingTeleports = new HashMap();
   private static final long KISS_COOLDOWN_MS = 3000L;
   private static final long MARRIAGE_COOLDOWN_MS = 120000L;
   private static final long DIVORCE_COOLDOWN_MS = 120000L;
   private static final long TELEPORT_DELAY_MS = 3000L;

   public FamilyCommands(MyFamilyMyLife plugin, LogToggleCommand logToggle) {
      this.plugin = plugin;
      this.logToggle = logToggle;
   }

   private void logAction(String action) {
      for(Player p : Bukkit.getOnlinePlayers()) {
         if (this.logToggle.playerCanSeeLog(p.getUniqueId(), p.hasPermission("mfml.log"))) {
            p.sendMessage("§a[MFML LOG] §d" + action);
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

   private boolean canMarry(Player p) {
      Long lastMarriage = (Long)this.marriageCooldown.get(p.getUniqueId());
      if (lastMarriage == null) {
         return true;
      } else {
         long timeLeft = System.currentTimeMillis() - lastMarriage;
         return timeLeft >= 120000L;
      }
   }

   private void setMarriageCooldown(Player p) {
      this.marriageCooldown.put(p.getUniqueId(), System.currentTimeMillis());
   }

   private long getMarriageTimeLeft(Player p) {
      Long lastMarriage = (Long)this.marriageCooldown.get(p.getUniqueId());
      if (lastMarriage == null) {
         return 0L;
      } else {
         long timeLeft = 120000L - (System.currentTimeMillis() - lastMarriage);
         return Math.max(0L, timeLeft);
      }
   }

   private boolean canDivorce(Player p) {
      Long lastDivorce = (Long)this.divorceCooldown.get(p.getUniqueId());
      if (lastDivorce == null) {
         return true;
      } else {
         long timeLeft = System.currentTimeMillis() - lastDivorce;
         return timeLeft >= 120000L;
      }
   }

   private void setDivorceCooldown(Player p) {
      this.divorceCooldown.put(p.getUniqueId(), System.currentTimeMillis());
   }

   private long getDivorceTimeLeft(Player p) {
      Long lastDivorce = (Long)this.divorceCooldown.get(p.getUniqueId());
      if (lastDivorce == null) {
         return 0L;
      } else {
         long timeLeft = 120000L - (System.currentTimeMillis() - lastDivorce);
         return Math.max(0L, timeLeft);
      }
   }

   private boolean isIncestuous(UUID player1, UUID player2) {
      List<String> children = this.plugin.getDataManager().getChildren(player1);
      if (children.contains(player2.toString())) {
         return true;
      } else {
         for(String child : children) {
            List<String> grandchildren = this.plugin.getDataManager().getChildren(UUID.fromString(child));
            if (grandchildren.contains(player2.toString())) {
               return true;
            }
         }

         List<String> player2Children = this.plugin.getDataManager().getChildren(player2);
         if (player2Children.contains(player1.toString())) {
            return true;
         } else {
            for(String child : player2Children) {
               List<String> grandchildren = this.plugin.getDataManager().getChildren(UUID.fromString(child));
               if (grandchildren.contains(player1.toString())) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private boolean isAscendant(UUID player, UUID target) {
      for(String parentStr : this.plugin.getDataManager().getParents(player)) {
         UUID parentUUID = UUID.fromString(parentStr);
         if (parentUUID.equals(target)) {
            return true;
         }

         if (this.isAscendant(parentUUID, target)) {
            return true;
         }
      }

      return false;
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (!(sender instanceof Player p)) {
         sender.sendMessage(this.plugin.getMessageManager().get("error.only-players"));
         return true;
      } else {
         String cmdName = command.getName().toLowerCase();
         this.logAction("========== COMANDO ==========");
         this.logAction("Player: " + p.getName());
         this.logAction("Comando: /" + cmdName);
         String var10001 = args.length > 0 ? String.join(", ", args) : "nenhum";
         this.logAction("Args: " + var10001);
         this.logAction("==============================");
         if (cmdName.equals("f")) {
            this.logAction("→ Processando: /f");
            if (args.length == 0) {
               this.mostrarArvore(p);
               return true;
            } else if (args[0].equalsIgnoreCase("criar")) {
               if (args.length < 2) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.criar.usage"));
                  return true;
               } else {
                  String name = args[1];
                  if (name.isBlank() || name.contains(".") || this.plugin.getDataManager().getPlayerFamily(p.getUniqueId()) != null) {
                     p.sendMessage("Nome invalido ou voce ja pertence a uma familia.");
                     return true;
                  }
                  if (this.plugin.getDataManager().familyExists(name)) {
                     p.sendMessage(this.plugin.getMessageManager().get("family.criar.already-exists"));
                     return true;
                  } else {
                     this.plugin.getDataManager().createFamily(name, p.getUniqueId());
                     p.sendMessage(this.plugin.getMessageManager().get("family.criar.success", "family", name));
                     this.logAction("→ Família criada: " + name);
                     return true;
                  }
               }
            } else if (args[0].equalsIgnoreCase("listar")) {
               if (args.length < 2) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.listar.usage"));
                  return true;
               } else {
                  String name = args[1];
                  if (!this.plugin.getDataManager().familyExists(name)) {
                     p.sendMessage(this.plugin.getMessageManager().get("family.listar.family-not-found"));
                     return true;
                  } else {
                     this.mostrarArvoreGenealogica(p, name);
                     return true;
                  }
               }
            } else if (args[0].equalsIgnoreCase("reload")) {
               if (!p.hasPermission("mfml.reload")) {
                  p.sendMessage(this.plugin.getMessageManager().get("error.no-permission"));
                  return true;
               } else {
                  this.plugin.getDataManager().reloadData();
                  p.sendMessage(this.plugin.getMessageManager().get("family.reload.success"));
                  this.logAction("→ Dados recarregados por " + p.getName());
                  return true;
               }
            } else if (args[0].equalsIgnoreCase("adicionar")) {
               if (args.length < 2) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.adicionar.usage"));
                  return true;
               } else {
                  String playerFamily = this.plugin.getDataManager().getPlayerFamily(p.getUniqueId());
                  if (playerFamily == null) {
                     p.sendMessage(this.plugin.getMessageManager().get("family.adicionar.not-in-family"));
                     return true;
                  } else {
                     String leaderUUID = this.plugin.getDataManager().getFamilyLeader(playerFamily);
                     if (!leaderUUID.equals(p.getUniqueId().toString())) {
                        p.sendMessage(this.plugin.getMessageManager().get("family.adicionar.not-leader"));
                        return true;
                     } else {
                        Player target = Bukkit.getPlayer(args[1]);
                        if (target == null) {
                           p.sendMessage(this.plugin.getMessageManager().get("error.player-not-found"));
                           return true;
                        } else if (this.plugin.getDataManager().getPlayerFamily(target.getUniqueId()) != null) {
                           p.sendMessage(this.plugin.getMessageManager().get("family.adicionar.player-already-in-family"));
                           return true;
                        } else {
                           this.plugin.getDataManager().addFamilyMember(playerFamily, target.getUniqueId());
                           p.sendMessage(this.plugin.getMessageManager().get("family.adicionar.success", "player", target.getName()));
                           target.sendMessage(this.plugin.getMessageManager().get("family.adicionar.target-message", "family", playerFamily));
                           var10001 = target.getName();
                           this.logAction("→ " + var10001 + " adicionado à família " + playerFamily);
                           return true;
                        }
                     }
                  }
               }
            } else if (args[0].equalsIgnoreCase("remover")) {
               String family = this.plugin.getDataManager().getPlayerFamily(p.getUniqueId());
               if (args.length != 2) {
                  p.sendMessage("§e/f remover <nome>");
               } else if (family == null || !p.getUniqueId().toString().equals(this.plugin.getDataManager().getFamilyLeader(family))) {
                  p.sendMessage("§cSomente o lider pode remover membros.");
               } else {
                  org.bukkit.OfflinePlayer target = OfflineMembers.resolve(plugin.getDataManager(), this.plugin.getDataManager().getFamilyMembers(family), args[1]);
                  if (target == null) p.sendMessage("§cMembro nao encontrado nesta familia.");
                  else if (target.getUniqueId().equals(p.getUniqueId())) p.sendMessage("§cO lider nao pode remover a si mesmo.");
                  else {
                     this.plugin.getDataManager().deleteFamilyMember(target.getUniqueId());
                     p.sendMessage("§aMembro removido: " + OfflineMembers.name(plugin.getDataManager(), target));
                     this.logAction(p.getName() + " removeu " + OfflineMembers.name(plugin.getDataManager(), target) + " da familia " + family);
                  }
               }
               return true;
            } else if (args[0].equalsIgnoreCase("desfazer")) {
               String playerFamily = this.plugin.getDataManager().getPlayerFamily(p.getUniqueId());
               if (playerFamily == null) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.desfazer.not-in-family"));
                  return true;
               } else {
                  String leaderUUID = this.plugin.getDataManager().getFamilyLeader(playerFamily);
                  if (!leaderUUID.equals(p.getUniqueId().toString())) {
                     p.sendMessage(this.plugin.getMessageManager().get("family.desfazer.not-leader"));
                     return true;
                  } else {
                     this.plugin.getDataManager().deleteFamily(playerFamily);
                     p.sendMessage(this.plugin.getMessageManager().get("family.desfazer.success"));
                     this.logAction("→ Família " + playerFamily + " desbandada por " + p.getName());
                     Bukkit.broadcastMessage(this.plugin.getMessageManager().get("family.desfazer.broadcast", "family", playerFamily));
                     return true;
                  }
               }
            } else {
               p.sendMessage(this.plugin.getMessageManager().get("family.help.tree"));
               p.sendMessage(this.plugin.getMessageManager().get("family.help.create"));
               p.sendMessage(this.plugin.getMessageManager().get("family.help.list"));
               p.sendMessage(this.plugin.getMessageManager().get("family.help.add"));
               p.sendMessage("§a/f remover <nome> §7- Remover membro, inclusive offline");
               p.sendMessage(this.plugin.getMessageManager().get("family.help.disband"));
               return true;
            }
         } else if (cmdName.equals("casar")) {
            this.logAction("→ Processando: /casar");
            if (!this.canMarry(p)) {
               long timeLeft = this.getMarriageTimeLeft(p);
               p.sendMessage("§4 ❌ §cAguarde " + (timeLeft / 1000L + 1L) + "s para casar novamente.");
               return true;
            } else if (args.length < 1) {
               this.logAction("  ✗ Erro: Sem argumentos");
               p.sendMessage(this.plugin.getMessageManager().get("family.casar.usage"));
               return true;
            } else {
               String targetName = args[0];
               this.logAction("  → Procurando player: " + targetName);
               Player target = Bukkit.getPlayer(targetName);
               if (target == null) {
                  this.logAction("  ✗ Erro: Player não encontrado");
                  p.sendMessage(this.plugin.getMessageManager().get("family.casar.player-not-found", "player", targetName));
                  return true;
               } else if (target.equals(p)) {
                  this.logAction("  ✗ Erro: Tentou casar consigo mesmo");
                  p.sendMessage(this.plugin.getMessageManager().get("family.casar.self-marry"));
                  return true;
               } else {
                  UUID playerPartner = this.plugin.getDataManager().getPartner(p.getUniqueId());
                  if (playerPartner != null) {
                     this.logAction("  ✗ Erro: Player já está casado");
                     p.sendMessage(this.plugin.getMessageManager().get("family.casar.already-married"));
                     return true;
                  } else {
                     UUID targetPartner = this.plugin.getDataManager().getPartner(target.getUniqueId());
                     if (targetPartner != null) {
                        this.logAction("  ✗ Erro: Target já está casado");
                        p.sendMessage(this.plugin.getMessageManager().get("family.casar.target-already-married"));
                        return true;
                     } else if (playerPartner != null && playerPartner.equals(target.getUniqueId())) {
                        this.logAction("  ✗ Erro: Já estão casados um com o outro");
                        p.sendMessage(this.plugin.getMessageManager().get("family.casar.already-married-together"));
                        return true;
                     } else {
                        String playerFamily = this.plugin.getDataManager().getPlayerFamily(p.getUniqueId());
                        String targetFamily = this.plugin.getDataManager().getPlayerFamily(target.getUniqueId());
                        if (playerFamily == null && targetFamily == null) {
                           this.logAction("  ✗ Erro: Nenhum tem família");
                           p.sendMessage(this.plugin.getMessageManager().get("family.casar.no-family"));
                           return true;
                        } else if (this.isIncestuous(p.getUniqueId(), target.getUniqueId())) {
                           this.logAction("  ✗ Erro: Tentativa de casamento incestuoso");
                           p.sendMessage(this.plugin.getMessageManager().get("family.casar.incestuous"));
                           return true;
                        } else if (!this.isAscendant(p.getUniqueId(), target.getUniqueId()) && !this.isAscendant(target.getUniqueId(), p.getUniqueId())) {
                           this.logAction("  ✓ SUCESSO: Pedido enviado para " + target.getName());
                           this.setMarriageCooldown(p);
                           this.setMarriageCooldown(target);
                           this.pendingMarriage.put(target.getUniqueId(), p.getUniqueId());
                           p.sendMessage(this.plugin.getMessageManager().get("family.casar.request-sent", "player", target.getName()));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.header"));
                           target.sendMessage(this.plugin.getMessageManager().get("family.casar.request-received", "player", p.getName()));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.accept"));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.deny"));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.footer"));
                           return true;
                        } else {
                           this.logAction("  ✗ Erro: Tentativa de casamento com ascendente");
                           p.sendMessage(this.plugin.getMessageManager().get("family.casar.ascendant"));
                           return true;
                        }
                     }
                  }
               }
            }
         } else if (cmdName.equals("casar-padre")) {
            this.logAction("→ Processando: /casar-padre");
            if (!p.hasPermission("mfml.padre")) {
               this.logAction("  ✗ Erro: Sem permissão");
               p.sendMessage(this.plugin.getMessageManager().get("error.no-permission"));
               return true;
            } else if (args.length < 2) {
               this.logAction("  ✗ Erro: Sem argumentos suficientes");
               p.sendMessage(this.plugin.getMessageManager().get("family.casar-padre.usage"));
               return true;
            } else {
               String targetName1 = args[0];
               String targetName2 = args[1];
               this.logAction("  → Procurando players: " + targetName1 + " e " + targetName2);
               Player player1 = Bukkit.getPlayer(targetName1);
               Player player2 = Bukkit.getPlayer(targetName2);
               if (player1 == null) {
                  this.logAction("  ✗ Erro: Player 1 não encontrado");
                  p.sendMessage(this.plugin.getMessageManager().get("family.casar-padre.player-not-found", "player", targetName1));
                  return true;
               } else if (player2 == null) {
                  this.logAction("  ✗ Erro: Player 2 não encontrado");
                  p.sendMessage(this.plugin.getMessageManager().get("family.casar-padre.player-not-found", "player", targetName2));
                  return true;
               } else if (!this.canMarry(player1)) {
                  long timeLeft = this.getMarriageTimeLeft(player1);
                  var10001 = player1.getName();
                  p.sendMessage("§c✗ " + var10001 + " está em cooldown de casamento! Aguarde " + (timeLeft / 1000L + 1L) + "s");
                  return true;
               } else if (!this.canMarry(player2)) {
                  long timeLeft = this.getMarriageTimeLeft(player2);
                  var10001 = player2.getName();
                  p.sendMessage("§c✗ " + var10001 + " está em cooldown de casamento! Aguarde " + (timeLeft / 1000L + 1L) + "s");
                  return true;
               } else if (player1.equals(player2)) {
                  this.logAction("  ✗ Erro: Tentou casar a mesma pessoa");
                  p.sendMessage(this.plugin.getMessageManager().get("family.casar.different-players"));
                  return true;
               } else {
                  UUID player1Partner = this.plugin.getDataManager().getPartner(player1.getUniqueId());
                  if (player1Partner != null) {
                     this.logAction("  ✗ Erro: Player 1 já está casado");
                     p.sendMessage(this.plugin.getMessageManager().get("family.casar.player-already-married", "player", player1.getName()));
                     return true;
                  } else {
                     UUID player2Partner = this.plugin.getDataManager().getPartner(player2.getUniqueId());
                     if (player2Partner != null) {
                        this.logAction("  ✗ Erro: Player 2 já está casado");
                        p.sendMessage(this.plugin.getMessageManager().get("family.casar.player-already-married", "player", player2.getName()));
                        return true;
                     } else if (player1Partner != null && player1Partner.equals(player2.getUniqueId())) {
                        this.logAction("  ✗ Erro: Já estão casados um com o outro");
                        p.sendMessage(this.plugin.getMessageManager().get("family.casar.already-married-together"));
                        return true;
                     } else if (this.isIncestuous(player1.getUniqueId(), player2.getUniqueId())) {
                        this.logAction("  ✗ Erro: Tentativa de casamento incestuoso");
                        p.sendMessage(this.plugin.getMessageManager().get("family.casar.incestuous-padre"));
                        return true;
                     } else {
                        PendingPriestMarriage pendingMarriage = new PendingPriestMarriage(player1.getUniqueId(), player2.getUniqueId(), p.getUniqueId());
                        String key = pendingMarriage.getKey();
                        this.pendingPriestMarriages.put(key, pendingMarriage);
                        var10001 = player1.getName();
                        this.logAction("  ✓ SUCESSO: Pedidos enviados para " + var10001 + " e " + player2.getName());
                        player1.sendMessage(this.plugin.getMessageManager().get("family.request.header"));
                        player1.sendMessage(this.plugin.getMessageManager().get("family.casar-padre.request-received", "priest", p.getName(), "player", player2.getName()));
                        player1.sendMessage(this.plugin.getMessageManager().get("family.request.accept"));
                        player1.sendMessage(this.plugin.getMessageManager().get("family.request.deny"));
                        player1.sendMessage(this.plugin.getMessageManager().get("family.request.footer"));
                        player2.sendMessage(this.plugin.getMessageManager().get("family.request.header"));
                        player2.sendMessage(this.plugin.getMessageManager().get("family.casar-padre.request-received", "priest", p.getName(), "player", player1.getName()));
                        player2.sendMessage(this.plugin.getMessageManager().get("family.request.accept"));
                        player2.sendMessage(this.plugin.getMessageManager().get("family.request.deny"));
                        player2.sendMessage(this.plugin.getMessageManager().get("family.request.footer"));
                        p.sendMessage(this.plugin.getMessageManager().get("family.casar-padre.request-sent"));
                        return true;
                     }
                  }
               }
            }
         } else if (cmdName.equals("aceitar-fm")) {
            this.logAction("→ Processando: /aceitar-fm");
            this.logAction("  → UUID do player: " + p.getUniqueId().toString());
            this.logAction("  → Casamentos pendentes: " + this.pendingMarriage.size());
            this.logAction("  → Casamentos com padre: " + this.pendingPriestMarriages.size());
            this.logAction("  → Adoções pendentes: " + this.pendingAdoption.size());
            if (this.pendingMarriage.containsKey(p.getUniqueId())) {
               this.logAction("  → ENCONTRADO: Casamento simples pendente");
               UUID requesterId = (UUID)this.pendingMarriage.remove(p.getUniqueId());
               Player requester = Bukkit.getPlayer(requesterId);
               if (requester == null) {
                  this.logAction("  ✗ Erro: Requester não encontrado");
                  p.sendMessage("§cJogador não encontrado!");
                  return true;
               } else {
                  var10001 = p.getName();
                  this.logAction("  ✓ CASAMENTO ACEITO: " + var10001 + " + " + requester.getName());
                  p.sendMessage("§a✓ Você aceitou o pedido de casamento de §b" + requester.getName() + "§a!");
                  p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                  requester.playSound(requester.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                  this.plugin.getDataManager().setPartner(p.getUniqueId(), requester.getUniqueId());
                  String playerFamily = this.plugin.getDataManager().getPlayerFamily(p.getUniqueId());
                  String requesterFamily = this.plugin.getDataManager().getPlayerFamily(requester.getUniqueId());
                  if (playerFamily != null && requesterFamily == null) {
                     this.plugin.getDataManager().addFamilyMember(playerFamily, requester.getUniqueId());
                  } else if (requesterFamily != null && playerFamily == null) {
                     this.plugin.getDataManager().addFamilyMember(requesterFamily, p.getUniqueId());
                  }

                  p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                  requester.playSound(requester.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                  p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add((double)0.0F, (double)2.0F, (double)0.0F), 20);
                  requester.getWorld().spawnParticle(Particle.HEART, requester.getLocation().add((double)0.0F, (double)2.0F, (double)0.0F), 20);
                  Bukkit.broadcastMessage(this.plugin.getMessageManager().get("family.casamento.broadcast", "player1", requester.getName(), "player2", p.getName()));
                  this.logAction("  ✓ Casamento registrado e broadcast enviado");
                  return true;
               }
            } else {
               this.logAction("  → Nenhum casamento simples. Verificando casamento com padre...");
               this.logAction("  → Total de casamentos com padre: " + this.pendingPriestMarriages.size());

               for(String key : new ArrayList<>(this.pendingPriestMarriages.keySet())) {
                  PendingPriestMarriage pm = (PendingPriestMarriage)this.pendingPriestMarriages.get(key);
                  this.logAction("  → Verificando chave: " + key);
                  this.logAction("     Player1: " + pm.player1.toString());
                  this.logAction("     Player2: " + pm.player2.toString());
                  this.logAction("     Atual: " + p.getUniqueId().toString());
                  if (pm.player1.equals(p.getUniqueId())) {
                     this.logAction("  → ENCONTRADO: Casamento com Padre (player1)");
                     pm.player1Accepted = true;
                     this.logAction("  → Player1 aceitou, aguardando player2");
                     Player player2 = Bukkit.getPlayer(pm.player2);
                     Player priest = Bukkit.getPlayer(pm.priest);
                     var10001 = player2 != null ? player2.getName() : "[lang]traduzirtts[args][arg]Jogador desconectado[/arg][arg]Jugador desconectado[/arg][arg]Player disconnected[/arg][/args][/lang]";
                     p.sendMessage("§2 ● §a[lang]traduzirtts[args][arg]Você aceitou o pedido de casamento! Aguardando a aceitação de[/arg][arg]¡Aceptaste la propuesta de matrimonio! Esperando la aceptación de[/arg][arg]You accepted the marriage proposal! Waiting for acceptance from[/arg][/args][/lang] §b" + var10001 + "§a.");
                     if (player2 != null) {
                        player2.sendMessage(this.plugin.getMessageManager().get("family.acceptation.player-accepted", "player", p.getName()));
                     }

                     p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                     if (pm.player2Accepted) {
                        this.logAction("  → Ambos aceitaram, iniciando cerimônia");
                        this.executePriestMarriage(p, player2, priest, pm);
                     } else {
                        this.logAction("  → Aguardando aceitação de player2");
                     }

                     return true;
                  }

                  if (pm.player2.equals(p.getUniqueId())) {
                     this.logAction("  → ENCONTRADO: Casamento com Padre (player2)");
                     pm.player2Accepted = true;
                     this.logAction("  → Player2 aceitou, aguardando player1");
                     Player player1 = Bukkit.getPlayer(pm.player1);
                     Player priest = Bukkit.getPlayer(pm.priest);
                     var10001 = player1 != null ? player1.getName() : "jogador desconectado";
                     p.sendMessage("§a● Você aceitou o pedido de casamento! Aguardando a aceitação de §b" + var10001 + "§a.");
                     if (player1 != null) {
                        player1.sendMessage(this.plugin.getMessageManager().get("family.acceptation.player-accepted", "player", p.getName()));
                     }

                     p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                     if (pm.player1Accepted) {
                        this.logAction("  → Ambos aceitaram, iniciando cerimônia");
                        this.executePriestMarriage(player1, p, priest, pm);
                     } else {
                        this.logAction("  → Aguardando aceitação de player1");
                     }

                     return true;
                  }
               }

               this.logAction("  → Nenhum casamento com padre encontrado. Verificando adoções...");
               if (!this.pendingAdoption.containsKey(p.getUniqueId())) {
                  this.logAction("  ✗ Nenhum pedido pendente encontrado (casamento, padre ou adoção)");
                  p.sendMessage(this.plugin.getMessageManager().get("family.pendente.none"));
                  return true;
               } else {
                  this.logAction("  → ENCONTRADO: Adoção pendente");
                  UUID requesterId = (UUID)this.pendingAdoption.remove(p.getUniqueId());
                  Player requester = Bukkit.getPlayer(requesterId);
                  if (requester == null) {
                     this.logAction("  ✗ Erro: Requester não encontrado");
                     p.sendMessage(this.plugin.getMessageManager().get("error.player-not-found"));
                     return true;
                  } else {
                     var10001 = requester.getName();
                     this.logAction("  ✓ ADOÇÃO ACEITA: " + var10001 + " adotou " + p.getName());
                     this.plugin.getDataManager().addChild(requester.getUniqueId(), p.getUniqueId());
                     UUID requesterPartner = this.plugin.getDataManager().getPartner(requester.getUniqueId());
                     if (requesterPartner != null) {
                        this.plugin.getDataManager().addChild(requesterPartner, p.getUniqueId());
                     }

                     String adotanteFamily = this.plugin.getDataManager().getPlayerFamily(requester.getUniqueId());
                     if (adotanteFamily != null) {
                        this.plugin.getDataManager().addFamilyMember(adotanteFamily, p.getUniqueId());

                        for(String filho : this.plugin.getDataManager().getChildren(p.getUniqueId())) {
                           this.plugin.getDataManager().addFamilyMember(adotanteFamily, UUID.fromString(filho));
                        }
                     }

                     p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                     requester.playSound(requester.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                     Bukkit.broadcastMessage(this.plugin.getMessageManager().get("family.adocao.broadcast", "child", p.getName(), "parent", requester.getName()));
                     return true;
                  }
               }
            }
         } else if (!cmdName.equals("recusar")) {
            if (cmdName.equals("divorciar")) {
               this.logAction("→ Processando: /divorciar");
               if (!this.canDivorce(p)) {
                  long timeLeft = this.getDivorceTimeLeft(p);
                  p.sendMessage("§4 ❌ §c[lang]traduzirtts[args][arg]Aguarde[/arg][arg]Espera[/arg][arg]Wait[/arg][/args][/lang] " + (timeLeft / 1000L + 1L) + "s [lang]traduzirtts[args][arg]para usar esse comando novamente[/arg][arg]para usar esse comando nuevamente[/arg][arg]to use this command again[/arg][/args][/lang].");
                  return true;
               } else {
                  UUID partnerID = this.plugin.getDataManager().getPartner(p.getUniqueId());
                  if (partnerID == null) {
                     this.logAction("  ✗ Erro: Não está casado");
                     p.sendMessage(this.plugin.getMessageManager().get("error.not-married"));
                     return true;
                  } else {
                     this.plugin.getDataManager().setPartner(p.getUniqueId(), (UUID)null);
                     this.plugin.getDataManager().setPartner(partnerID, (UUID)null);
                     this.plugin.getDataManager().deleteFamilyMember(partnerID);
                     String partnerName = Bukkit.getOfflinePlayer(partnerID).getName();
                     var10001 = p.getName();
                     this.logAction("  ✓ Divórcio: " + var10001 + " de " + partnerName);
                     this.setDivorceCooldown(p);
                     String var10000 = p.getName();
                     Bukkit.broadcastMessage("§4 ❤§f " + var10000 + " §c[lang]traduzirtts[args][arg]se divorciou de[/arg][arg]se divorció de[/arg][arg]divorced[/arg][/args][/lang]§f " + partnerName + "§c.");
                     Player partner = Bukkit.getPlayer(partnerID);
                     if (partner != null) {
                     }

                     return true;
                  }
               }
            } else if (cmdName.equals("beijar")) {
               this.logAction("→ Processando: /beijar");
               if (args.length < 1) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.beijar.usage"));
                  return true;
               } else if (!this.canKiss(p)) {
                  long timeLeft = this.getKissTimeLeft(p);
                  p.sendMessage(this.plugin.getMessageManager().get("family.beijar.cooldown", "time", String.valueOf(timeLeft / 1000L + 1L)));
                  return true;
               } else {
                  Player target = Bukkit.getPlayer(args[0]);
                  if (target == null) {
                     this.logAction("  ✗ Erro: Player não encontrado");
                     p.sendMessage(this.plugin.getMessageManager().get("error.player-not-found"));
                     return true;
                  } else {
                     UUID partner = this.plugin.getDataManager().getPartner(p.getUniqueId());
                     if (partner != null && partner.equals(target.getUniqueId())) {
                        var10001 = p.getName();
                        this.logAction("  ✓ Beijo: " + var10001 + " beijou " + target.getName());
                        this.setKissCooldown(p);
                        p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add((double)0.0F, (double)1.5F, (double)0.0F), 15);
                        target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add((double)0.0F, (double)1.5F, (double)0.0F), 15);
                        p.sendTitle("§c§c❤", "");
                        target.sendTitle("§c§c❤", "");
                        p.sendMessage(this.plugin.getMessageManager().get("family.beijar.success", "player", target.getName()));
                        target.sendMessage(this.plugin.getMessageManager().get("family.beijar.kissed", "player", p.getName()));
                        return true;
                     } else {
                        this.logAction("  ✗ Erro: Não é parceiro");
                        p.sendMessage(this.plugin.getMessageManager().get("family.beijar.not-partner"));
                        return true;
                     }
                  }
               }
            } else if (cmdName.equals("adotar")) {
               this.logAction("→ Processando: /adotar");
               if (args.length < 1) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.adotar.usage"));
                  return true;
               } else {
                  Player target = Bukkit.getPlayer(args[0]);
                  this.logAction("  → Procurando player: " + args[0]);
                  if (target == null) {
                     this.logAction("  ✗ Erro: Player não encontrado");
                     p.sendMessage(this.plugin.getMessageManager().get("error.player-not-found"));
                     return true;
                  } else if (target.equals(p)) {
                     this.logAction("  ✗ Erro: Tentou adotar a si mesmo");
                     p.sendMessage(this.plugin.getMessageManager().get("family.adotar.self"));
                     return true;
                  } else if (this.isAscendant(p.getUniqueId(), target.getUniqueId())) {
                     this.logAction("  ✗ Erro: Tentou adotar ascendente");
                     p.sendMessage(this.plugin.getMessageManager().get("family.adotar.cannot-adopt-ascendant"));
                     return true;
                  } else {
                     UUID playerPartner = this.plugin.getDataManager().getPartner(p.getUniqueId());
                     if (playerPartner != null && playerPartner.equals(target.getUniqueId())) {
                        this.logAction("  ✗ Erro: Tentou adotar seu cônjuge");
                        p.sendMessage(this.plugin.getMessageManager().get("family.adotar.cannot-adopt-partner"));
                        return true;
                     } else {
                        String adotanteFamily = this.plugin.getDataManager().getPlayerFamily(p.getUniqueId());
                        if (adotanteFamily == null) {
                           this.logAction("  ✗ Erro: Não tem família");
                           p.sendMessage(this.plugin.getMessageManager().get("family.adotar.not-in-family"));
                           return true;
                        } else {
                           this.logAction("  ✓ SUCESSO: Pedido enviado para " + target.getName());
                           this.pendingAdoption.put(target.getUniqueId(), p.getUniqueId());
                           p.sendMessage(this.plugin.getMessageManager().get("family.adotar.request-sent", "player", target.getName()));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.header"));
                           target.sendMessage(this.plugin.getMessageManager().get("family.adotar.request-received", "player", p.getName()));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.accept"));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.deny"));
                           target.sendMessage(this.plugin.getMessageManager().get("family.request.footer"));
                           return true;
                        }
                     }
                  }
               }
            } else if (cmdName.equals("deserdar")) {
               this.logAction("→ Processando: /deserdar");
               if (args.length < 1) {
                  p.sendMessage(this.plugin.getMessageManager().get("family.deserdar.usage"));
                  return true;
               } else {
                  org.bukkit.OfflinePlayer target = OfflineMembers.resolve(plugin.getDataManager(), this.plugin.getDataManager().getChildren(p.getUniqueId()), args[0]);
                  if (target == null) {
                     this.logAction("  ✗ Erro: Player não encontrado");
                     p.sendMessage(this.plugin.getMessageManager().get("error.player-not-found"));
                     return true;
                  } else {
                     List<String> children = this.plugin.getDataManager().getChildren(p.getUniqueId());
                     if (!children.contains(target.getUniqueId().toString())) {
                        this.logAction("  ✗ Erro: Não é filho");
                        p.sendMessage(this.plugin.getMessageManager().get("family.deserdar.not-child", "player", OfflineMembers.name(plugin.getDataManager(), target)));
                        return true;
                     } else {
                        this.plugin.getDataManager().removeChild(p.getUniqueId(), target.getUniqueId());
                        var10001 = p.getName();
                        this.logAction("  ✓ Deserdação: " + var10001 + " deserdou " + OfflineMembers.name(plugin.getDataManager(), target));
                        Bukkit.broadcastMessage(this.plugin.getMessageManager().get("family.deserdar.broadcast", "parent", p.getName(), "child", OfflineMembers.name(plugin.getDataManager(), target)));
                        return true;
                     }
                  }
               }
            } else if (cmdName.equals("tpc")) {
               this.logAction("→ Processando: /tpc");
               UUID partnerID = this.plugin.getDataManager().getPartner(p.getUniqueId());
               if (partnerID == null) {
                  this.logAction("  ✗ Erro: Não está casado");
                  p.sendMessage("§c✗ Você não está casado!");
                  return true;
               } else {
                  Player partner = Bukkit.getPlayer(partnerID);
                  if (partner == null) {
                     this.logAction("  ✗ Erro: Partner offline");
                     p.sendMessage("§c✗ Seu cônjuge não está online!");
                     return true;
                  } else if (this.pendingTeleports.containsKey(p.getUniqueId())) {
                     p.sendMessage("§c✗ Você já tem um teleporte pendente!");
                     return true;
                  } else {
                     this.logAction("  → TP iniciado para " + partner.getName());
                     this.pendingTeleports.put(p.getUniqueId(), new PendingTeleport(p.getUniqueId(), partnerID, p.getLocation().clone()));
                     p.sendMessage("§5 ❤ §d Teleportando para seu cônjuge em §c3 segundos... §dNão se mova!");
                     Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
                        PendingTeleport pt = (PendingTeleport)this.pendingTeleports.get(p.getUniqueId());
                        if (pt != null) {
                           if (!p.getLocation().getBlock().equals(pt.startLocation.getBlock())) {
                              p.sendMessage("§c✗ Teleporte cancelado! Você se moveu.");
                              this.pendingTeleports.remove(p.getUniqueId());
                              this.logAction("  ✗ TP cancelado: Player se moveu");
                           } else {
                              Player finalPartner = Bukkit.getPlayer(pt.partner);
                              if (finalPartner == null) {
                                 p.sendMessage("§c✗ Seu cônjuge saiu do jogo!");
                                 this.pendingTeleports.remove(p.getUniqueId());
                                 this.logAction("  ✗ TP cancelado: Partner offline");
                              } else {
                                 p.teleport(finalPartner.getLocation());
                                 p.sendMessage("§5 ❤ §d Teleportado para seu cônjuge!");
                                 finalPartner.sendMessage("§5 ❤ §d Seu cônjuge se teleportou para você!");
                                 p.playSound(p.getLocation(), Sound.ENTITY_ENDER_EYE_LAUNCH, 1.0F, 1.0F);
                                 finalPartner.playSound(finalPartner.getLocation(), Sound.ENTITY_ENDER_EYE_LAUNCH, 1.0F, 1.0F);
                                 this.pendingTeleports.remove(p.getUniqueId());
                                 this.logAction("  ✓ TP executado para " + finalPartner.getName());
                              }
                           }
                        }
                     }, 60L);
                     return true;
                  }
               }
            } else {
               this.logAction("  ✗ Comando não reconhecido: " + cmdName);
               p.sendMessage(this.plugin.getMessageManager().get("error.unknown-command"));
               return false;
            }
         } else {
            this.logAction("→ Processando: /recusar");
            if (this.pendingMarriage.containsKey(p.getUniqueId())) {
               this.logAction("  → Tipo: Casamento recusado");
               UUID requesterId = (UUID)this.pendingMarriage.remove(p.getUniqueId());
               Player requester = Bukkit.getPlayer(requesterId);
               p.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.marriage-denied"));
               if (requester != null) {
                  requester.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.marriage-rejected", "player", p.getName()));
               }

               return true;
            } else {
               for(String key : new ArrayList<>(this.pendingPriestMarriages.keySet())) {
                  PendingPriestMarriage pm = (PendingPriestMarriage)this.pendingPriestMarriages.get(key);
                  if (pm.player1.equals(p.getUniqueId()) || pm.player2.equals(p.getUniqueId())) {
                     this.logAction("  → Tipo: Casamento com Padre recusado");
                     Player player1 = Bukkit.getPlayer(pm.player1);
                     Player player2 = Bukkit.getPlayer(pm.player2);
                     Player priest = Bukkit.getPlayer(pm.priest);
                     this.pendingPriestMarriages.remove(key);
                     p.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.marriage-denied"));
                     if (player1 != null && !player1.equals(p)) {
                        player1.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.marriage-rejected", "player", p.getName()));
                     }

                     if (player2 != null && !player2.equals(p)) {
                        player2.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.marriage-rejected", "player", p.getName()));
                     }

                     if (priest != null && !priest.equals(p)) {
                        priest.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.marriage-rejected", "player", p.getName()));
                     }

                     return true;
                  }
               }

               if (this.pendingAdoption.containsKey(p.getUniqueId())) {
                  this.logAction("  → Tipo: Adoção recusada");
                  UUID requesterId = (UUID)this.pendingAdoption.remove(p.getUniqueId());
                  Player requester = Bukkit.getPlayer(requesterId);
                  p.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.adoption-denied"));
                  if (requester != null) {
                     requester.sendMessage(this.plugin.getMessageManager().get("family.rejeicao.adoption-rejected", "player", p.getName()));
                  }

                  return true;
               } else {
                  this.logAction("  ✗ Erro: Nenhum pedido pendente");
                  p.sendMessage(this.plugin.getMessageManager().get("family.pendente.none"));
                  return true;
               }
            }
         }
      }
   }

   private void mostrarArvore(Player p) {
      UUID rootUUID = p.getUniqueId();
      String playerName = p.getName();
      String familyName = this.plugin.getDataManager().getPlayerFamily(rootUUID);
      String header = familyName != null ? "§2§l ⌂ §a§lÁrvore Genealógica §r§8- §7 " + familyName : "§2§l ⌂ §a§lÁrvore Genealógica";
      p.sendMessage(header);
      List<String> parents = this.plugin.getDataManager().getParents(rootUUID);
      List<String> children = this.plugin.getDataManager().getChildren(rootUUID);
      if (!parents.isEmpty()) {
         List<UUID> shownUUIDs = new ArrayList();

         for(String parentStr : parents) {
            UUID parentUUID = UUID.fromString(parentStr);
            List<String> grandparents = this.plugin.getDataManager().getParents(parentUUID);
            if (!grandparents.isEmpty()) {
               for(String gpStr : grandparents) {
                  UUID gpUUID = UUID.fromString(gpStr);
                  String gpName = Bukkit.getOfflinePlayer(gpUUID).getName();
                  if (gpName == null) {
                     gpName = "?";
                  }

                  p.sendMessage("§9  " + gpName);
               }
            }

            this.mostrarArvoreRecursivaComFamilia(p, parentUUID, "", familyName, shownUUIDs);
         }

         if (!children.isEmpty()) {
            UUID partner = this.plugin.getDataManager().getPartner(rootUUID);
            String header2 = "§d  ├─ SEUS FILHOS:";
            p.sendMessage(header2);
            List<UUID> shownChildren = new ArrayList();
            shownChildren.add(rootUUID);
            if (partner != null) {
               shownChildren.add(partner);
            }

            List<UUID> childrenUUIDs = new ArrayList();

            for(String childStr : children) {
               childrenUUIDs.add(UUID.fromString(childStr));
            }

            for(int i = 0; i < childrenUUIDs.size(); ++i) {
               UUID childUUID = (UUID)childrenUUIDs.get(i);
               boolean isLast = i == childrenUUIDs.size() - 1;
               String connector = isLast ? "  └─ " : "  ├─ ";
               String newPrefix = isLast ? "     " : "  │  ";
               String childName = Bukkit.getOfflinePlayer(childUUID).getName();
               if (childName == null) {
                  childName = "?";
               }

               List<String> grandchildren = this.plugin.getDataManager().getChildren(childUUID);
               UUID childPartner = this.plugin.getDataManager().getPartner(childUUID);
               if (childPartner != null) {
                  String childPartnerName = Bukkit.getOfflinePlayer(childPartner).getName();
                  if (childPartnerName == null) {
                     childPartnerName = "?";
                  }

                  p.sendMessage("§2" + connector + "§f" + childName + " §c❤ §f" + childPartnerName);
               } else {
                  p.sendMessage("§2" + connector + "§f" + childName);
               }

               if (!grandchildren.isEmpty()) {
                  this.mostrarArvoreRecursivaComFamilia(p, childUUID, newPrefix, familyName, shownChildren);
               }
            }
         }
      } else {
         UUID partner = this.plugin.getDataManager().getPartner(rootUUID);
         String header2 = "§2├ §f" + playerName;
         if (partner != null) {
            String partnerName = Bukkit.getOfflinePlayer(partner).getName();
            if (partnerName == null) {
               partnerName = "?";
            }

            header2 = header2 + " §c§c❤ §f" + partnerName;
         }

         p.sendMessage(header2);
         if (!children.isEmpty()) {
            List<UUID> shownUUIDs = new ArrayList();
            shownUUIDs.add(rootUUID);
            if (partner != null) {
               shownUUIDs.add(partner);
            }

            List<UUID> childrenUUIDs = new ArrayList();

            for(String childStr : children) {
               childrenUUIDs.add(UUID.fromString(childStr));
            }

            for(int i = 0; i < childrenUUIDs.size(); ++i) {
               UUID childUUID = (UUID)childrenUUIDs.get(i);
               boolean isLast = i == childrenUUIDs.size() - 1;
               String connector = isLast ? "└─ " : "├─ ";
               String newPrefix = isLast ? "    " : "│   ";
               String childName = Bukkit.getOfflinePlayer(childUUID).getName();
               if (childName == null) {
                  childName = "?";
               }

               List<String> grandchildren = this.plugin.getDataManager().getChildren(childUUID);
               if (!grandchildren.isEmpty()) {
                  UUID childPartner = this.plugin.getDataManager().getPartner(childUUID);
                  if (childPartner != null) {
                     String childPartnerName = Bukkit.getOfflinePlayer(childPartner).getName();
                     if (childPartnerName == null) {
                        childPartnerName = "?";
                     }

                     p.sendMessage("§f" + connector + childName + " §c❤ §f" + childPartnerName);
                  } else {
                     p.sendMessage("§f" + connector + childName);
                  }

                  this.mostrarArvoreRecursivaComFamilia(p, childUUID, newPrefix, familyName, shownUUIDs);
               } else {
                  UUID childPartner = this.plugin.getDataManager().getPartner(childUUID);
                  if (childPartner != null) {
                     String childPartnerName = Bukkit.getOfflinePlayer(childPartner).getName();
                     if (childPartnerName == null) {
                        childPartnerName = "?";
                     }

                     p.sendMessage("§2" + connector + "§a" + childName + " §c❤ §f" + childPartnerName);
                  } else {
                     p.sendMessage("§2" + connector + "§a" + childName);
                  }
               }
            }
         }
      }

      p.sendMessage("");
   }

   private void mostrarArvoreGenealogica(Player p, String familyName) {
      List<String> members = this.plugin.getDataManager().getFamilyMembers(familyName);
      p.sendMessage("§2§l ⌂ §a§lÁrvore Genealógica §r§8- §7 " + familyName.toUpperCase());
      List<UUID> roots = new ArrayList();
      List<UUID> shownUUIDs = new ArrayList();

      for(String memberStr : members) {
         UUID memberUUID = UUID.fromString(memberStr);
         List<String> parents = this.plugin.getDataManager().getParents(memberUUID);
         if (parents.isEmpty()) {
            roots.add(memberUUID);
         }
      }

      List<UUID> finalRoots = new ArrayList();

      for(UUID root : roots) {
         UUID partner = this.plugin.getDataManager().getPartner(root);
         if (partner == null || !roots.contains(partner) || root.toString().compareTo(partner.toString()) < 0) {
            finalRoots.add(root);
         }
      }

      if (!finalRoots.isEmpty()) {
         for(UUID root : finalRoots) {
            this.mostrarArvoreRecursivaComFamilia(p, root, "", familyName, shownUUIDs);
         }
      } else {
         p.sendMessage("§dMembros da família " + familyName + ":");

         for(String memberStr : members) {
            UUID memberUUID = UUID.fromString(memberStr);
            String name = Bukkit.getOfflinePlayer(memberUUID).getName();
            if (name == null) {
               name = "?";
            }

            UUID partner = this.plugin.getDataManager().getPartner(memberUUID);
            if (partner != null && !shownUUIDs.contains(partner)) {
               String partnerName = Bukkit.getOfflinePlayer(partner).getName();
               if (partnerName == null) {
                  partnerName = "?";
               }

               p.sendMessage("§7- §2§f" + name + " §c§c❤ §f" + partnerName);
               shownUUIDs.add(memberUUID);
               shownUUIDs.add(partner);
            } else if (!shownUUIDs.contains(memberUUID)) {
               p.sendMessage("§7- §2§f" + name);
               shownUUIDs.add(memberUUID);
            }
         }
      }

      p.sendMessage("");
   }

   private void mostrarArvoreRecursivaComFamilia(Player p, UUID personUUID, String prefix, String familyName, List<UUID> shownUUIDs) {
      if (!shownUUIDs.contains(personUUID)) {
         String name = Bukkit.getOfflinePlayer(personUUID).getName();
         if (name == null) {
            name = "?";
         }

         UUID partner = this.plugin.getDataManager().getPartner(personUUID);
         List<String> children = this.plugin.getDataManager().getChildren(personUUID);
         if (partner != null && !shownUUIDs.contains(partner)) {
            String partnerName = Bukkit.getOfflinePlayer(partner).getName();
            if (partnerName == null) {
               partnerName = "?";
            }

            p.sendMessage(prefix + "§f" + name + " §c§c❤ §f" + partnerName);
            shownUUIDs.add(personUUID);
            shownUUIDs.add(partner);
         } else if (!shownUUIDs.contains(personUUID)) {
            p.sendMessage(prefix + "§f" + name);
            shownUUIDs.add(personUUID);
         }

         List<UUID> childrenToShow = new ArrayList();

         for(String childStr : children) {
            UUID childUUID = UUID.fromString(childStr);
            if (!shownUUIDs.contains(childUUID)) {
               childrenToShow.add(childUUID);
            }
         }

         for(int i = 0; i < childrenToShow.size(); ++i) {
            UUID childUUID = (UUID)childrenToShow.get(i);
            boolean isLast = i == childrenToShow.size() - 1;
            String connector = isLast ? "└─ " : "├─ ";
            String newPrefix = prefix + (isLast ? "    " : "│   ");
            String childName = Bukkit.getOfflinePlayer(childUUID).getName();
            if (childName == null) {
               childName = "?";
            }

            List<String> grandchildren = this.plugin.getDataManager().getChildren(childUUID);
            if (!grandchildren.isEmpty()) {
               UUID childPartner = this.plugin.getDataManager().getPartner(childUUID);
               if (childPartner != null) {
                  String childPartnerName = Bukkit.getOfflinePlayer(childPartner).getName();
                  if (childPartnerName == null) {
                     childPartnerName = "?";
                  }

                  p.sendMessage(prefix + "§2" + connector + "§a" + childName + " §c❤ §f" + childPartnerName);
               } else {
                  p.sendMessage(prefix + "§2" + connector + "§a" + childName);
               }

               this.mostrarArvoreRecursivaComFamilia(p, childUUID, newPrefix, familyName, shownUUIDs);
            } else {
               UUID childPartner = this.plugin.getDataManager().getPartner(childUUID);
               if (childPartner != null) {
                  String childPartnerName = Bukkit.getOfflinePlayer(childPartner).getName();
                  if (childPartnerName == null) {
                     childPartnerName = "?";
                  }

                  p.sendMessage(prefix + "§c" + connector + "§f" + childName + " §c❤ §f" + childPartnerName);
               } else {
                  p.sendMessage(prefix + "§c" + connector + "§f" + childName);
               }
            }
         }

      }
   }

   private void executePriestMarriage(final Player player1, final Player player2, final Player priest, PendingPriestMarriage pm) {
      if (player1 != null && player2 != null && priest != null) {
         if (pm.ceremonyStarted) {
            this.logAction("  ✗ Cerimônia já iniciada, prevenindo duplicação");
         } else {
            pm.ceremonyStarted = true;
            this.pendingPriestMarriages.remove(pm.getKey());
            final String priest_name = priest.getName();
            final String p1_name = player1.getName();
            final String p2_name = player2.getName();
            final List<Player> nearbyPlayers = this.getNearbyPlayers(priest, 50);
            if (nearbyPlayers != null && !nearbyPlayers.isEmpty()) {
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.header"));
                  }
               }, 0L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.welcome", "priest", priest_name));
                  }
               }, 60L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.vows", "priest", priest_name));
                  }
               }, 140L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.question1-priest", "priest", priest_name, "player1", p1_name, "player2", p2_name));
                  }
               }, 240L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.acceptance-priest", "player", p1_name, "player1", p1_name));
                  }
               }, 380L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.question2-priest", "priest", priest_name, "player2", p2_name, "player1", p1_name));
                  }
               }, 520L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.acceptance-priest", "player", p2_name, "player2", p2_name));
                  }
               }, 660L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.conclusion1", "priest", priest_name));
                     FamilyCommands.this.broadcastMessage(nearbyPlayers, FamilyCommands.this.plugin.getMessageManager().get("family.cerimonia.footer"));
                  }
               }, 800L);
               Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, new Runnable() {
                  public void run() {
                     if (player1.isOnline()) {
                        player1.playSound(player1.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                        player1.getWorld().spawnParticle(Particle.HEART, player1.getLocation().add((double)0.0F, (double)2.0F, (double)0.0F), 30);
                     }

                     if (player2.isOnline()) {
                        player2.playSound(player2.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                        player2.getWorld().spawnParticle(Particle.HEART, player2.getLocation().add((double)0.0F, (double)2.0F, (double)0.0F), 30);
                     }

                     if (priest.isOnline()) {
                        priest.playSound(priest.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
                     }

                     FamilyCommands.this.plugin.getDataManager().setPartner(player1.getUniqueId(), player2.getUniqueId());
                     String player1Family = FamilyCommands.this.plugin.getDataManager().getPlayerFamily(player1.getUniqueId());
                     String player2Family = FamilyCommands.this.plugin.getDataManager().getPlayerFamily(player2.getUniqueId());
                     if (player1Family != null && player2Family == null) {
                        FamilyCommands.this.plugin.getDataManager().addFamilyMember(player1Family, player2.getUniqueId());
                     } else if (player2Family != null && player1Family == null) {
                        FamilyCommands.this.plugin.getDataManager().addFamilyMember(player2Family, player1.getUniqueId());
                     }

                     Bukkit.broadcastMessage(FamilyCommands.this.plugin.getMessageManager().get("family.casamento.broadcast-padre", "player1", p1_name, "player2", p2_name));
                     FamilyCommands.this.logAction("✓ CASAMENTO COM PADRE: " + p1_name + " + " + p2_name + " (Padre: " + priest_name + ")");
                  }
               }, 820L);
            } else {
               this.logAction("  ✗ Erro: Nenhum jogador próximo para cerimônia");
            }
         }
      }
   }

   private List<Player> getNearbyPlayers(Player center, int radius) {
      List<Player> nearby = new ArrayList();

      for(Player p : Bukkit.getOnlinePlayers()) {
         if (p.getWorld().equals(center.getWorld()) && p.getLocation().distance(center.getLocation()) <= (double)radius) {
            nearby.add(p);
         }
      }

      return nearby;
   }

   private void broadcastMessage(List<Player> players, String message) {
      for(Player p : players) {
         p.sendMessage(message);
      }

   }

   private class PendingPriestMarriage {
      UUID player1;
      UUID player2;
      UUID priest;
      boolean player1Accepted = false;
      boolean player2Accepted = false;
      boolean ceremonyStarted = false;

      PendingPriestMarriage(UUID p1, UUID p2, UUID pr) {
         this.player1 = p1;
         this.player2 = p2;
         this.priest = pr;
      }

      String getKey() {
         String p1Str = this.player1.toString();
         String p2Str = this.player2.toString();
         return p1Str.compareTo(p2Str) < 0 ? p1Str + "|" + p2Str : p2Str + "|" + p1Str;
      }
   }

   private class PendingTeleport {
      UUID player;
      UUID partner;
      Location startLocation;
      long startTime;

      PendingTeleport(UUID p, UUID par, Location loc) {
         this.player = p;
         this.partner = par;
         this.startLocation = loc;
         this.startTime = System.currentTimeMillis();
      }
   }
}
