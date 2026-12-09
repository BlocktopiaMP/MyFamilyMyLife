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
        DataManager data = mock(DataManager.class);
        when(data.knownName(player)).thenReturn("OfflineMember");
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getOfflinePlayer(id)).thenReturn(player);
            var ids = List.of(id.toString());
            assertSame(player, OfflineMembers.resolve(data, ids, "offlinemember"));
            assertSame(player, OfflineMembers.resolve(data, ids, id.toString()));
            assertNull(OfflineMembers.resolve(data, ids, "Unknown"));
            when(player.getName()).thenReturn(null);
            assertSame(player, OfflineMembers.resolve(data, ids, id.toString()));
            assertEquals("OfflineMember", OfflineMembers.name(data, player));
            when(data.knownName(player)).thenReturn(null);
            assertEquals("Nome desconhecido", OfflineMembers.name(data, player));
        }
    }
}
