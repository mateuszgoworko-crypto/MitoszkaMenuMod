package pl.mitoszka;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final Identifier ICON = Identifier.fromNamespaceAndPath("mitoszka", "textures/icon.png");
    private static final String[] PARTS = {"Hełm", "Klata", "Spodnie", "Buty"};
    private static final int[] PART_COLORS = {0xFFE05050, 0xFF50D070, 0xFF5090FF, 0xFFE0C040};
    private static final Identifier[] OUTLINES = {
            Identifier.withDefaultNamespace("container/slot/helmet"),
            Identifier.withDefaultNamespace("container/slot/chestplate"),
            Identifier.withDefaultNamespace("container/slot/leggings"),
            Identifier.withDefaultNamespace("container/slot/boots")};
    // układ z rysunku: lewy pasek, środek z kolumnami, prawy pasek
    private static final int CW = 512, CH = 258, SIDE = 80, MID_X = 86, COL = 68, W = 184, ROW = 16;

    private static final String[] NAMES = {
            "Elytra Swaper", "Armor Swaper", "Lunge Swap", "Shield Breaker", "Auto Elytra", "Auto Elytra Fly",
            "Auto Login", "Auto Sprint", "Auto Totem", "Enchanting Effect", "Disable Friendly Fire",
            "Full Bright", "FPS", "Coordy", "Text Color", "Disable Everything", "Change Skin", "Reset Everything",
            "Notepad", "Background Color", "Free Cam", "Custom FOV", "", "Binds",
            "Crafting Helper", "Potions Helper",
            "Hit Hitbox", "See in Lava", "Bind Menu Open",
            "Low Fire", "Death Point", "Enemy Totem Pops", "My Totems", "Item Swaper"};
    private static final int[] LEFT = {18, 14, 19, 15, 12, 13, 11, 9};
    private static final int[] RIGHT = {20, 21, 17, 16, 23, 24, 25, 28};
    private static final String[] TABS = {"Search", "Automatic", "Swaps", "Elytra", "Weapons"};
    private static final int[][] COLUMNS = {{}, {6, 7, 8, 30}, {0, 1, 2, 33}, {0, 4, 5}, {10, 3, 2, 26, 27, 29, 31, 32}};
    private static final int PER_COLUMN = 8;
    private static final boolean[] SELECTED = new boolean[5];   // wybrane kategorie; żadna = widać wszystkie
    private boolean searching;

    private record Hit(int x, int y, int w, int h, Runnable action) { }

    private final List<Hit> hits = new ArrayList<>();
    private final Screen back;
    private int page;            // 0 = kolumny, reszta = ustawienia
    private String nick = "", query = "", skinInput = "";
    private int field;           // 1 ip, 2 komenda
    private int selected;        // edytowany serwer
    private int macro;           // edytowany bind
    private int part;            // wybrana część zbroi
    private KeyMapping bindTarget;
    private boolean binding, macroBinding;
    private Config.ItemSwap swapBinding;   // para, której klawisz właśnie ustawiamy
    private int swapIndex;
    private int left, y, button;
    private float scale = 1, ox, oy;

    public MenuScreen() {
        this(null);
    }

    public MenuScreen(Screen back) {
        super(Component.literal("Mitoszka Menu 1.25"));
        this.back = back;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, minecraft.level == null ? 0xFF0B1220 : 0x60000000);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public void removed() {
        Mitoszka.config.save();
    }

    private void changed(boolean glint) {
        Mitoszka.config.save();
        if (glint) Glint.apply();
    }

    private void open(int next) {
        page = next;
        nick = "";
        field = 0;
        skinInput = "";
    }

    private static boolean toggles(int id) {
        return id != 9 && id != 14 && id != 15 && id != 16 && id != 17 && id != 18 && id != 19 && id != 22 && id != 23 && id != 28;
    }

    private boolean isOn(int id) {
        Config c = Mitoszka.config;
        return switch (id) {
            case 0 -> c.elytra;
            case 1 -> c.armor;
            case 2 -> c.lunge;
            case 3 -> c.shield;
            case 4 -> c.autoElytra;
            case 5 -> c.autoFly;
            case 6 -> c.autoLogin;
            case 7 -> c.autoSprint;
            case 8 -> c.autoTotem;
            case 9 -> c.hideGlint || c.color != 0 || c.strength != 100;
            case 10 -> c.noFriendlyFire;
            case 11 -> c.fullBright;
            case 12 -> c.showFps;
            case 13 -> c.showCoords;
            case 16 -> !c.skin.isEmpty();
            case 20 -> Freecam.active();
            case 21 -> c.customFov;
            case 23 -> !c.macros.isEmpty();
            case 24 -> c.craftHelper;
            case 25 -> c.potionHelper;
            case 26 -> c.hitboxes;
            case 27 -> c.seeLava;
            case 29 -> c.lowFire;
            case 30 -> c.deathPoint;
            case 31 -> c.totemPops;
            case 32 -> c.totemCount;
            case 33 -> c.itemSwap;
            default -> false;
        };
    }

    private void toggle(int id) {
        Config c = Mitoszka.config;
        switch (id) {
            case 0 -> c.elytra = !c.elytra;
            case 1 -> c.armor = !c.armor;
            case 2 -> c.lunge = !c.lunge;
            case 3 -> c.shield = !c.shield;
            case 4 -> c.autoElytra = !c.autoElytra;
            case 5 -> c.autoFly = !c.autoFly;
            case 6 -> c.autoLogin = !c.autoLogin;
            case 7 -> c.autoSprint = !c.autoSprint;
            case 8 -> c.autoTotem = !c.autoTotem;
            case 10 -> c.noFriendlyFire = !c.noFriendlyFire;
            case 11 -> c.fullBright = !c.fullBright;
            case 12 -> c.showFps = !c.showFps;
            case 13 -> c.showCoords = !c.showCoords;
            case 20 -> Freecam.toggle(minecraft);
            case 21 -> c.customFov = !c.customFov;
            case 24 -> c.craftHelper = !c.craftHelper;
            case 25 -> c.potionHelper = !c.potionHelper;
            case 26 -> c.hitboxes = !c.hitboxes;
            case 27 -> c.seeLava = !c.seeLava;
            case 29 -> c.lowFire = !c.lowFire;
            case 30 -> c.deathPoint = !c.deathPoint;
            case 31 -> c.totemPops = !c.totemPops;
            case 32 -> c.totemCount = !c.totemCount;
            case 33 -> c.itemSwap = !c.itemSwap;
            default -> { }
        }
        changed(false);
    }

    /** Numer strony ustawień danej opcji, 0 = nie ma. */
    private static int settings(int id) {
        return switch (id) {
            case 0 -> 6;
            case 1 -> 2;
            case 2 -> 4;
            case 3 -> 7;
            case 6 -> 5;
            case 9 -> 1;
            case 10 -> 3;
            case 12 -> 8;
            case 13 -> 9;
            case 15 -> 21;
            case 16 -> 22;
            case 20 -> 23;
            case 21 -> 24;
            case 23 -> 25;
            case 26 -> 27;
            case 28 -> 28;
            case 30 -> 29;
            case 31 -> 30;
            case 32 -> 31;
            case 33 -> 32;
            default -> 0;
        };
    }

    private void click(int id) {
        Config c = Mitoszka.config;
        if (button == 1 && settings(id) != 0) {
            open(settings(id));
        } else if (toggles(id)) {
            toggle(id);
        } else if (id == 14) {
            c.accent = Math.floorMod(c.accent + (button == 1 ? -1 : 1), Theme.ACCENTS.length);
            changed(false);
        } else if (id == 19) {
            c.background = Math.floorMod(c.background + (button == 1 ? -1 : 1), Theme.BACKGROUNDS.length);
            changed(false);
        } else if (id == 15) {
            open(21);
        } else if (id == 17) {
            minecraft.setScreen(new ConfirmScreen("Zresetować wszystko?", this, Panic::resetAll, true));
        } else if (id == 18) {
            minecraft.setScreen(new NotepadScreen(this));
        } else {
            open(settings(id));
        }
    }

    /** Kafelek opcji; strzałka po prawej (albo PPM) otwiera ustawienia. */
    private void cell(GuiGraphics g, int mx, int my, int x, int cy, int w, int h, int id) {
        boolean on = isOn(id);
        boolean hover = mx >= x && mx < x + w && my >= cy && my < cy + h;
        g.fill(x, cy, x + w - 1, cy + h - 1, Theme.bg(hover ? 3 : on ? 2 : 1));
        if (on) g.fill(x, cy, x + 2, cy + h - 1, Theme.accent());
        boolean arrow = toggles(id) && settings(id) != 0;
        List<FormattedCharSequence> lines = font.split(Component.literal(NAMES[id]), w - (arrow ? 15 : 8));
        int ty = cy + (h - lines.size() * 9) / 2;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x + 4, ty, Theme.accent(), false);
            ty += 9;
        }
        if (arrow) {
            g.drawString(font, ">", x + w - 9, cy + (h - 8) / 2, 0xFFFFFFFF, false);
            hits.add(new Hit(x + w - 12, cy, 12, h, () -> open(settings(id))));
        }
        hits.add(new Hit(x, cy, w, h, () -> click(id)));
    }

    private void row(GuiGraphics g, int mx, int my, String text, boolean on, Runnable action) {
        boolean hover = mx >= left && mx < left + W && my >= y && my < y + ROW;
        g.fill(left, y, left + W, y + ROW, Theme.bg(hover ? 3 : on ? 2 : 1));
        g.drawString(font, text, left + 6, y + 4, on ? Theme.accent() : 0xFFD0D8E0, false);
        g.fill(left + W - 5, y + 1, left + W - 2, y + ROW - 1, on ? Theme.accent() : 0xFF4A6478);
        hits.add(new Hit(left, y, W, ROW, action));
        y += ROW;
    }

    private void bindRow(GuiGraphics g, int mx, int my, String prefix, KeyMapping key) {
        String label = binding && bindTarget == key ? (key == Mitoszka.menuKey ? "naciśnij (ESC = anuluj)" : "naciśnij (ESC = brak)")
                : key.isUnbound() ? "brak" : key.getTranslatedKeyMessage().getString();
        row(g, mx, my, prefix + label, false, () -> { binding = true; bindTarget = key; });
    }

    private void scaleRow(GuiGraphics g, int mx, int my, int value, java.util.function.IntConsumer set) {
        row(g, mx, my, "Rozmiar: " + value + "%  (LPM+ PPM-)", false, () -> {
            set.accept(Math.max(50, Math.min(200, value + (button == 1 ? -10 : 10))));
            changed(false);
        });
    }

    private void slot(GuiGraphics g, int x, int sy, int border) {
        g.fill(x - 1, sy - 1, x + 17, sy + 17, border);
        g.fill(x, sy, x + 16, sy + 16, 0xFF0B2038);
    }

    private String tail(String s) {
        while (font.width(s) > 115) s = s.substring(1);
        return s;
    }

    private void addFriend() {
        Config c = Mitoszka.config;
        if (!nick.isEmpty() && c.friends.size() < 8 && !c.friends.contains(nick)) {
            c.friends.add(nick);
            changed(false);
        }
        nick = "";
    }

    private void addHitboxFriend() {
        Config c = Mitoszka.config;
        if (!nick.isEmpty() && c.hitboxFriends.size() < 8
                && c.hitboxFriends.stream().noneMatch(nick::equalsIgnoreCase)) {
            c.hitboxFriends.add(nick);
            changed(false);
        }
        nick = "";
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        scale = Math.min(1.25f, Math.min((width - 8f) / CW, (height - 8f) / CH));
        ox = (width - CW * scale) / 2;
        oy = (height - CH * scale) / 2;
        int mx = (int) ((mouseX - ox) / scale), my = (int) ((mouseY - oy) / scale);
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);

        // nagłówek
        g.fill(MID_X, 0, MID_X + 5 * COL, 30, Theme.bg(0));
        Component name = title.copy().withStyle(ChatFormatting.BOLD);
        int textWidth = font.width(name) * 2;
        int tx = MID_X + (5 * COL - textWidth - 36) / 2;
        g.pose().pushMatrix();
        g.pose().translate((float) tx, 7f);
        g.pose().scale(2f, 2f);
        g.drawString(font, name, 0, 0, Theme.accent(), true);
        g.pose().popMatrix();
        g.blit(RenderPipelines.GUI_TEXTURED, ICON, tx + textWidth + 8, 1, 0f, 0f, 28, 28, 28, 28);

        for (int i = 0; i < LEFT.length; i++) cell(g, mx, my, 0, i * 28, SIDE, 28, LEFT[i]);
        for (int i = 0; i < RIGHT.length; i++) cell(g, mx, my, CW - SIDE, i * 30, SIDE, 30, RIGHT[i]);

        g.fill(MID_X, 34, MID_X + 5 * COL, CH, Theme.bg(0));
        if (page == 0) {
            columns(g, mx, my);
        } else {
            left = MID_X + (5 * COL - W) / 2;
            y = 38;
            settingsPage(g, mx, my);
        }
        g.pose().popMatrix();
    }

    private void columns(GuiGraphics g, int mx, int my) {
        boolean any = SELECTED[1] || SELECTED[2] || SELECTED[3] || SELECTED[4];
        for (int i = 0; i < TABS.length; i++) {
            int col = i, x = MID_X + i * COL;
            boolean active = i == 0 ? searching : SELECTED[i];
            g.fill(x, 34, x + COL - 1, 50, Theme.bg(active ? 2 : 1));
            String label = i != 0 || !searching ? TABS[i] : query.isEmpty() ? "pisz..." : query + "_";
            while (font.width(label) > COL - 6) label = label.substring(1);
            g.drawString(font, label, x + 4, 38, active ? Theme.accent() : 0xFFB0B8C0, false);
            if (active) g.fill(x, 48, x + COL - 1, 50, Theme.accent());
            hits.add(new Hit(x, 34, COL, 16, () -> {
                if (col == 0) {
                    searching = !searching;
                    query = "";
                } else {
                    SELECTED[col] = !SELECTED[col];
                }
            }));
            if (!any) continue;   // bez wybranej kategorii układa to flow() niżej
            if (i == 0) {
                if (searching && !query.isEmpty()) column(g, mx, my, 0, found(PER_COLUMN));
            } else if (SELECTED[i]) {
                column(g, mx, my, i, COLUMNS[i]);
            }
        }
        if (!any) flow(g, mx, my, searching && !query.isEmpty() ? found(PER_COLUMN * TABS.length) : everything());
    }

    /** Wszystkie opcje z kategorii, bez powtórek. Nowa opcja w COLUMNS sama trafia na swoje miejsce. */
    private static int[] everything() {
        return java.util.Arrays.stream(COLUMNS).flatMapToInt(java.util.Arrays::stream).distinct().toArray();
    }

    private int[] found(int limit) {
        String q = query.toLowerCase();
        return java.util.stream.IntStream.range(0, NAMES.length)
                .filter(n -> !NAMES[n].isEmpty() && NAMES[n].toLowerCase().contains(q)).limit(limit).toArray();
    }

    /** Od góry do dołu, po 8 w kolumnie, potem następna kolumna. */
    private void flow(GuiGraphics g, int mx, int my, int[] ids) {
        for (int n = 0; n < Math.min(ids.length, PER_COLUMN * TABS.length); n++) {
            cell(g, mx, my, MID_X + n / PER_COLUMN * COL, 52 + n % PER_COLUMN * 25, COL, 25, ids[n]);
        }
    }

    private void column(GuiGraphics g, int mx, int my, int col, int[] ids) {
        for (int n = 0; n < ids.length; n++) cell(g, mx, my, MID_X + col * COL, 52 + n * 25, COL, 25, ids[n]);
    }

    private void settingsPage(GuiGraphics g, int mx, int my) {
        Config c = Mitoszka.config;
        row(g, mx, my, "< back", false, () -> { page = 0; field = 0; changed(false); });
        if (page == 1) {
            row(g, mx, my, "Widoczne świecenie", !c.hideGlint, () -> { c.hideGlint = !c.hideGlint; changed(true); });
            row(g, mx, my, "Kolor: " + Glint.NAMES[c.color], c.color != 0,
                    () -> { c.color = (c.color + 1) % Glint.COLORS.length; changed(true); });
            row(g, mx, my, "Mocniej (+25%)", false, () -> { c.strength = Math.min(300, c.strength + 25); changed(true); });
            row(g, mx, my, "Słabiej (-25%)", false, () -> { c.strength = Math.max(25, c.strength - 25); changed(true); });
            row(g, mx, my, "Siła: " + c.strength + "%", false, () -> { c.strength = 100; changed(true); });
        } else if (page == 2) {
            row(g, mx, my, "Włączony (10 użyć lub mniej)", c.armor, () -> { c.armor = !c.armor; changed(false); });
            row(g, mx, my, "Wykrzyknik od: " + c.warn + "  (LPM+ PPM-)", false,
                    () -> { c.warn = button == 1 ? Math.max(15, c.warn - 5) : Math.min(500, c.warn + 5); changed(false); });
            row(g, mx, my, "Pokazuj zużycie zbroi", c.armorHud, () -> { c.armorHud = !c.armorHud; changed(false); });
            row(g, mx, my, "Ustaw pozycję  >", false, () -> minecraft.setScreen(new HudPositionScreen(this, Hud.ARMOR)));
            scaleRow(g, mx, my, c.armorScale, v -> c.armorScale = v);
            g.fill(left, y, left + W, y + 22, Theme.bg(1));
            g.drawString(font, PARTS[part], left + 8, y + 7, PART_COLORS[part], false);
            for (int i = 0; i < 4; i++) {
                int p = i;
                int sx = left + 90 + i * 22;
                slot(g, sx, y + 2, part == i ? PART_COLORS[i] : 0xFF1A3450);
                g.blitSprite(RenderPipelines.GUI_TEXTURED, OUTLINES[i], sx, y + 2, 16, 16);
                hits.add(new Hit(sx, y + 2, 17, 17, () -> part = p));
            }
            y += 22;
            g.fill(left, y, left + W, y + 84, Theme.bg(1));
            for (int i = 9; i < 45; i++) {
                int slot = i;
                int n = i - 9;
                int sx = left + 11 + (n % 9) * 18;
                int sy = y + 4 + (n / 9) * 19 + (n >= 27 ? 4 : 0);
                slot(g, sx, sy, c.slots[i] == 0 ? 0xFF1A3450 : PART_COLORS[c.slots[i] - 1]);
                if (minecraft.player != null) {
                    var item = minecraft.player.inventoryMenu.getSlot(i).getItem();
                    if (item.isEmpty() && c.slots[i] != 0) {
                        g.blitSprite(RenderPipelines.GUI_TEXTURED, OUTLINES[c.slots[i] - 1], sx, sy, 16, 16);
                    }
                    g.renderItem(item, sx, sy);
                }
                hits.add(new Hit(sx, sy, 17, 17, () -> {
                    c.slots[slot] = c.slots[slot] == part + 1 ? 0 : part + 1;
                    changed(false);
                }));
            }
            y += 84;
        } else if (page == 3) {
            row(g, mx, my, "Włączone", c.noFriendlyFire, () -> { c.noFriendlyFire = !c.noFriendlyFire; changed(false); });
            row(g, mx, my, "Tylko broń biała", c.weaponsOnly, () -> { c.weaponsOnly = !c.weaponsOnly; changed(false); });
            row(g, mx, my, "Nick: " + nick + "_  (Enter)", false, this::addFriend);
            for (String name : List.copyOf(c.friends)) {
                row(g, mx, my, name + "  (kliknij = usuń)", true, () -> { c.friends.remove(name); changed(false); });
            }
        } else if (page == 4) {
            row(g, mx, my, "Włączony", c.lunge, () -> { c.lunge = !c.lunge; changed(false); });
            row(g, mx, my, "Slot włóczni: " + (c.spearSlot + 1), false,
                    () -> { c.spearSlot = (c.spearSlot + (button == 1 ? 8 : 1)) % 9; changed(false); });
            row(g, mx, my, "Slot do swapa: " + (c.swapSlot + 1), false,
                    () -> { c.swapSlot = (c.swapSlot + (button == 1 ? 8 : 1)) % 9; changed(false); });
            bindRow(g, mx, my, "Klawisz: ", Mitoszka.lungeKey);
        } else if (page == 5) {
            row(g, mx, my, "Włączony", c.autoLogin, () -> { c.autoLogin = !c.autoLogin; changed(false); });
            for (int i = 0; i < c.logins.size(); i++) {
                int n = i;
                String ip = c.logins.get(i).ip;
                row(g, mx, my, (i + 1) + ". " + (ip.isEmpty() ? "(brak IP)" : tail(ip)), selected == i,
                        () -> { selected = n; field = 0; });
            }
            if (c.logins.size() < 5) {
                row(g, mx, my, "+ Dodaj serwer", false, () -> {
                    c.logins.add(new Config.Login());
                    selected = c.logins.size() - 1;
                    field = 1;
                    changed(false);
                });
            }
            if (selected < c.logins.size()) {
                Config.Login l = c.logins.get(selected);
                row(g, mx, my, "IP: " + tail(l.ip) + (field == 1 ? "_" : ""), field == 1, () -> field = 1);
                int space = l.command.indexOf(' ');
                String hidden = space < 0 ? l.command
                        : l.command.substring(0, space + 1) + "*".repeat(Math.min(16, l.command.length() - space - 1));
                row(g, mx, my, "Komenda: " + tail(hidden) + (field == 2 ? "_" : ""), field == 2, () -> field = 2);
                row(g, mx, my, "Usuń ten serwer", false, () -> {
                    c.logins.remove(selected);
                    selected = 0;
                    field = 0;
                    changed(false);
                });
            }
        } else if (page == 7) {
            row(g, mx, my, "Włączony", c.shield, () -> { c.shield = !c.shield; changed(false); });
            row(g, mx, my, "Slot siekiery: " + (c.axeSlot + 1), false,
                    () -> { c.axeSlot = (c.axeSlot + (button == 1 ? 8 : 1)) % 9; changed(false); });
            row(g, mx, my, "Potem wróć na slot: " + (c.shieldBackSlot + 1), false,
                    () -> { c.shieldBackSlot = (c.shieldBackSlot + (button == 1 ? 8 : 1)) % 9; changed(false); });
            bindRow(g, mx, my, "Bind wł/wył: ", Mitoszka.shieldKey);
        } else if (page == 8) {
            row(g, mx, my, "Pokazuj FPS", c.showFps, () -> { c.showFps = !c.showFps; changed(false); });
            row(g, mx, my, "Ustaw pozycję  >", false, () -> minecraft.setScreen(new HudPositionScreen(this, Hud.FPS)));
            scaleRow(g, mx, my, c.fpsScale, v -> c.fpsScale = v);
        } else if (page == 9) {
            row(g, mx, my, "Pokazuj koordynaty", c.showCoords, () -> { c.showCoords = !c.showCoords; changed(false); });
            row(g, mx, my, "Ustaw pozycję  >", false, () -> minecraft.setScreen(new HudPositionScreen(this, Hud.COORDS)));
            scaleRow(g, mx, my, c.coordsScale, v -> c.coordsScale = v);
        } else if (page == 21) {
            row(g, mx, my, "Wyłącz wszystkie opcje", false,
                    () -> minecraft.setScreen(new ConfirmScreen("Wyłączyć wszystko?", this,
                            () -> Panic.disableAll(minecraft), true)));
            bindRow(g, mx, my, "Bind: ", Mitoszka.panicKey);
        } else if (page == 22) {
            row(g, mx, my, "Nick: " + skinInput + "_  (Enter)", false, () -> Skin.apply(skinInput));
            row(g, mx, my, "Przywróć mój skin", false, () -> Skin.apply(""));
            row(g, mx, my, !Skin.status.isEmpty() ? Skin.status
                    : "Teraz: " + (c.skin.isEmpty() ? "mój skin" : c.skin), false, () -> { });
        } else if (page == 23) {
            row(g, mx, my, "Włączony", Freecam.active(), () -> Freecam.toggle(minecraft));
            bindRow(g, mx, my, "Bind wł/wył: ", Mitoszka.freecamKey);
        } else if (page == 24) {
            row(g, mx, my, "Włączony", c.customFov, () -> toggle(21));
            row(g, mx, my, "FOV: " + c.fov + "  (LPM+ PPM-)", false, () -> {
                c.fov = Math.max(30, Math.min(160, c.fov + (button == 1 ? -5 : 5)));
                changed(false);
            });
        } else if (page == 25) {
            macros(g, mx, my);
        } else if (page == 27) {
            row(g, mx, my, "Włączone", c.hitboxes, () -> toggle(26));
            row(g, mx, my, "Widać przez ściany", c.hitboxWalls, () -> { c.hitboxWalls = !c.hitboxWalls; changed(false); });
            row(g, mx, my, "Nick: " + nick + "_  (Enter)", false, this::addHitboxFriend);
            for (String name : List.copyOf(c.hitboxFriends)) {
                row(g, mx, my, name + "  (kliknij = usuń)", true, () -> { c.hitboxFriends.remove(name); changed(false); });
            }
        } else if (page == 28) {
            bindRow(g, mx, my, "Klawisz menu: ", Mitoszka.menuKey);
        } else if (page == 29) {
            row(g, mx, my, "Włączony", c.deathPoint, () -> toggle(30));
            row(g, mx, my, "Ustaw pozycję  >", false, () -> minecraft.setScreen(new HudPositionScreen(this, Hud.DEATH)));
            scaleRow(g, mx, my, c.deathScale, v -> c.deathScale = v);
            row(g, mx, my, "Usuń zapisany punkt", false, () -> { c.deathDim = ""; changed(false); });
        } else if (page == 30) {
            row(g, mx, my, "Włączone", c.totemPops, () -> toggle(31));
            row(g, mx, my, "Ustaw pozycję  >", false, () -> minecraft.setScreen(new HudPositionScreen(this, Hud.POPS)));
            scaleRow(g, mx, my, c.popScale, v -> c.popScale = v);
            row(g, mx, my, "Wyzeruj licznik", false, Totems.pops::clear);
        } else if (page == 31) {
            row(g, mx, my, "Włączone", c.totemCount, () -> toggle(32));
            row(g, mx, my, "Ustaw pozycję  >", false, () -> minecraft.setScreen(new HudPositionScreen(this, Hud.MINE)));
            scaleRow(g, mx, my, c.totScale, v -> c.totScale = v);
        } else if (page == 32) {
            itemSwaps(g, mx, my);
        } else if (page == 6) {
            row(g, mx, my, "Włączony", c.elytra, () -> { c.elytra = !c.elytra; changed(false); });
            bindRow(g, mx, my, "Klawisz: ", Mitoszka.elytraKey);
        }
    }

    private void itemSwaps(GuiGraphics g, int mx, int my) {
        Config c = Mitoszka.config;
        if (c.itemSwaps.isEmpty()) c.itemSwaps.add(new Config.ItemSwap());
        swapIndex = Math.min(swapIndex, c.itemSwaps.size() - 1);
        Config.ItemSwap s = c.itemSwaps.get(swapIndex);
        row(g, mx, my, "Włączony", c.itemSwap, () -> toggle(33));
        row(g, mx, my, c.itemSwapShared ? "Tryb: 1 klawisz + najedź" : "Tryb: osobne klawisze", false,
                () -> { c.itemSwapShared = !c.itemSwapShared; changed(false); });
        if (c.itemSwapShared) {
            bindRow(g, mx, my, "Klawisz: ", Mitoszka.itemKey);
        } else {
            row(g, mx, my, "Klawisz pary: " + (swapBinding == s ? "naciśnij (ESC = brak)" : Macros.keyName(s.key)), false,
                    () -> { macroBinding = true; swapBinding = s; });
        }
        row(g, mx, my, "Para " + (swapIndex + 1) + "/" + c.itemSwaps.size() + "  (LPM dalej, PPM wstecz)", true, () -> {
            swapIndex = Math.floorMod(swapIndex + (button == 1 ? -1 : 1), c.itemSwaps.size());
        });
        g.fill(left, y, left + W, y + 84, Theme.bg(1));
        for (int i = 9; i < 45; i++) {
            int slot = i;
            int n = i - 9;
            int sx = left + 11 + (n % 9) * 18;
            int sy = y + 4 + (n / 9) * 19 + (n >= 27 ? 4 : 0);
            slot(g, sx, sy, s.bar == i ? 0xFFFF3030 : s.eq == i ? 0xFF3080FF : 0xFF1A3450);
            if (minecraft.player != null) g.renderItem(minecraft.player.inventoryMenu.getSlot(i).getItem(), sx, sy);
            hits.add(new Hit(sx, sy, 17, 17, () -> {
                if (slot >= 36) s.bar = s.bar == slot ? -1 : slot;
                else s.eq = s.eq == slot ? -1 : slot;
                changed(false);
            }));
        }
        y += 84;
        if (c.itemSwaps.size() < 8) {
            row(g, mx, my, "+ Dodaj parę", false, () -> {
                c.itemSwaps.add(new Config.ItemSwap());
                swapIndex = c.itemSwaps.size() - 1;
                changed(false);
            });
        }
        row(g, mx, my, "Usuń tę parę", false, () -> {
            c.itemSwaps.remove(s);
            swapIndex = 0;
            changed(false);
        });
    }

    private void macros(GuiGraphics g, int mx, int my) {
        Config c = Mitoszka.config;
        for (int i = 0; i < c.macros.size(); i++) {
            int n = i;
            Config.Macro m = c.macros.get(i);
            row(g, mx, my, tail("[" + Macros.keyName(m.key) + "] " + m.command), macro == i,
                    () -> { macro = n; field = 0; });
        }
        if (c.macros.size() < 5) {
            row(g, mx, my, "+ Dodaj bind", false, () -> {
                c.macros.add(new Config.Macro());
                macro = c.macros.size() - 1;
                field = 2;
                changed(false);
            });
        }
        if (macro < c.macros.size()) {
            Config.Macro m = c.macros.get(macro);
            row(g, mx, my, "IP: " + (m.ip.isEmpty() && field != 1 ? "(wszędzie)" : tail(m.ip))
                    + (field == 1 ? "_" : ""), field == 1, () -> field = 1);
            row(g, mx, my, "Komenda: " + tail(m.command) + (field == 2 ? "_" : ""), field == 2, () -> field = 2);
            row(g, mx, my, "Klawisz: " + (macroBinding ? "naciśnij (ESC = brak)" : Macros.keyName(m.key)), false,
                    () -> { macroBinding = true; field = 0; });
            row(g, mx, my, "Usuń ten bind", false, () -> {
                c.macros.remove(macro);
                macro = 0;
                field = 0;
                changed(false);
            });
        }
    }

    private void setMacroKey(String key) {
        Config c = Mitoszka.config;
        if (swapBinding != null) swapBinding.key = key;
        else if (macro < c.macros.size()) c.macros.get(macro).key = key;
        swapBinding = null;
        macroBinding = false;
        changed(false);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int ch = event.codepoint();
        Config c = Mitoszka.config;
        boolean printable = ch >= 32 && ch != 127 && ch <= 0xFFFF;
        if (!printable || binding || macroBinding) return super.charTyped(event);
        if (page == 0) {
            if (query.length() < 24 && ch != '\\') {
                query += (char) ch;
                searching = true;
            }
            return true;
        }
        if (page == 3 || page == 27) {
            if (nick.length() < 16 && ch < 128 && (Character.isLetterOrDigit(ch) || ch == '_')) nick += (char) ch;
            return true;
        }
        if (page == 22) {
            if (skinInput.length() < 16 && ch < 128 && (Character.isLetterOrDigit(ch) || ch == '_')) skinInput += (char) ch;
            return true;
        }
        if (page == 5 && field != 0 && selected < c.logins.size()) {
            Config.Login l = c.logins.get(selected);
            if (field == 1 && ch != ' ' && l.ip.length() < 64) l.ip += (char) ch;
            if (field == 2 && l.command.length() < 100) l.command += (char) ch;
            return true;
        }
        if (page == 25 && field != 0 && macro < c.macros.size()) {
            Config.Macro m = c.macros.get(macro);
            if (field == 1 && ch != ' ' && m.ip.length() < 64) m.ip += (char) ch;
            if (field == 2 && m.command.length() < 100) m.command += (char) ch;
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        button = event.button();
        if (macroBinding && swapBinding != null && button < 2) {
            macroBinding = false;
            swapBinding = null;
            return true;
        }
        if (binding && bindTarget == Mitoszka.itemKey) {
            binding = false;
            return true;
        }
        if (macroBinding) {
            setMacroKey(InputConstants.Type.MOUSE.getOrCreate(button).getName());
            return true;
        }
        if (binding && bindTarget == Mitoszka.menuKey && button < 2) {
            binding = false;
            return true;
        }
        if (binding) {
            bindTarget.setKey(InputConstants.Type.MOUSE.getOrCreate(button));
            KeyMapping.resetMapping();
            minecraft.options.save();
            binding = false;
            return true;
        }
        if (button == 0 || button == 1) {
            double px = (event.x() - ox) / scale, py = (event.y() - oy) / scale;
            for (Hit h : hits) {
                if (px >= h.x && px < h.x + h.w && py >= h.y && py < h.y + h.h) {
                    h.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static String chop(String s) {
        return s.isEmpty() ? s : s.substring(0, s.length() - 1);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        Config c = Mitoszka.config;
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        boolean erase = key == GLFW.GLFW_KEY_BACKSPACE;
        boolean esc = key == GLFW.GLFW_KEY_ESCAPE;
        if (macroBinding) {
            setMacroKey(esc ? "" : InputConstants.getKey(event).getName());
            return true;
        }
        if (binding && esc && bindTarget == Mitoszka.menuKey) {
            binding = false;
            return true;
        }
        if (binding) {
            bindTarget.setKey(esc ? InputConstants.UNKNOWN : InputConstants.getKey(event));
            KeyMapping.resetMapping();
            minecraft.options.save();
            binding = false;
            return true;
        }
        if (esc) {
            if (page == 0) return super.keyPressed(event);
            page = 0;   // najpierw wraca do kolumn
            field = 0;
            changed(false);
            return true;
        }
        if (page == 0 && erase) {
            query = chop(query);
            return true;
        }
        if ((page == 3 || page == 27) && (erase || enter)) {
            if (erase) nick = chop(nick);
            else if (page == 3) addFriend();
            else addHitboxFriend();
            return true;
        }
        if (page == 22 && (erase || enter)) {
            if (erase) skinInput = chop(skinInput);
            else Skin.apply(skinInput);
            return true;
        }
        if ((page == 5 || page == 25) && field != 0) {
            if (erase && page == 5 && selected < c.logins.size()) {
                Config.Login l = c.logins.get(selected);
                if (field == 1) l.ip = chop(l.ip);
                else l.command = chop(l.command);
            }
            if (erase && page == 25 && macro < c.macros.size()) {
                Config.Macro m = c.macros.get(macro);
                if (field == 1) m.ip = chop(m.ip);
                else m.command = chop(m.command);
            }
            if (enter) {
                field = 0;
                changed(false);
            }
            return true;
        }
        if (page != 3 && page != 22 && page != 27 && !(page == 0 && searching) && Mitoszka.menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
