package net.iagodorea.myFamilyMyLife;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class DataManager {
   private final MyFamilyMyLife plugin;
   private File file;
   private FileConfiguration config;

   public DataManager(MyFamilyMyLife plugin) {
      this.plugin = plugin;
      this.loadFile();
   }

   public void loadFile() {
      this.file = new File(this.plugin.getDataFolder(), "families.yml");
      if (!this.file.exists()) {
         try {
            if (this.file.getParentFile().mkdirs()) {
               this.plugin.getLogger().info("Pasta do plugin criada.");
            }

            if (this.file.createNewFile()) {
               this.plugin.getLogger().info("Arquivo families.yml criado com sucesso!");
            }
         } catch (IOException e) {
            this.plugin.getLogger().severe("Não foi possível criar o arquivo families.yml!");
            e.printStackTrace();
         }
      }

      this.reloadFromDisk();
   }

   private void reloadFromDisk() {
      this.plugin.getLogger().info("[DataManager] reloadFromDisk() - Carregando families.yml do arquivo...");
      this.config = YamlConfiguration.loadConfiguration(this.file);
      this.plugin.getLogger().info("[DataManager] reloadFromDisk() - ✓ Arquivo carregado em memória");
   }

   public void saveConfig() {
      try {
         this.config.save(this.file);
         this.reloadFromDisk();
      } catch (IOException e) {
         this.plugin.getLogger().severe("Não foi possível salvar families.yml!");
         e.printStackTrace();
      }

   }

   public void createFamily(String familyName, UUID leader) {
      this.config.set("families." + familyName + ".leader", leader.toString());
      List<String> members = new ArrayList();
      members.add(leader.toString());
      this.config.set("families." + familyName + ".members", members);
      this.setPlayerFamily(leader, familyName);
      this.saveConfig();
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
      this.reloadFromDisk();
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
      String childFamily = this.getPlayerFamily(child);
      if (childFamily != null) {
         List<String> members = this.config.getStringList("families." + childFamily + ".members");
         members.remove(child.toString());
         this.config.set("families." + childFamily + ".members", members);
         this.config.set("players." + String.valueOf(child) + ".family", (Object)null);
      }

      this.saveConfig();
   }

   public void reloadData() {
      this.plugin.getLogger().info("[DataManager] reloadData() - Recarregando families.yml do disco...");
      this.reloadFromDisk();
      this.plugin.getLogger().info("[DataManager] reloadData() - Dados recarregados com sucesso!");
   }

   public void deleteFamilyMember(UUID player) {
      String family = this.getPlayerFamily(player);
      if (family != null) {
         List<String> members = this.config.getStringList("families." + family + ".members");
         members.remove(player.toString());
         this.config.set("families." + family + ".members", members);
         this.config.set("players." + String.valueOf(player) + ".family", (Object)null);
         this.saveConfig();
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
      this.plugin.getLogger().warning("RESETANDO TODOS OS DADOS DO PLUGIN!");

      try {
         this.file.delete();
         this.plugin.getLogger().info("Arquivo families.yml deletado!");
         this.file.createNewFile();
         this.plugin.getLogger().info("Novo arquivo families.yml criado!");
         this.config = YamlConfiguration.loadConfiguration(this.file);
         this.saveConfig();
      } catch (IOException e) {
         this.plugin.getLogger().severe("Erro ao resetar dados!");
         e.printStackTrace();
      }

   }
}
