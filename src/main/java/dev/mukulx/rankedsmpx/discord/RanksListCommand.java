package dev.mukulx.rankedsmpx.discord;

import dev.mukulx.rankedsmpx.RankedSMPXPlugin;
import dev.mukulx.rankedsmpx.utils.SchedulerUtil;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

/** /ranks: every ranked player and when they were last on the server. */
public class RanksListCommand extends ListenerAdapter {

  private final RankedSMPXPlugin plugin;

  public RanksListCommand(@NotNull RankedSMPXPlugin plugin) {
    this.plugin = plugin;
  }

  public static CommandData getCommandData() {
    return Commands.slash("ranks", "Show all ranked players and when they were last seen");
  }

  @Override
  public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
    if (!event.getName().equals("ranks")) {
      return;
    }
    event.deferReply().queue();
    SchedulerUtil.run(plugin, () -> reply(event));
  }

  private void reply(SlashCommandInteractionEvent event) {
    List<Map.Entry<UUID, Integer>> ranks =
        new ArrayList<>(plugin.getRankManager().getAllRanks().entrySet());
    ranks.sort(Map.Entry.comparingByValue());

    if (ranks.isEmpty()) {
      event.getHook().sendMessage("Nobody has a rank yet.").queue();
      return;
    }

    StringBuilder page = new StringBuilder();
    for (Map.Entry<UUID, Integer> entry : ranks) {
      UUID uuid = entry.getKey();
      String name = plugin.getRankManager().getPlayerName(uuid);
      if (name == null) {
        name = Bukkit.getOfflinePlayer(uuid).getName();
      }
      if (name == null) {
        name = "Unknown";
      }

      String seen;
      if (Bukkit.getPlayer(uuid) != null) {
        seen = "🟢 online now";
      } else {
        long last = Bukkit.getOfflinePlayer(uuid).getLastSeen();
        seen = last > 0 ? "last seen <t:" + (last / 1000) + ":R>" : "never seen";
      }

      String line = "**#" + entry.getValue() + "** " + name.replace("_", "\\_") + ": " + seen + "\n";
      if (page.length() + line.length() > 4000) {
        send(event, page.toString());
        page.setLength(0);
      }
      page.append(line);
    }
    send(event, page.toString());
  }

  private void send(SlashCommandInteractionEvent event, String text) {
    EmbedBuilder embed = new EmbedBuilder();
    embed.setTitle("Ranked players");
    embed.setColor(Color.CYAN);
    embed.setDescription(text);
    event.getHook().sendMessageEmbeds(embed.build()).queue();
  }
}
