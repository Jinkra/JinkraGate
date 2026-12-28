package cn.jinkra.gate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.slf4j.Logger;

/**
 * 子服设了定时开放（部署器的 deploy/schedule.json），没到时间就只让管理员进。点 NPC、/server 都会经过这里。
 * 没设定时的子服（包括大厅）一律放行；读文件出错也放行，绝不因为它让人进不来。
 */
public final class JinkraGate {
    private static final DateTimeFormatter IN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"), DAY = DateTimeFormatter.ofPattern("M月d日 HH:mm"), CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private final Path root = Path.of("").toAbsolutePath();
    private final Path names = root.resolve("plugins").resolve("jinkra-gate").resolve("names.txt");
    private static final String NAMES = """
        # 子服在“暂未开放”提示里显示的名字，和大厅 NPC 头顶的一致。格式：代理里的名字=MiniMessage 文字
        creative=<gradient:#7DE2FC:#B9B6E5><bold>自由创造服
        bingo=<gradient:#FFD166:#FF8C42><bold>Bingo
        iwmc=<gradient:#FF7A7A:#C77DFF><bold>I Wanna Minecraft
        """;
    private final Logger log;

    private final ProxyServer proxy;

    @Inject public JinkraGate(Logger log, ProxyServer proxy) { this.log = log; this.proxy = proxy; }

    @Subscribe public void onSwitch(ServerPreConnectEvent e) {
        var to = e.getResult().getServer().orElse(null);
        if (to == null || e.getPlayer().getCurrentServer().isEmpty()) return; // 刚进服时不管，只管换服
        String id = to.getServerInfo().getName(), when = closed(id);
        if (when == null || admin(e.getPlayer(), id)) return;
        e.setResult(ServerPreConnectEvent.ServerResult.denied());
        e.getPlayer().sendMessage(name(id).append(Component.text("  ● 暂未开放  ", NamedTextColor.RED)).append(Component.text(when, NamedTextColor.GRAY)));
    }

    @Subscribe public void onArrive(ServerPostConnectEvent e) {
        if (e.getPreviousServer() == null) return;
        String id = here(e.getPlayer());
        // 等子服自己的欢迎提示先出来，不然会被它顶上去
        if (id != null && closed(id) != null) proxy.getScheduler().buildTask(this, () -> { if (id.equals(here(e.getPlayer()))) tell(e.getPlayer(), id, closed(id)); }).delay(Duration.ofSeconds(3)).schedule();
    }

    private static String here(Player p) { return p.getCurrentServer().map(s -> s.getServerInfo().getName()).orElse(null); }

    private void tell(Player p, String id, String when) {
        if (when != null) p.sendMessage(name(id).append(Component.text(" 还没对玩家开放，你是管理员所以可以进入。", NamedTextColor.YELLOW)).append(Component.text(when, NamedTextColor.GRAY)));
    }

    /** 显示用的名字在 plugins/jinkra-gate/names.txt，改完立即生效；没写的用子服在代理里的名字 */
    private Component name(String id) {
        try {
            if (!Files.exists(names)) { Files.createDirectories(names.getParent()); Files.writeString(names, NAMES); }
            for (String l : Files.readAllLines(names)) if (l.startsWith(id + "=")) return Component.empty().append(MiniMessage.miniMessage().deserialize(l.substring(id.length() + 1)));
        } catch (Exception x) { log.warn("读不到子服名字：{}", x.toString()); }
        return Component.text(id, NamedTextColor.WHITE);
    }

    /** 不在开放时间里就返回说明，开放中或没设定时返回 null */
    private String closed(String id) {
        try {
            Path f = root.resolve("deploy").resolve("schedule.json");
            if (!Files.exists(f)) return null;
            JsonObject e = JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonObject(id);
            if (e == null || !e.get("On").getAsBoolean()) return null;
            LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Shanghai")), from = LocalDateTime.parse(e.get("From").getAsString(), IN), to = LocalDateTime.parse(e.get("To").getAsString(), IN);
            if (!now.isBefore(to)) return "本次开放已经结束";
            return now.isBefore(from) ? "开放时间 " + DAY.format(from) + " - " + (to.toLocalDate().equals(from.toLocalDate()) ? CLOCK : DAY).format(to) : null;
        } catch (Exception x) { log.warn("读不到开放时间，先放行：{}", x.toString()); return null; }
    }

    /** 大厅或目标子服的 OP */
    private boolean admin(Player p, String id) {
        for (String s : new String[]{"lobby", id}) try {
            for (JsonElement o : JsonParser.parseString(Files.readString(root.resolve("servers").resolve(s).resolve("ops.json"))).getAsJsonArray())
                if (o.getAsJsonObject().get("uuid").getAsString().equalsIgnoreCase(p.getUniqueId().toString())) return true;
        } catch (IOException | RuntimeException x) { log.warn("读不到 {} 的管理员名单：{}", s, x.toString()); }
        return false;
    }
}
