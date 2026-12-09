package net.iagodorea.myFamilyMyLife.storage;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public final class YamlStorage implements FamilyStorage {
    private final Path file;
    public YamlStorage(Path file) { this.file = file; }
    public String read() throws Exception {
        return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
    }
    public void write(String snapshot) throws Exception {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), "families-", ".tmp");
        try {
            Files.writeString(temp, snapshot, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
