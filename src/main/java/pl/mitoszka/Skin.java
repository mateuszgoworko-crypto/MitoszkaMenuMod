package pl.mitoszka;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerSkin;

/** Skin innego gracza po nicku. Widoczny tylko u Ciebie. */
public class Skin {
    private static PlayerSkin skin;
    private static int request;
    static String status = "";

    public static PlayerSkin current() {
        return skin;
    }

    static void apply(String nick) {
        Minecraft mc = Minecraft.getInstance();
        int id = ++request;
        if (nick.isEmpty()) {
            skin = null;
            status = "";
            Mitoszka.config.skin = "";
            Mitoszka.config.save();
            return;
        }
        status = "Pobieram...";
        CompletableFuture.supplyAsync(() -> mc.services().profileResolver().fetchByName(nick))
                .thenComposeAsync(profile -> profile.isPresent() ? mc.getSkinManager().get(profile.get())
                        : CompletableFuture.completedFuture(Optional.<PlayerSkin>empty()), mc)
                .whenCompleteAsync((found, error) -> {
                    if (id != request) return;   // w międzyczasie wybrano coś innego
                    if (error != null || found.isEmpty()) {
                        status = "Nie znaleziono: " + nick;
                        return;
                    }
                    skin = found.get();
                    status = "";
                    Mitoszka.config.skin = nick;
                    Mitoszka.config.save();
                }, mc);
    }
}
