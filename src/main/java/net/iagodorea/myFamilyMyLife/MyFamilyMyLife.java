package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class MyFamilyMyLife extends JavaPlugin {

    private DataManager dataManager;
    private CeremonyListener ceremonyListener;
    private LanguageManager languageManager;

    @Override
    public void onEnable() {
        dataManager = new DataManager(this);


        languageManager = new LanguageManager(this);

        ceremonyListener = new CeremonyListener(this);
        getServer().getPluginManager().registerEvents(ceremonyListener, this);

        FamilyCommands cmds = new FamilyCommands(this);
        TabCompleteHandler tabCompleter = new TabCompleteHandler(this);
        
        getCommand("familia").setExecutor(cmds);
        getCommand("familia").setTabCompleter(tabCompleter);
        
        getCommand("casar").setExecutor(cmds);
        getCommand("casar").setTabCompleter(tabCompleter);
        
        getCommand("adotar").setExecutor(cmds);
        getCommand("adotar").setTabCompleter(tabCompleter);
        
        getCommand("beijar").setExecutor(cmds);
        getCommand("beijar").setTabCompleter(tabCompleter);
        
        getCommand("divorciar").setExecutor(cmds);
        getCommand("tree").setExecutor(cmds);
        getCommand("aceitar").setExecutor(cmds);
        
        getCommand("lang").setExecutor(cmds);
        getCommand("lang").setTabCompleter(tabCompleter);

        Bukkit.getConsoleSender().sendMessage("§d§l[MFMV] Plugin Iniciado com sucesso!! (Versão 1.21)");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) {
            dataManager.saveConfig();
        }
    }

    public DataManager getDataManager() {
        return dataManager;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public CeremonyListener getCeremonyListener() {
        return ceremonyListener;
    }
}