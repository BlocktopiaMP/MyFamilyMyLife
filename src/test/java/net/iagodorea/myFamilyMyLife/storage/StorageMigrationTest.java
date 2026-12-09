package net.iagodorea.myFamilyMyLife.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class StorageMigrationTest {
    @TempDir Path folder;
    private static final String LEGACY = """
            families:
              Familia:
                leader: '00000000-0000-0000-0000-000000000001'
                members: ['00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000002']
            players:
              00000000-0000-0000-0000-000000000001:
                family: Familia
                partner: '00000000-0000-0000-0000-000000000002'
                children: ['00000000-0000-0000-0000-000000000003']
              00000000-0000-0000-0000-000000000003:
                parents: ['00000000-0000-0000-0000-000000000001']
            extension: preserved
            """;

    @Test void migratesLegacyAndPreservesAllFieldsAndBackup() throws Exception {
        FamilyStorage target = new YamlStorage(folder.resolve("converted.yml"));
        Path backup = StorageMigration.copy(LEGACY, target, folder.resolve("backups"));
        assertEquals(LEGACY, Files.readString(backup));
        var expected = StorageMigration.parse(LEGACY);
        expected.set("schema-version", 1);
        assertEquals(expected.saveToString(), target.read());
    }

    @Test void refusesPopulatedDestinationWithoutChangingIt() throws Exception {
        FamilyStorage target = new YamlStorage(folder.resolve("existing.yml"));
        target.write(LEGACY);
        assertThrows(IllegalStateException.class, () -> StorageMigration.copy(LEGACY, target, folder.resolve("backups")));
        assertEquals(LEGACY, target.read());
    }

    @Test void rejectsMalformedOrFutureData() {
        assertThrows(Exception.class, () -> StorageMigration.parse("families: [unterminated"));
        assertThrows(IllegalStateException.class, () -> StorageMigration.parse("schema-version: 999"));
    }

    @Test void detectsFailedReadBackAndRetainsBackup() throws Exception {
        FamilyStorage corrupting = new FamilyStorage() {
            int reads;
            public String read() { return reads++ == 0 ? "" : "corrupted: true"; }
            public void write(String snapshot) { }
        };
        Path backups = folder.resolve("backups");
        assertThrows(IllegalStateException.class, () -> StorageMigration.copy(LEGACY, corrupting, backups));
        try (var files = Files.list(backups)) {
            assertEquals(LEGACY, Files.readString(files.findFirst().orElseThrow()));
        }
    }

    @Test void yamlSupportsReplacingExistingSnapshot() throws Exception {
        FamilyStorage target = new YamlStorage(folder.resolve("families.yml"));
        assertEquals("", target.read());
        target.write(LEGACY);
        target.write("schema-version: 1\nfamilies: {}\n");
        assertTrue(StorageMigration.parse(target.read()).getConfigurationSection("families").getKeys(false).isEmpty());
    }
}
