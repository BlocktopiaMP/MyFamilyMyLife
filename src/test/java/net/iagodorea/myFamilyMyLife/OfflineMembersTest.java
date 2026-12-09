package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OfflineMembersTest {
    @Test void resolvesStoredOfflineNamesCaseInsensitivelyAndUuidWithoutInventingPlayers() {
        UUID id = UUID.randomUUID();
        OfflinePlayer player = mock(OfflinePlayer.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn("OfflineMember");
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getOfflinePlayer(id)).thenReturn(player);
            var ids = List.of(id.toString());
            assertSame(player, OfflineMembers.resolve(ids, "offlinemember"));
            assertSame(player, OfflineMembers.resolve(ids, id.toString()));
            assertNull(OfflineMembers.resolve(ids, "Unknown"));
            when(player.getName()).thenReturn(null);
            assertSame(player, OfflineMembers.resolve(ids, id.toString()));
            assertEquals(id.toString(), OfflineMembers.name(player));
        }
    }
}
