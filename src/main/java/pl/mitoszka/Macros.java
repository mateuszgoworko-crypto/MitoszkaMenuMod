package pl.mitoszka;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import org.lwjgl.glfw.GLFW;

/** Komendy pod własnymi klawiszami. */
public class Macros {
    private static final Set<String> held = new HashSet<>();

    static String keyName(String key) {
        return key.isEmpty() ? "brak" : InputConstants.getKey(key).getDisplayName().getString();
    }

    private static boolean down(Minecraft mc, String name) {
        InputConstants.Key key = InputConstants.getKey(name);
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == GLFW.GLFW_PRESS;
        }
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
    }

    private static String clean(String ip) {
        return ip.trim().toLowerCase().replaceAll(":25565$", "");
    }

    static void tick(Minecraft mc) {
        Set<String> now = new HashSet<>();
        for (Config.Macro m : Mitoszka.config.macros) {
            if (!m.key.isEmpty() && down(mc, m.key)) now.add(m.key);
        }
        if (mc.player != null && mc.screen == null) {
            ServerData server = mc.getCurrentServer();
            for (Config.Macro m : Mitoszka.config.macros) {
                if (!now.contains(m.key) || held.contains(m.key)) continue;
                if (!m.ip.isEmpty() && (server == null || !clean(server.ip).equals(clean(m.ip)))) continue;
                String cmd = m.command.trim();
                if (cmd.startsWith("/")) mc.player.connection.sendCommand(cmd.substring(1));
                else if (!cmd.isEmpty()) mc.player.connection.sendChat(cmd);
            }
        }
        held.clear();
        held.addAll(now);
    }
}
