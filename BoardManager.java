package pl.kiwihub;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.*;
import java.util.stream.Collectors;

public class BoardManager {

    public record Top(String name, long value) {}

    private static final int LINES = 9;

    private final KiwiHub plugin;
    private final DataManager data;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private List<Top> topKills = new ArrayList<>();
    private List<Top> topMoney = new ArrayList<>();

    public BoardManager(KiwiHub plugin, DataManager data) {
        this.plugin = plugin;
        this.data = data;
        refreshTops();
    }

    // ---------- scoreboard ----------

    public void create(Player p) {
        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = sb.registerNewObjective("kiwihub", Criteria.DUMMY, Util.c("&a&lKIWI&f&lHUB"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.numberFormat(NumberFormat.blank());

        for (int i = 0; i < LINES; i++) {
            Team team = sb.registerNewTeam("l" + i);
            String entry = "\u00a7" + Integer.toHexString(i);
            team.addEntry(entry);
            obj.getScore(entry).setScore(LINES - i);
        }
        p.setScoreboard(sb);
        boards.put(p.getUniqueId(), sb);
        update(p);
    }

    public void remove(Player p) {
        boards.remove(p.getUniqueId());
    }

    public void updateAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!boards.containsKey(p.getUniqueId())) create(p);
            update(p);
        }
    }

    private void update(Player p) {
        Scoreboard sb = boards.get(p.getUniqueId());
        if (sb == null) return;
        PlayerData d = data.get(p);

        String[] lines = {
                "",
                "&aNICK: &f" + p.getName(),
                "&aPORTFEL: &f" + d.vpln + " VPLN",
                "&aKASA: &f" + Util.money(d.money),
                "&aPUNKTY: &f" + d.points,
                "&aZABÓJSTWA: &f" + d.kills,
                "&aŚMIERCI: &f" + d.deaths,
                "",
                "&aKLAN: &f[Brak]"
        };
        for (int i = 0; i < LINES; i++) {
            Team t = sb.getTeam("l" + i);
            if (t != null) t.prefix(Util.c(lines[i]));
        }
        updateTab(p, d);
    }

    // ---------- TAB ----------

    private void updateTab(Player p, PlayerData d) {
        int online = Bukkit.getOnlinePlayers().size();
        int n = plugin.getConfig().getInt("tab-top-ilosc", 5);

        StringBuilder h = new StringBuilder();
        h.append("&a&lKIWIHUB.PL\n");
        h.append("&fNa serwerze rządzi &a").append(online).append(" &fkróli!\n \n");

        h.append("&2&l» TWOJE DANE «\n");
        h.append("&aTwój nick: &f").append(p.getName()).append('\n');
        h.append("&aTwoje zabójstwa: &f").append(d.kills).append('\n');
        h.append("&aTwoje śmierci: &f").append(d.deaths).append('\n');
        h.append("&aSaldo bankowe: &f").append(Util.money(d.money)).append('\n');
        h.append("&aPunkty: &f").append(d.points).append('\n');
        h.append("&aTwój ping: &f").append(p.getPing()).append("\n \n");

        h.append("&2&l» TOP ZABÓJSTW «\n");
        appendTop(h, topKills, n, false);
        h.append(" \n&2&l» NAJBOGATSI GRACZE «\n");
        appendTop(h, topMoney, n, true);

        h.append(" \n&2&l» INFORMACJE «\n");
        for (String line : plugin.getConfig().getStringList("tab-informacje")) {
            h.append(line).append('\n');
        }

        String f = " \n&aJesteś na: &f&lKIWIHUB &7(" + online + " osób)\n"
                + "&aNasza społeczność: &fDC.KIWIHUB.PL";

        p.sendPlayerListHeaderAndFooter(Util.c(h.toString()), Util.c(f));
    }

    private void appendTop(StringBuilder sb, List<Top> list, int n, boolean money) {
        for (int i = 0; i < n; i++) {
            if (i < list.size()) {
                Top t = list.get(i);
                sb.append("&a#").append(i + 1).append(" &f").append(t.name())
                        .append(" &a- &f").append(money ? Util.money(t.value()) : String.valueOf(t.value())).append('\n');
            } else {
                sb.append("&a#").append(i + 1).append(" &7---\n");
            }
        }
    }

    /** Przeliczanie topek (wywoływane co ok. 15 sekund). */
    public void refreshTops() {
        int n = plugin.getConfig().getInt("tab-top-ilosc", 5);
        topKills = data.all().stream()
                .sorted((a, b) -> Integer.compare(b.kills, a.kills))
                .limit(n)
                .map(d -> new Top(d.name, d.kills))
                .collect(Collectors.toList());
        topMoney = data.all().stream()
                .sorted((a, b) -> Long.compare(b.money, a.money))
                .limit(n)
                .map(d -> new Top(d.name, d.money))
                .collect(Collectors.toList());
    }
}
