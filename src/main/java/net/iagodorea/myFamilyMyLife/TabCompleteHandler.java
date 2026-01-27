package net.iagodorea.myFamilyMyLife;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class TabCompleteHandler implements TabCompleter {

    private final MyFamilyMyLife plugin;

    public TabCompleteHandler(MyFamilyMyLife plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) return new ArrayList<>();
        Player p = (Player) sender;

        List<String> completions = new ArrayList<>();


        if (command.getName().equalsIgnoreCase("familia")) {
            if (args.length == 1) {
                completions.add("criar");
                completions.add("listar");
                completions.add("create");
                completions.add("list");
                return completions;
            } else if (args.length == 2) {
                if (args[0].equalsIgnoreCase("listar") || args[0].equalsIgnoreCase("list")) {
                    completions.add("<nome_familia>");
                } else if (args[0].equalsIgnoreCase("criar") || args[0].equalsIgnoreCase("create")) {
                    completions.add("<novo_nome>");
                }
                return completions;
            }
        }

        if (command.getName().equalsIgnoreCase("casar") || command.getName().equalsIgnoreCase("marry")) {
            if (args.length == 1) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (!online.equals(p)) {
                        completions.add(online.getName());
                    }
                }
                return completions;
            } else if (args.length == 2 && p.hasPermission("mfml.admin")) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    completions.add(online.getName());
                }
                return completions;
            }
        }

        if (command.getName().equalsIgnoreCase("adotar") || command.getName().equalsIgnoreCase("adopt") || command.getName().equalsIgnoreCase("adoptar")) {
            if (args.length == 1) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (!online.equals(p)) {
                        completions.add(online.getName());
                    }
                }
                return completions;
            }
        }

        if (command.getName().equalsIgnoreCase("beijar") || command.getName().equalsIgnoreCase("kiss") || command.getName().equalsIgnoreCase("besar")) {
            if (args.length == 1) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (!online.equals(p)) {
                        completions.add(online.getName());
                    }
                }
                return completions;
            }
        }

        if (command.getName().equalsIgnoreCase("lang") || alias.equalsIgnoreCase("language") || alias.equalsIgnoreCase("idioma")) {
            if (args.length == 1) {
                completions.add("pt");
                completions.add("en");
                completions.add("es");
                return completions;
            }
        }

        return completions;
    }
}
