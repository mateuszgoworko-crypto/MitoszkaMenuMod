package pl.mitoszka;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ServerData;

public class AutoLogin {
    private static int timer = -1;
    private static boolean done;
    private static String command = "";

    static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            Config c = Mitoszka.config;
            ServerData server = mc.getCurrentServer();
            if (done || !c.autoLogin || server == null) return;
            for (Config.Login login : c.logins) {
                if (!login.ip.isEmpty() && clean(server.ip).equals(clean(login.ip))) {
                    command = login.command.trim();
                    timer = 60; // 3 sekundy
                    break;
                }
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            timer = -1;
            done = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (timer < 0 || mc.player == null || timer-- > 0) return;
            String cmd = Mitoszka.config.autoLogin ? command : "";
            // tylko komendy, żeby hasło nigdy nie poszło na czat
            if (cmd.startsWith("/")) mc.player.connection.sendCommand(cmd.substring(1));
            done = true;
        });
    }

    private static String clean(String ip) {
        return ip.trim().toLowerCase().replaceAll(":25565$", "");
    }
}
