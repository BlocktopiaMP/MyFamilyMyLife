package net.iagodorea.myFamilyMyLife;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class DataManager {
   private final MyFamilyMyLife plugin;
   private FileConfiguration config;
   private net.iagodorea.myFamilyMyLife.storage.FamilyStorage storage;
   private String storageType;
   private String persisted = "";

   public DataManager(MyFamilyMyLife plugin) {
      this.plugin = plugin;
      loadFile();
   }

   public void loadFile() {
      try {
         storageType = plugin.getConfig().getString("storage.type", "yaml").toLowerCase(java.util.Locale.ROOT);
         storage = net.iagodorea.myFamilyMyLife.storage.StorageFactory.open(storageType, plugin.getConfig(), plugin.getDataFolder().toPath());
         reloadFromDisk();
      } catch (Exception e) {
         close();
         throw new IllegalStateException("Nao foi possivel abrir o armazenamento configurado", e);
      }
   }

   private void reloadFromDisk() {
      try {
         String snapshot = storage.read();
         FileConfiguration loaded = net.iagodorea.myFamilyMyLife.storage.StorageMigration.parse(snapshot);
         config = loaded;
         persisted = snapshot;
      } catch (Exception e) {
         throw new IllegalStateException("Falha ao carregar dados; estado anterior preservado", e);
      }
   }

   public void saveConfig() {
      config.set("schema-version", 1);
      String snapshot = config.saveToString();
      try {
         storage.write(snapshot);
         persisted = snapshot;
      } catch (Exception e) {
         try { config = net.iagodorea.myFamilyMyLife.storage.StorageMigration.parse(persisted); }
         catch (Exception impossible) { e.addSuppressed(impossible); }
         throw new IllegalStateException("Falha ao salvar dados", e);
      }
   }

   public String getStorageType() { return storageType; }

   public java.nio.file.Path convertStorage(String type) throws Exception {
      type = type.toLowerCase(java.util.Locale.ROOT);
      if (type.equals(storageType)) throw new IllegalArgumentException("Este armazenamento ja esta ativo");
      plugin.reloadConfig();
      var target = net.iagodorea.myFamilyMyLife.storage.StorageFactory.open(type, plugin.getConfig(), plugin.getDataFolder().toPath());
      boolean activated = false;
      try {
         var backup = net.iagodorea.myFamilyMyLife.storage.StorageMigration.copy(config.saveToString(), target,
                 plugin.getDataFolder().toPath().resolve("backups"));
         String converted = target.read();
         FileConfiguration loaded = net.iagodorea.myFamilyMyLife.storage.StorageMigration.parse(converted);
         plugin.getConfig().set("storage.type", type);
         new net.iagodorea.myFamilyMyLife.storage.YamlStorage(plugin.getDataFolder().toPath().resolve("config.yml"))
                 .write(plugin.getConfig().saveToString());
         close();
         storage = target;
         storageType = type;
         config = loaded;
         persisted = converted;
         activated = true;
         return backup;
      } finally {
         if (!activated) {
            plugin.getConfig().set("storage.type", storageType);
            target.close();
         }
      }
   }

   public void close() {
      if (storage != null) {
         try { storage.close(); }
         catch (Exception e) { plugin.getLogger().warning("Falha ao fechar armazenamento: " + e.getClass().getSimpleName()); }
      }
   }

   public List<String> getFamilyNames() {
      var families = config.getConfigurationSection("families");
      return families == null ? new ArrayList<>() : new ArrayList<>(families.getKeys(false));
   }

   public void setFamilyLeader(String family, UUID member) {
      if (!getFamilyMembers(family).contains(member.toString())) throw new IllegalArgumentException("Membro nao pertence a familia");
      config.set("families." + family + ".leader", member.toString());
      saveConfig();
   }

   public void createFamily(String familyName, UUID leader) {
      if (familyName.isBlank() || familyName.contains(".") || familyExists(familyName) || getPlayerFamily(leader) != null)
         throw new IllegalArgumentException("Nome invalido, familia existente ou lider ja possui familia");
      this.config.set("families." + familyName + ".leader", leader.toString());
      List<String> members = new ArrayList();
      members.add(leader.toString());
      this.config.set("families." + familyName + ".members", members);
      this.setPlayerFamily(leader, familyName);
   }

   public boolean familyExists(String name) {
      return this.config.contains("families." + name);
   }

   public List<String> getFamilyMembers(String familyName) {
      return this.config.getStringList("families." + familyName + ".members");
   }

   public String getFamilyLeader(String familyName) {
      return this.config.getString("families." + familyName + ".leader");
   }

   public void addFamilyMember(String familyName, UUID player) {
      if (!familyExists(familyName)) throw new IllegalArgumentException("Familia inexistente");
      String previous = getPlayerFamily(player);
      if (previous != null && !previous.equals(familyName)) throw new IllegalArgumentException("Jogador ja possui familia");
      List<String> members = this.config.getStringList("families." + familyName + ".members");
      if (!members.contains(player.toString())) {
         members.add(player.toString());
         this.config.set("families." + familyName + ".members", members);
      }

      this.setPlayerFamily(player, familyName);
   }

   public void setPlayerFamily(UUID player, String familyName) {
      this.config.set("players." + String.valueOf(player) + ".family", familyName);
      if (familyName != null) {
         List<String> members = this.config.getStringList("families." + familyName + ".members");
         if (!members.contains(player.toString())) {
            members.add(player.toString());
            this.config.set("families." + familyName + ".members", members);
         }
      }

      this.saveConfig();
   }

   public String getPlayerFamily(UUID player) {
      String family = this.config.getString("players." + String.valueOf(player) + ".family");
      if (family != null && !this.familyExists(family)) {
         this.config.set("players." + String.valueOf(player) + ".family", (Object)null);
         this.saveConfig();
         return null;
      } else {
         return family;
      }
   }

   public void setPartner(UUID player1, UUID player2) {
      Logger var10000 = this.plugin.getLogger();
      String var10001 = String.valueOf(player1);
      var10000.info("[DataManager] setPartner INIT: " + var10001 + " <-> " + String.valueOf(player2));
      this.config.set("players." + String.valueOf(player1) + ".partner", player2 == null ? null : player2.toString());
      if (player2 != null) {
         this.config.set("players." + String.valueOf(player2) + ".partner", player1 == null ? null : player1.toString());
      }

      this.saveConfig();
      this.plugin.getLogger().info("[DataManager] setPartner DONE: Ambas as direções configuradas");
   }

   public UUID getPartner(UUID player) {
      String s = this.config.getString("players." + String.valueOf(player) + ".partner");
      Logger var10000 = this.plugin.getLogger();
      String var10001 = String.valueOf(player);
      var10000.info("[DataManager] getPartner(" + var10001 + "): " + s);

      try {
         UUID partner = s == null ? null : UUID.fromString(s);
         if (partner != null) {
            this.plugin.getLogger().info("[DataManager] ✓ Parceiro encontrado: " + String.valueOf(partner));
         } else {
            this.plugin.getLogger().info("[DataManager] ✗ Nenhum parceiro encontrado para: " + String.valueOf(player));
         }

         return partner;
      } catch (IllegalArgumentException var4) {
         this.plugin.getLogger().warning("[DataManager] Erro ao processar UUID do parceiro: " + s);
         return null;
      }
   }

   public void addChild(UUID parent, UUID child) {
      List<String> children = this.config.getStringList("players." + String.valueOf(parent) + ".children");
      if (!children.contains(child.toString())) {
         children.add(child.toString());
         this.config.set("players." + String.valueOf(parent) + ".children", children);
      }

      List<String> parents = this.config.getStringList("players." + String.valueOf(child) + ".parents");
      if (!parents.contains(parent.toString())) {
         parents.add(parent.toString());
         this.config.set("players." + String.valueOf(child) + ".parents", parents);
      }

      this.saveConfig();
   }

   public List<String> getChildren(UUID player) {
      return this.config.getStringList("players." + String.valueOf(player) + ".children");
   }

   public List<String> getParents(UUID player) {
      return this.config.getStringList("players." + String.valueOf(player) + ".parents");
   }

   public void removeChild(UUID parent, UUID child) {
      List<String> children = this.config.getStringList("players." + String.valueOf(parent) + ".children");
      children.remove(child.toString());
      this.config.set("players." + String.valueOf(parent) + ".children", children);
      List<String> parents = this.config.getStringList("players." + String.valueOf(child) + ".parents");
      parents.remove(parent.toString());
      this.config.set("players." + String.valueOf(child) + ".parents", parents);
      removeMembership(child);

      this.saveConfig();
   }

   public void reloadData() {
      this.plugin.getLogger().info("[DataManager] reloadData() - Recarregando families.yml do disco...");
      this.reloadFromDisk();
      this.plugin.getLogger().info("[DataManager] reloadData() - Dados recarregados com sucesso!");
   }

   public void deleteFamilyMember(UUID player) {
      removeMembership(player);
      saveConfig();
   }

   private void removeMembership(UUID player) {
      String family = this.getPlayerFamily(player);
      if (family != null) {
         List<String> members = this.config.getStringList("families." + family + ".members");
         members.remove(player.toString());
         this.config.set("families." + family + ".members", members);
         this.config.set("players." + String.valueOf(player) + ".family", (Object)null);
         if (members.isEmpty()) this.config.set("families." + family, null);
         else if (player.toString().equals(getFamilyLeader(family)))
            this.config.set("families." + family + ".leader", members.getFirst());
      }

   }

   public void deleteFamily(String familyName) {
      for(String memberUUID : this.getFamilyMembers(familyName)) {
         this.config.set("players." + memberUUID + ".family", (Object)null);
      }

      this.config.set("families." + familyName, (Object)null);
      this.saveConfig();
   }

   public void resetAllData() {
      config = new YamlConfiguration();
      saveConfig();
   }

   public void rememberName(org.bukkit.entity.Player player) {
      String path = "players." + player.getUniqueId() + ".name";
      if (!player.getName().equals(config.getString(path))) {
         config.set(path, player.getName());
         saveConfig();
      }
   }

   public String knownName(org.bukkit.OfflinePlayer player) {
      String current = player.getName();
      return current != null ? current : config.getString("players." + player.getUniqueId() + ".name");
   }

   public void setPlayerLanguage(UUID player, String language) {
      config.set("players." + player + ".language", language);
      saveConfig();
   }

   public String getPlayerLanguage(UUID player) {
      return config.getString("players." + player + ".language", "pt");
   }
}
