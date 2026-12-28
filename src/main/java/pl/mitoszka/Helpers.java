package pl.mitoszka;

import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public class Helpers {
    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            boolean crafting = screen instanceof InventoryScreen || screen instanceof CraftingScreen;
            if (crafting && Mitoszka.config.craftHelper) {
                List<AbstractWidget> buttons = Screens.getButtons(screen);
                for (AbstractWidget old : List.copyOf(buttons)) {
                    if (!(old instanceof ImageButton)) continue;   // zielona książka receptur
                    buttons.remove(old);
                    buttons.add(new BookButton(old.getX(), old.getY(), "Crafting Helper",
                            () -> mc.setScreen(new HelperScreen(screen, false))));
                    break;
                }
            }
            if (screen instanceof BrewingStandScreen && Mitoszka.config.potionHelper) {
                Screens.getButtons(screen).add(new BookButton(w / 2 - 110, h / 2 - 60, "Potions Helper",
                        () -> mc.setScreen(new HelperScreen(screen, true))));
            }
        });
    }
}
