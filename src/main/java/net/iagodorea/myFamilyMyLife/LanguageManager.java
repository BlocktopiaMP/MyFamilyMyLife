package net.iagodorea.myFamilyMyLife;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LanguageManager {

    private final MyFamilyMyLife plugin;
    private final Map<String, FileConfiguration> languages = new HashMap<>();
    private final Map<UUID, String> playerLanguages = new HashMap<>();
    private String defaultLanguage = "pt";

    public LanguageManager(MyFamilyMyLife plugin) {
        this.plugin = plugin;
        loadAllLanguages();
        loadPlayerLanguages();
    }

    private void loadPlayerLanguages() {

    }

    private void loadAllLanguages() {
        String[] supportedLanguages = {"pt", "en", "es"};

        for (String lang : supportedLanguages) {
            loadLanguage(lang);
        }
    }

    private void loadLanguage(String langCode) {
        File langFile = new File(plugin.getDataFolder(), "lang_" + langCode + ".yml");

        if (!langFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                InputStream input = plugin.getResource("lang_" + langCode + ".yml");
                if (input != null) {
                    Files.copy(input, langFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    input.close();
                }
            } catch (IOException e) {
                plugin.getLogger().severe("Não foi possível carregar o arquivo de idioma: lang_" + langCode + ".yml");
                e.printStackTrace();
            }
        }

        FileConfiguration langConfig = YamlConfiguration.loadConfiguration(langFile);
        languages.put(langCode, langConfig);
    }

    public void setPlayerLanguage(UUID player, String languageCode) {
        if (!languages.containsKey(languageCode)) {
            throw new IllegalArgumentException("Idioma não suportado: " + languageCode);
        }
        playerLanguages.put(player, languageCode);
        plugin.getDataManager().setPlayerLanguage(player, languageCode);
    }

    public String getPlayerLanguage(UUID player) {
        if (!playerLanguages.containsKey(player)) {
            String savedLang = plugin.getDataManager().getPlayerLanguage(player);
            playerLanguages.put(player, savedLang);
        }
        return playerLanguages.getOrDefault(player, defaultLanguage);
    }

    public String getMessage(UUID player, String key) {
        String lang = getPlayerLanguage(player);
        FileConfiguration langConfig = languages.get(lang);

        if (langConfig == null) {
            return "§cTradução não encontrada!";
        }

        return langConfig.getString("messages." + key, "§c[" + key + "]");
    }

    public String getMessage(UUID player, String key, Object... replacements) {
        String message = getMessage(player, key);

        for (int i = 0; i < replacements.length; i++) {
            message = message.replace("{" + i + "}", String.valueOf(replacements[i]));
        }

        return message;
    }

    public String getMessage(String lang, String key) {
        FileConfiguration langConfig = languages.get(lang);

        if (langConfig == null) {
            return "§cTradução não encontrada!";
        }

        return langConfig.getString("messages." + key, "§c[" + key + "]");
    }

    public boolean isValidLanguage(String langCode) {
        return languages.containsKey(langCode);
    }

    public void reloadLanguages() {
        languages.clear();
        loadAllLanguages();
    }
}
