package pl.mitoszka;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Mitoszka implements ClientModInitializer {
    public static Config config;
    public static KeyMapping menuKey, elytraKey, lungeKey, shieldKey, panicKey, freecamKey, itemKey;
    private boolean glintApplied;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mitoszka", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, cat));
        elytraKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.elytra", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, cat));
        lungeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.lunge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, cat));
        shieldKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.shield", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        panicKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.panic", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        freecamKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.freecam", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        itemKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mitoszka.items", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, cat));
        ItemSwaps.register();
        Helpers.register();
        ShieldBreaker.register();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        AutoLogin.register();
        
        Hud.register();
        FriendlyFire.register();

        // poza światem działają tylko ekrany, więc klawisz menu trzeba łapać osobno
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof MenuScreen || screen instanceof ConfirmScreen
                    || screen instanceof HudPositionScreen || screen instanceof NotepadScreen
                    || screen instanceof HelperScreen || screen instanceof KeyBindsScreen) return;
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, event) -> {
                if (mc.level == null && menuKey.matches(event) && !(current.getFocused() instanceof EditBox)) {
                    mc.setScreen(new MenuScreen(current));
                }
            });
        });
    }

    private void tick(Minecraft mc) {
        if (!glintApplied && mc.getOverlay() == null) {
            glintApplied = true;
            Glint.apply();
            Skin.apply(config.skin);
        }
        while (panicKey.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new ConfirmScreen("Wyłączyć wszystko?", null, () -> Panic.disableAll(mc),
                    !panicKey.saveString().endsWith("enter")));
        }
        while (menuKey.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new MenuScreen());
        }
        while (elytraKey.consumeClick()) {
            if (config.elytra) {
                Swapper.toggleElytra(mc);
                AutoFlight.manualSwap();
            }
        }
        while (freecamKey.consumeClick()) Freecam.toggle(mc);
        Freecam.tick(mc);
        Macros.tick(mc);
        AutoFlight.tick(mc);
        ShieldBreaker.tick(mc);
        Extras.tick(mc);
        Totems.tick(mc);
        ItemSwaps.tick(mc);
        Swapper.tickArmor(mc);
    }
}
