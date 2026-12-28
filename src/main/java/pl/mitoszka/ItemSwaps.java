package pl.mitoszka;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import pl.mitoszka.mixin.ContainerScreenAccessor;

/** Zamiana wybranego slotu ekwipunku z wybranym slotem paska. */
public class ItemSwaps {
    private static final Set<String> held = new HashSet<>();

    static void register() {
        // tryb wspólnego klawisza: najedź w ekwipunku na przedmiot z pary i naciśnij klawisz
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof InventoryScreen)) return;
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, event) -> {
                Config c = Mitoszka.config;
                if (!c.itemSwap || !c.itemSwapShared || !Mitoszka.itemKey.matches(event)
                        || current.getFocused() instanceof EditBox) return;
                Slot hovered = ((ContainerScreenAccessor) current).mitoszka$hoveredSlot();
                if (hovered == null) return;
                for (Config.ItemSwap s : c.itemSwaps) {
                    if (s.eq == hovered.index || s.bar == hovered.index) {
                        swap(mc, s);
                        return;
                    }
                }
            });
        });
    }

    private static void swap(Minecraft mc, Config.ItemSwap s) {
        if (s.eq < 9 || s.bar < 36 || !Swapper.ready(mc) || mc.player.isSpectator()) return;
        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId,
                s.eq, s.bar - 36, ClickType.SWAP, mc.player);
    }

    private static boolean down(Minecraft mc, String name) {
        InputConstants.Key key = InputConstants.getKey(name);
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == GLFW.GLFW_PRESS;
        }
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
    }

    /** Tryb osobnych klawiszy: każda para ma swój, działa w grze bez otwierania ekwipunku. */
    static void tick(Minecraft mc) {
        Config c = Mitoszka.config;
        Set<String> now = new HashSet<>();
        for (Config.ItemSwap s : c.itemSwaps) {
            if (!s.key.isEmpty() && down(mc, s.key)) now.add(s.key);
        }
        if (c.itemSwap && !c.itemSwapShared && mc.screen == null) {
            for (Config.ItemSwap s : c.itemSwaps) {
                if (now.contains(s.key) && !held.contains(s.key)) swap(mc, s);
            }
        }
        held.clear();
        held.addAll(now);
    }
}
