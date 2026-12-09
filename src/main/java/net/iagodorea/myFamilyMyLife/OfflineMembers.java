package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import java.util.*;

public final class OfflineMembers {
    private OfflineMembers() { }
    /** Restrict resolution to stored members; never invent a UUID from an unknown name. */
    public static OfflinePlayer resolve(DataManager data, Collection<String> ids, String input) {
        OfflinePlayer match = null;
        for (String value : ids) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(value));
            if (value.equalsIgnoreCase(input)) return player;
            if (input.equalsIgnoreCase(data.knownName(player))) {
                if (match != null) return null;
                match = player;
            }
        }
        return match;
    }
    public static String name(DataManager data, OfflinePlayer player) {
        return Objects.requireNonNullElse(data.knownName(player), "Nome desconhecido");
    }
}
