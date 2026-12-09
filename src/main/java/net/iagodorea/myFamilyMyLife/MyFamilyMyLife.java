package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class MyFamilyMyLife extends JavaPlugin implements org.bukkit.event.Listener {
   private DataManager dataManager;
   private MessageManager messageManager;
   private InteractListener interactListener;
   private EnderChestListener enderChestListener;

   public void onEnable() {
      this.messageManager = new MessageManager(this);
      saveDefaultConfig();
      try {
         this.dataManager = new DataManager(this);
      } catch (RuntimeException e) {
         getLogger().severe("Falha ao carregar armazenamento. Plugin desativado; confira a configuracao e o banco.");
         getServer().getPluginManager().disablePlugin(this);
         return;
      }
      getServer().getPluginManager().registerEvents(this, this);
      getServer().getOnlinePlayers().forEach(dataManager::rememberName);
      FamilyAdminCommand admin = new FamilyAdminCommand(this);
      getCommand("familiaadmin").setExecutor(admin);
      getCommand("familiaadmin").setTabCompleter(admin);
      getServer().getPluginManager().registerEvents(admin, this);
      this.interactListener = new InteractListener(this);
      this.getServer().getPluginManager().registerEvents(this.interactListener, this);
      this.enderChestListener = new EnderChestListener(this);
      this.getServer().getPluginManager().registerEvents(this.enderChestListener, this);
      LogToggleCommand logToggle = new LogToggleCommand();
      logToggle.setPlugin(this);
      FamilyCommands cmds = new FamilyCommands(this, logToggle);
      TabCompleteHandler tabCompleter = new TabCompleteHandler(this);
      String[] commands = new String[]{"f", "casar", "casar-padre", "aceitar-fm", "recusar", "divorciar", "beijar", "adotar", "deserdar", "tpc"};

      for(String cmdName : commands) {
         if (this.getCommand(cmdName) != null) {
            this.getCommand(cmdName).setExecutor(cmds);
            this.getCommand(cmdName).setTabCompleter(tabCompleter);
            Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.command-registered", "command", cmdName));
         } else {
            Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.command-not-found", "command", cmdName));
         }
      }

      if (this.getCommand("myfml") != null) {
         this.getCommand("myfml").setExecutor(logToggle);
         this.getCommand("myfml").setTabCompleter(logToggle);
         Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.command-registered", "command", "myfml"));
      } else {
         Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.command-not-found", "command", "myfml"));
      }

      DebugCommand debugCmd = new DebugCommand(this);
      if (this.getCommand("debugpartner") != null) {
         this.getCommand("debugpartner").setExecutor(debugCmd);
         Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.command-registered", "command", "debugpartner"));
      } else {
         Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.command-not-found", "command", "debugpartner"));
      }

      Bukkit.getConsoleSender().sendMessage(this.messageManager.get("plugin.startup"));
   }

   @org.bukkit.event.EventHandler
   public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
      dataManager.rememberName(event.getPlayer());
   }

   public void onDisable() {
      if (this.dataManager != null) {
         this.dataManager.close();
      }

   }

   public DataManager getDataManager() {
      return this.dataManager;
   }

   public MessageManager getMessageManager() {
      return this.messageManager;
   }
}
