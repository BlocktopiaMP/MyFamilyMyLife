package net.iagodorea.myFamilyMyLife.storage;

import org.bukkit.configuration.file.FileConfiguration;
import java.nio.file.Path;
import java.util.Locale;

public final class StorageFactory {
    private StorageFactory() { }
    public static FamilyStorage open(String type, FileConfiguration config, Path folder) throws Exception {
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "yaml" -> new YamlStorage(folder.resolve("families.yml"));
            case "mysql" -> new MySqlStorage(config.getString("storage.mysql.url"),
                    config.getString("storage.mysql.username"), config.getString("storage.mysql.password"));
            case "mongodb" -> new MongoStorage(config.getString("storage.mongodb.uri"), config.getString("storage.mongodb.database"));
            default -> throw new IllegalArgumentException("Use yaml, mysql ou mongodb");
        };
    }
}
