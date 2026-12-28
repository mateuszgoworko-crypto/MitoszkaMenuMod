package pl.mitoszka;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public boolean elytra = true;
    public boolean armor = false;
    public boolean autoElytra = false;
    public boolean autoFly = false;
    public boolean armorHud = false;
    public int hudX = 4, hudY = 4;
    public int warn = 50;          // wykrzyknik od tylu pozostałych użyć
    public boolean lunge = false;
    public int spearSlot = 0, swapSlot = 1;   // hotbar 0..8
    public boolean autoLogin = false;
    public String loginIp = "", loginCommand = "";   // stary format, przenoszony do listy
    public java.util.List<Login> logins = new java.util.ArrayList<>();
    public boolean autoSprint = false, autoTotem = false, info = false;
    public boolean fullBright = false;
    public boolean showFps = false, showCoords = false;
    public int fpsX = 60, fpsY = 4, coordsX = 60, coordsY = 16;
    public int armorScale = 100, fpsScale = 100, coordsScale = 100;   // procent
    public int accent = 0, background = 0;
    public boolean shield = false;
    public int axeSlot = 1, shieldBackSlot = 0;   // hotbar 0..8
    public boolean noFriendlyFire = false;
    public boolean weaponsOnly = false;
    public java.util.List<String> friends = new java.util.ArrayList<>();
    public String skin = "";   // nick, którego skin nosisz
    public boolean customFov = false, craftHelper = false, potionHelper = false;
    public int fov = 90;
    public java.util.List<Macro> macros = new java.util.ArrayList<>();

    public static class Macro {
        public String ip = "", command = "", key = "";
    }

    public boolean hitboxes = false, hitboxWalls = false, seeLava = false;
    public java.util.List<String> hitboxFriends = new java.util.ArrayList<>();
    public boolean lowFire = false, deathPoint = false, totemPops = false, totemCount = false;
    public int deathX, deathY, deathZ;
    public String deathDim = "";   // pusty = brak zapisanej śmierci
    public int popX = 4, popY = 100, totX = 4, totY = 80, deathHudX = 4, deathHudY = 150;
    public int popScale = 100, totScale = 100, deathScale = 100;
    public boolean itemSwap = false, itemSwapShared = true;
    public java.util.List<ItemSwap> itemSwaps = new java.util.ArrayList<>();

    public static class ItemSwap {
        public int eq = -1, bar = -1;   // sloty ekwipunku: 9..35 i 36..44
        public String key = "";
    }
    public boolean hideGlint = false;
    public int color = 0;          // 0 = oryginalny kolor
    public int strength = 100;     // procent
    /** Indeks = slot ekwipunku 9..44, wartość: 0 brak, 1 hełm, 2 klata, 3 spodnie, 4 buty */
    public int[] slots = new int[45];

    public static class Login {
        public String ip = "", command = "";
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mitoszka.json");

    static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            if (c != null && c.slots != null && c.slots.length == 45) {
                if (c.logins.isEmpty() && !c.loginIp.isEmpty()) {
                    Login old = new Login();
                    old.ip = c.loginIp;
                    old.command = c.loginCommand;
                    c.logins.add(old);
                }
                c.loginIp = "";
                if (c.info) {   // stara wspólna opcja
                    c.showFps = true;
                    c.showCoords = true;
                    c.info = false;
                }
                c.loginCommand = "";
                return c;
            }
        } catch (Exception ignored) { }
        return new Config();
    }

    void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(this));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
