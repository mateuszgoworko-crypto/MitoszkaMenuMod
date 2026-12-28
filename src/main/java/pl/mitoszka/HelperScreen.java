package pl.mitoszka;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Wpisujesz nazwę i widzisz, jak to zrobić. */
public class HelperScreen extends Screen {
    private record Potion(String name, String steps) { }

    private static final Potion[] POTIONS = {
            new Potion("Siła (Strength)", "W N blaze_powder"),
            new Potion("Szybkość (Swiftness)", "W N sugar"),
            new Potion("Leczenie (Healing)", "W N glistering_melon_slice"),
            new Potion("Regeneracja", "W N ghast_tear"),
            new Potion("Odporność na ogień", "W N magma_cream"),
            new Potion("Trucizna (Poison)", "W N spider_eye"),
            new Potion("Widzenie w ciemności", "W N golden_carrot"),
            new Potion("Niewidzialność", "W N golden_carrot fermented_spider_eye"),
            new Potion("Oddychanie pod wodą", "W N pufferfish"),
            new Potion("Skoczność (Leaping)", "W N rabbit_foot"),
            new Potion("Powolne opadanie", "W N phantom_membrane"),
            new Potion("Żółwi mistrz", "W N turtle_helmet"),
            new Potion("Słabość (Weakness)", "W fermented_spider_eye"),
            new Potion("Spowolnienie (Slowness)", "W N sugar fermented_spider_eye"),
            new Potion("Obrażenia (Harming)", "W N glistering_melon_slice fermented_spider_eye"),
            new Potion("Plaga (Infestation)", "W N stone"),
            new Potion("Śluz (Oozing)", "W N slime_block"),
            new Potion("Tkanie (Weaving)", "W N cobweb"),
            new Potion("Wietrzne ładunki", "W N breeze_rod")};

    private final Screen back;
    private final boolean potions;
    private String query = "";
    private int chosen;

    public HelperScreen(Screen back, boolean potions) {
        super(Component.literal(potions ? "Potions Helper" : "Crafting Helper"));
        this.back = back;
        this.potions = potions;
    }

    private List<Potion> potionMatches() {
        String q = query.toLowerCase();
        return java.util.Arrays.stream(POTIONS).filter(p -> p.name().toLowerCase().contains(q)).toList();
    }

    private List<Recipes.Recipe> recipeMatches() {
        String q = query.toLowerCase();
        return Recipes.all().stream().filter(r -> r.result().getHoverName().getString().toLowerCase().contains(q)
                || r.result().getItem().toString().contains(q)).toList();
    }

    private int count() {
        return potions ? potionMatches().size() : recipeMatches().size();
    }

    private int top() {
        return Math.max(4, height / 2 - 90);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int x = width / 2 - 150, y = top();
        g.fill(x, y, x + 300, y + 180, Theme.bg(0));
        g.drawString(font, title, x + 6, y + 6, Theme.accent(), true);
        g.drawString(font, "Szukaj: " + query + "_", x + 6, y + 20, 0xFFFFFFFF, false);
        int total = count();
        chosen = Math.max(0, Math.min(chosen, total - 1));
        int first = Math.max(0, chosen - 8);
        for (int i = first; i < Math.min(total, first + 9); i++) {
            String name = potions ? potionMatches().get(i).name() : recipeMatches().get(i).result().getHoverName().getString();
            int ry = y + 34 + (i - first) * 15;
            g.fill(x + 4, ry, x + 144, ry + 14, Theme.bg(i == chosen ? 3 : 1));
            g.drawString(font, font.plainSubstrByWidth(name, 134), x + 8, ry + 3, Theme.accent(), false);
        }
        if (total == 0) {
            g.drawString(font, "Nic nie znaleziono", x + 8, y + 38, 0xFF808890, false);
            return;
        }
        if (potions) potion(g, potionMatches().get(chosen), x + 154, y + 34);
        else recipe(g, recipeMatches().get(chosen), x + 154, y + 34, mx, my);
    }

    private void potion(GuiGraphics g, Potion p, int x, int y) {
        g.drawString(font, "W statywie po kolei:", x, y, 0xFFFFFFFF, false);
        y += 12;
        for (String step : p.steps().split(" ")) {
            ItemStack icon;
            String name;
            if (step.equals("W")) {
                icon = new ItemStack(Items.POTION);
                name = "Butelki wody";
            } else {
                String id = step.equals("N") ? "nether_wart" : step;
                icon = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id)));
                name = icon.getHoverName().getString();
            }
            g.renderItem(icon, x, y);
            g.drawString(font, font.plainSubstrByWidth(name, 118), x + 20, y + 4, 0xFFD0D8E0, false);
            y += 18;
        }
        g.drawString(font, "Redstone = dłużej", x, y + 4, 0xFF808890, false);
        g.drawString(font, "Jasnopył = mocniej", x, y + 14, 0xFF808890, false);
        g.drawString(font, "Proch = rzucana", x, y + 24, 0xFF808890, false);
    }

    private void recipe(GuiGraphics g, Recipes.Recipe r, int x, int y, int mx, int my) {
        g.drawString(font, r.station(), x, y, 0xFFFFFFFF, false);
        ItemStack hover = null;
        for (int i = 0; i < 9; i++) {
            int sx = x + i % 3 * 20, sy = y + 14 + i / 3 * 20;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF0B2038);
            List<ItemStack> options = r.grid().get(i);
            if (options.isEmpty()) continue;
            // gdy pasuje kilka (np. różne deski), pokazujemy po kolei
            ItemStack shown = options.get((int) (System.currentTimeMillis() / 1000 % options.size()));
            g.renderItem(shown, sx + 1, sy + 1);
            if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) hover = shown;
        }
        g.drawString(font, "=", x + 64, y + 38, 0xFFFFFFFF, false);
        g.renderItem(r.result(), x + 76, y + 34);
        g.renderItemDecorations(font, r.result(), x + 76, y + 34);
        if (hover != null) g.drawString(font, hover.getHoverName().getString(), x, y + 80, Theme.accent(), false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int x = width / 2 - 150, y = top() + 34;
        int row = (int) (e.y() - y) / 15;
        if (e.x() >= x + 4 && e.x() < x + 144 && e.y() >= y && row < 9) {
            chosen = Math.max(0, chosen - 8) + row;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        chosen = Math.max(0, chosen - (int) Math.signum(sy));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int ch = event.codepoint();
        if (query.length() < 30 && ch >= 32 && ch != 127 && ch <= 0xFFFF) {
            query += (char) ch;
            chosen = 0;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
            if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
            chosen = 0;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
