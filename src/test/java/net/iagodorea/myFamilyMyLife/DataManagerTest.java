package net.iagodorea.myFamilyMyLife;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import java.util.logging.Logger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DataManagerTest {
    @TempDir Path folder;
    private DataManager data;
    private MyFamilyMyLife plugin;
    private final UUID leader = UUID.randomUUID();
    private final UUID member = UUID.randomUUID();

    @BeforeEach void setUp() {
        plugin = mock(MyFamilyMyLife.class);
        when(plugin.getDataFolder()).thenReturn(folder.toFile());
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        data = new DataManager(plugin);
    }

    @Test void removesOfflineMembershipAndPersistsAcrossRestart() {
        data.createFamily("Family", leader);
        data.addFamilyMember("Family", member);
        data.deleteFamilyMember(member);
        DataManager reloaded = new DataManager(plugin);
        assertNull(reloaded.getPlayerFamily(member));
        assertEquals(List.of(leader.toString()), reloaded.getFamilyMembers("Family"));
    }

    @Test void disinheritRemovesBothRelationshipDirections() {
        data.createFamily("Family", leader);
        data.addFamilyMember("Family", member);
        data.addChild(leader, member);
        data.removeChild(leader, member);
        data.reloadData();
        assertTrue(data.getChildren(leader).isEmpty());
        assertTrue(data.getParents(member).isEmpty());
        assertNull(data.getPlayerFamily(member));
    }

    @Test void transfersLeadershipAndDeletesFamilyWithoutOrphanMemberships() {
        data.createFamily("Family", leader);
        data.addFamilyMember("Family", member);
        data.setFamilyLeader("Family", member);
        assertEquals(member.toString(), data.getFamilyLeader("Family"));
        data.deleteFamily("Family");
        assertFalse(data.familyExists("Family"));
        assertNull(data.getPlayerFamily(leader));
        assertNull(data.getPlayerFamily(member));
    }

    @Test void legacyDivorceRemovalCannotLeaveMissingLeader() {
        data.createFamily("Family", leader);
        data.addFamilyMember("Family", member);
        data.deleteFamilyMember(leader);
        assertEquals(member.toString(), data.getFamilyLeader("Family"));
        data.deleteFamilyMember(member);
        assertFalse(data.familyExists("Family"));
    }

    @Test void invalidReloadKeepsPreviousState() throws Exception {
        data.createFamily("Family", leader);
        Files.writeString(folder.resolve("families.yml"), "families: [invalid");
        assertThrows(IllegalStateException.class, data::reloadData);
        assertEquals("Family", data.getPlayerFamily(leader));
    }

    @Test void refusesChangingSameBackendAndInvalidType() {
        assertThrows(IllegalArgumentException.class, () -> data.convertStorage("yaml"));
        assertThrows(IllegalArgumentException.class, () -> data.convertStorage("invalid"));
        assertEquals("yaml", data.getStorageType());
    }

    @Test void cannotCreateOrAddDuplicateMembership() {
        data.createFamily("Family", leader);
        assertThrows(IllegalArgumentException.class, () -> data.createFamily("Other", leader));
        assertThrows(IllegalArgumentException.class, () -> data.createFamily("a.b", member));
        data.createFamily("Other", member);
        assertThrows(IllegalArgumentException.class, () -> data.addFamilyMember("Family", member));
    }
}
