package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import java.util.*;

public final class OfflineMembers {
    private OfflineMembers() { }
    /** Restrict resolution to stored members; never invent a UUID from an unknown name. */
    public static OfflinePlayer resolve(Collection<String> ids, String input) {
        for (String value : ids) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(value));
            if (value.equalsIgnoreCase(input) || (player.getName() != null && player.getName().equalsIgnoreCase(input)))
                return player;
        }
        return null;
    }
    public static String name(OfflinePlayer player) {
        return player.getName() == null ? player.getUniqueId().toString() : player.getName();
    }
}
