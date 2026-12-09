package net.iagodorea.myFamilyMyLife;

import java.io.File;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class MessageManager {
   private JavaPlugin plugin;
   private FileConfiguration config;
   private File messagesFile;

   public MessageManager(JavaPlugin plugin) {
      this.plugin = plugin;
      this.loadMessages();
   }

   private void loadMessages() {
      this.messagesFile = new File(this.plugin.getDataFolder(), "messages.yml");
      this.messagesFile.getParentFile().mkdirs();
      this.plugin.saveResource("messages.yml", true);
      this.config = YamlConfiguration.loadConfiguration(this.messagesFile);
   }

   public void reload() {
      this.loadMessages();
   }

   public String get(String key) {
      return this.config.getString(key, "§cMensagem não encontrada: " + key);
   }

   public String get(String key, Map<String, String> placeholders) {
      String message = this.get(key);

      for(Map.Entry<String, String> entry : placeholders.entrySet()) {
         message = message.replace("{" + (String)entry.getKey() + "}", (CharSequence)entry.getValue());
      }

      return message;
   }

   public String get(String key, String... replacements) {
      String message = this.get(key);

      for(int i = 0; i < replacements.length; i += 2) {
         if (i + 1 < replacements.length) {
            message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
         }
      }

      return message;
   }

   public List<String> getList(String key) {
      return this.config.getStringList(key);
   }

   public String getMultiline(String key) {
      String message = this.config.getString(key, "");
      return message.replace("\\n", "\n");
   }

   public String processNewlines(String message) {
      return message.replace("\\n", "\n");
   }
}
