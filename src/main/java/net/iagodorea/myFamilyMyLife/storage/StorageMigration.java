package net.iagodorea.myFamilyMyLife.storage;

import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;

public final class StorageMigration {
    private StorageMigration() { }
    public static YamlConfiguration parse(String text) throws Exception {
        YamlConfiguration result = new YamlConfiguration();
        result.loadFromString(text);
        int version = result.getInt("schema-version", 0);
        if (version < 0 || version > 1) throw new IllegalStateException("Versao de dados nao suportada");
        return result;
    }
    /** Never overwrites a populated destination, and never modifies the source. */
    public static Path copy(String snapshot, FamilyStorage target, Path backupFolder) throws Exception {
        YamlConfiguration source = parse(snapshot);
        YamlConfiguration destination = parse(target.read());
        if (destination.getKeys(false).stream().anyMatch(key -> !key.equals("schema-version")))
            throw new IllegalStateException("Destino contem dados. Use um banco/arquivo vazio.");
        Files.createDirectories(backupFolder);
        Path backup = Files.createTempFile(backupFolder, "families-", ".yml");
        Files.writeString(backup, snapshot);
        source.set("schema-version", 1);
        String converted = source.saveToString();
        target.write(converted);
        if (!converted.equals(target.read())) throw new IllegalStateException("Verificacao da conversao falhou");
        return backup;
    }
}
