package net.iagodorea.myFamilyMyLife;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DataManager {

    private final MyFamilyMyLife plugin;
    private File file;
    private FileConfiguration config;

    public DataManager(MyFamilyMyLife plugin) {
        this.plugin = plugin;
        loadFile();
    }

    public void loadFile() {

        file = new File(plugin.getDataFolder(), "families.yml");

        if (!file.exists()) {
            try {

                if (file.getParentFile().mkdirs()) {
                    plugin.getLogger().info("Pasta do plugin criada.");
                }

                if (file.createNewFile()) {
                    plugin.getLogger().info("Arquivo families.yml criado com sucesso!");
                }
            } catch (IOException e) {
                plugin.getLogger().severe("Não foi possível criar o arquivo families.yml!");
                e.printStackTrace();
            }
        }


        config = YamlConfiguration.loadConfiguration(file);
    }

    public void saveConfig() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Não foi possível salvar families.yml!");
            e.printStackTrace();
        }
    }



    public void createFamily(String familyName, UUID leader) {
        config.set("families." + familyName + ".leader", leader.toString());
        List<String> members = new ArrayList<>();
        members.add(leader.toString());
        config.set("families." + familyName + ".members", members);
        setPlayerFamily(leader, familyName);
        saveConfig();
    }

    public boolean familyExists(String name) {
        return config.contains("families." + name);
    }

    public List<String> getFamilyMembers(String familyName) {
        return config.getStringList("families." + familyName + ".members");
    }


    public void setPlayerFamily(UUID player, String familyName) {
        config.set("players." + player + ".family", familyName);
        if (familyName != null) {
            List<String> members = config.getStringList("families." + familyName + ".members");
            if (!members.contains(player.toString())) {
                members.add(player.toString());
                config.set("families." + familyName + ".members", members);
            }
        }
        saveConfig();
    }

    public String getPlayerFamily(UUID player) {
        return config.getString("players." + player + ".family");
    }

    public void setPartner(UUID player1, UUID player2) {
        config.set("players." + player1 + ".partner", player2 == null ? null : player2.toString());
        if (player2 != null) {
            config.set("players." + player2 + ".partner", player1 == null ? null : player1.toString());
        }
        saveConfig();
    }

    public UUID getPartner(UUID player) {
        String s = config.getString("players." + player + ".partner");
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void addChild(UUID parent, UUID child) {
        List<String> children = config.getStringList("players." + parent + ".children");
        if (!children.contains(child.toString())) {
            children.add(child.toString());
            config.set("players." + parent + ".children", children);
        }

        List<String> parents = config.getStringList("players." + child + ".parents");
        if (!parents.contains(parent.toString())) {
            parents.add(parent.toString());
            config.set("players." + child + ".parents", parents);
        }

        saveConfig();
    }

    public List<String> getChildren(UUID player) {
        return config.getStringList("players." + player + ".children");
    }

    public List<String> getParents(UUID player) {
        return config.getStringList("players." + player + ".parents");
    }


    public void setPlayerLanguage(UUID player, String language) {
        config.set("players." + player + ".language", language);
        saveConfig();
    }

    public String getPlayerLanguage(UUID player) {
        String lang = config.getString("players." + player + ".language");
        return lang != null ? lang : "pt";
    }
}