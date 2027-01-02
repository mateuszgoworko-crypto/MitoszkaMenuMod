package pl.bedwars;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class BedWars extends JavaPlugin implements Listener {

    private static final Map<String, String> COLORS = new LinkedHashMap<>();
    static {
        String[] pl = {"czerwony:red", "niebieski:blue", "zielony:green", "zolty:yellow", "bialy:white",
                "czarny:black", "rozowy:pink", "szary:gray", "pomaranczowy:orange", "fioletowy:purple",
                "limonkowy:lime", "blekitny:light_blue", "cyjan:cyan", "brazowy:brown",
                "magenta:magenta", "jasnoszary:light_gray"};
        for (String s : pl) {
            String[] a = s.split(":");
            COLORS.put(a[0], a[1]);
            COLORS.put(a[1], a[1]);
        }
    }

    private static class Party {
        UUID leader;
        final Set<UUID> members = new LinkedHashSet<>();
        String map;
    }

    private record Snapshot(ItemStack[] items, Location loc, GameMode mode, double health,
                            int food, int level, float exp) {}

    private static class Game {
        String id;
        boolean running = true;
        final Map<UUID, String> players = new LinkedHashMap<>();
        final Set<UUID> alive = new HashSet<>();
        final Set<String> bedsAlive = new HashSet<>();
        final Map<Block, BlockData> placed = new LinkedHashMap<>();
        final Map<Block, BlockData> bedBlocks = new LinkedHashMap<>();
        final List<BukkitTask> tasks = new ArrayList<>();
    }

    private final Map<UUID, Party> parties = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> invites = new HashMap<>();
    private final Map<UUID, Location[]> selections = new HashMap<>();
    private final Map<UUID, Game> sessions = new HashMap<>();
    private final Map<String, Game> games = new HashMap<>();
    private final Map<UUID, Snapshot> snapshots = new HashMap<>();
    private final Map<UUID, UUID> lastDamager = new HashMap<>();

    @Override
    public void onEnable() {
        saveConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        for (Game g : new ArrayList<>(games.values())) end(g, null);
    }

    // ---------------- komendy ----------------

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Komenda tylko dla gracza.");
            return true;
        }
        switch (cmd.getName()) {
            case "party" -> party(p, args);
            case "pos1" -> select(p, 0);
            case "pos2" -> select(p, 1);
            case "setmapa" -> setMap(p, args);
            case "setbed" -> setBed(p, args);
            case "setteamspawn" -> setSpawn(p, args);
            case "setgenerator" -> setGenerator(p, args);
            case "mapsinfo" -> mapsInfo(p);
        }
        return true;
    }

    private void msg(Player p, String text) {
        p.sendMessage(ChatColor.GOLD + "[BedWars] " + ChatColor.WHITE + text);
    }

    private void select(Player p, int i) {
        Location[] sel = selections.computeIfAbsent(p.getUniqueId(), k -> new Location[2]);
        sel[i] = p.getLocation().getBlock().getLocation();
        msg(p, "Pos" + (i + 1) + " = " + sel[i].getBlockX() + ", " + sel[i].getBlockZ());
    }

    private void setMap(Player p, String[] a) {
        if (a.length < 2 || !a[0].matches("\\d+")) { msg(p, "/setmapa <numer> <nazwa>"); return; }
        Location[] s = selections.get(p.getUniqueId());
        if (s == null || s[0] == null || s[1] == null || !s[0].getWorld().equals(s[1].getWorld())) {
            msg(p, "Najpierw ustaw /pos1 i /pos2 w tym samym swiecie.");
            return;
        }
        if (games.containsKey(a[0])) { msg(p, "Na tej mapie trwa gra."); return; }
        String name = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
        String other = findMap(name);
        if (other != null && !other.equals(a[0])) { msg(p, "Ta nazwa jest juz zajeta."); return; }
        String path = "maps." + a[0] + ".";
        getConfig().set(path + "name", name);
        getConfig().set(path + "pos1", write(s[0]));
        getConfig().set(path + "pos2", write(s[1]));
        saveConfig();
        msg(p, "Zapisano mape " + a[0] + ": " + name);
    }

    private boolean mapExists(Player p, String id) {
        if (!getConfig().contains("maps." + id + ".pos1")) { msg(p, "Nie ma mapy " + id); return false; }
        if (games.containsKey(id)) { msg(p, "Na tej mapie trwa gra."); return false; }
        return true;
    }

    private void setBed(Player p, String[] a) {
        if (a.length != 2) { msg(p, "/setbed <kolor> <numer> (patrz na lozko)"); return; }
        String color = COLORS.get(a[0].toLowerCase());
        if (color == null) { msg(p, "Nieznany kolor."); return; }
        if (!mapExists(p, a[1])) return;
        Block b = p.getTargetBlockExact(5);
        if (b == null || !(b.getBlockData() instanceof Bed bed)) { msg(p, "Patrz na lozko."); return; }
        Block foot = bed.getPart() == Bed.Part.FOOT ? b : b.getRelative(bed.getFacing().getOppositeFace());
        if (!a[1].equals(mapAt(foot))) { msg(p, "Lozko jest poza ta mapa."); return; }
        String path = "maps." + a[1] + ".teams." + color + ".";
        getConfig().set(path + "bed", write(foot.getLocation()));
        getConfig().set(path + "facing", bed.getFacing().name());
        saveConfig();
        msg(p, "Ustawiono lozko " + color);
    }

    private void setSpawn(Player p, String[] a) {
        if (a.length != 2) { msg(p, "/setteamspawn <kolor> <numer>"); return; }
        String color = COLORS.get(a[0].toLowerCase());
        if (color == null) { msg(p, "Nieznany kolor."); return; }
        if (!mapExists(p, a[1])) return;
        if (!a[1].equals(mapAt(p.getLocation().getBlock()))) { msg(p, "Stoisz poza ta mapa."); return; }
        getConfig().set("maps." + a[1] + ".teams." + color + ".spawn", write(p.getLocation()));
        saveConfig();
        msg(p, "Ustawiono spawn " + color);
    }

    private void setGenerator(Player p, String[] a) {
        if (a.length != 4) { msg(p, "/setgenerator <przedmiot> <ilosc> <czas np. 30s / 1m> <numer>"); return; }
        Material m = switch (a[0].toLowerCase()) {
            case "zelazo", "iron" -> Material.IRON_INGOT;
            case "zloto", "gold" -> Material.GOLD_INGOT;
            case "diament", "diamond" -> Material.DIAMOND;
            case "szmaragd", "emerald" -> Material.EMERALD;
            case "welna", "wool" -> Material.WHITE_WOOL;
            default -> Material.matchMaterial(a[0]);
        };
        if (m == null || !m.isItem() || m.isAir()) { msg(p, "Nieznany przedmiot."); return; }
        int amount, seconds;
        try {
            amount = Integer.parseInt(a[1]);
            String t = a[2].toLowerCase();
            int mult = t.endsWith("m") ? 60 : 1;
            seconds = Integer.parseInt(t.replaceAll("[sm]$", "")) * mult;
        } catch (NumberFormatException e) { msg(p, "Zla ilosc albo czas."); return; }
        if (amount < 1 || amount > 64 || seconds < 1 || seconds > 3600) { msg(p, "Ilosc 1-64, czas 1s-60m."); return; }
        if (!mapExists(p, a[3])) return;
        if (!a[3].equals(mapAt(p.getLocation().getBlock()))) { msg(p, "Stoisz poza ta mapa."); return; }
        String path = "maps." + a[3] + ".generators." + UUID.randomUUID() + ".";
        getConfig().set(path + "item", m.name());
        getConfig().set(path + "amount", amount);
        getConfig().set(path + "seconds", seconds);
        getConfig().set(path + "loc", write(p.getLocation()));
        saveConfig();
        msg(p, "Generator: " + amount + "x " + m.name() + " co " + seconds + "s");
    }

    private void mapsInfo(Player p) {
        ConfigurationSection maps = getConfig().getConfigurationSection("maps");
        if (maps == null) { msg(p, "Brak map."); return; }
        for (String id : maps.getKeys(false)) {
            msg(p, "#" + id + " " + maps.getString(id + ".name") + " (druzyny: " + colorsOf(id).size() + ")"
                    + (games.containsKey(id) ? " - trwa gra" : ""));
        }
    }

    // ---------------- party ----------------

    private void party(Player p, String[] a) {
        String sub = a.length == 0 ? "" : a[0].toLowerCase();
        UUID id = p.getUniqueId();
        Party party = parties.get(id);
        if (sessions.containsKey(id) && !sub.equals("leave")) { msg(p, "Jestes w grze."); return; }
        switch (sub) {
            case "invite" -> {
                if (a.length < 2) { msg(p, "/party invite <nick>"); return; }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null || t.equals(p)) { msg(p, "Nie mozna zaprosic tego gracza."); return; }
                if (party != null && !party.leader.equals(id)) { msg(p, "Zaprasza tylko lider."); return; }
                if (parties.containsKey(t.getUniqueId())) { msg(p, "Ten gracz ma juz party."); return; }
                if (party == null) {
                    party = new Party();
                    party.leader = id;
                    party.members.add(id);
                    parties.put(id, party);
                }
                invites.computeIfAbsent(t.getUniqueId(), k -> new HashMap<>()).put(id, System.currentTimeMillis() + 60_000);
                msg(p, "Zaproszono " + t.getName());
                msg(t, p.getName() + " zaprasza cie. Wpisz /party accept " + p.getName() + " (60s)");
            }
            case "accept" -> {
                if (a.length < 2) { msg(p, "/party accept <nick>"); return; }
                if (party != null) { msg(p, "Masz juz party. Najpierw /party leave"); return; }
                Player l = Bukkit.getPlayerExact(a[1]);
                Long until = l == null ? null : invites.getOrDefault(id, Map.of()).get(l.getUniqueId());
                Party lp = l == null ? null : parties.get(l.getUniqueId());
                if (until == null || until < System.currentTimeMillis() || lp == null
                        || !lp.leader.equals(l.getUniqueId())) { msg(p, "Brak waznego zaproszenia."); return; }
                if (sessions.containsKey(l.getUniqueId())) { msg(p, "To party juz gra."); return; }
                lp.members.add(id);
                parties.put(id, lp);
                invites.remove(id);
                broadcast(lp.members, p.getName() + " dolaczyl do party.");
            }
            case "leave" -> {
                if (party == null) { msg(p, "Nie masz party."); return; }
                leaveGame(p);
                leaveParty(id);
                msg(p, "Opusciles party.");
            }
            case "setmapa" -> {
                if (party == null || !party.leader.equals(id)) { msg(p, "Tylko lider party."); return; }
                String map = findMap(String.join(" ", Arrays.copyOfRange(a, 1, a.length)));
                if (map == null) { msg(p, "Nie ma takiej mapy. Zobacz /mapsinfo"); return; }
                party.map = map;
                broadcast(party.members, "Wybrana mapa: " + getConfig().getString("maps." + map + ".name"));
            }
            case "start" -> start(p, party);
            default -> msg(p, "/party invite | accept | setmapa | start | leave");
        }
    }

    private void leaveParty(UUID id) {
        Party party = parties.remove(id);
        invites.remove(id);
        if (party == null) return;
        party.members.remove(id);
        if (party.leader.equals(id)) {
            broadcast(party.members, "Lider wyszedl, party rozwiazane.");
            party.members.forEach(parties::remove);
        }
    }

    private void broadcast(Collection<UUID> ids, String text) {
        for (UUID u : ids) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) msg(p, text);
        }
    }

    // ---------------- gra ----------------

    private List<String> colorsOf(String map) {
        List<String> out = new ArrayList<>();
        ConfigurationSection t = getConfig().getConfigurationSection("maps." + map + ".teams");
        if (t != null) for (String c : t.getKeys(false)) {
            if (t.contains(c + ".bed") && t.contains(c + ".spawn")) out.add(c);
        }
        return out;
    }

    private String findMap(String name) {
        ConfigurationSection maps = getConfig().getConfigurationSection("maps");
        if (maps != null) for (String id : maps.getKeys(false)) {
            if (name.equalsIgnoreCase(maps.getString(id + ".name"))) return id;
        }
        return null;
    }

    private void start(Player p, Party party) {
        if (party == null || !party.leader.equals(p.getUniqueId())) { msg(p, "Tylko lider party."); return; }
        int size = party.members.size();
        if (size < 2) { msg(p, "Potrzeba min. 2 graczy."); return; }
        for (UUID u : party.members) {
            Player m = Bukkit.getPlayer(u);
            if (m == null || m.isDead() || sessions.containsKey(u)) { msg(p, "Ktos z party nie jest gotowy."); return; }
        }
        List<String> options = new ArrayList<>();
        ConfigurationSection maps = getConfig().getConfigurationSection("maps");
        if (maps != null) for (String id : maps.getKeys(false)) {
            if (!games.containsKey(id) && colorsOf(id).size() >= size
                    && (party.map == null || party.map.equals(id))) options.add(id);
        }
        if (options.isEmpty()) { msg(p, "Brak wolnej mapy z " + size + " druzynami."); return; }

        Game g = new Game();
        g.id = options.get(new Random().nextInt(options.size()));
        games.put(g.id, g);
        clearItems(g.id);
        List<String> colors = colorsOf(g.id);
        Collections.shuffle(colors);

        String base = "maps." + g.id + ".";
        for (String color : colors) placeBed(g, color);

        int i = 0;
        for (UUID u : party.members) {
            Player m = Bukkit.getPlayer(u);
            String color = colors.get(i++);
            m.closeInventory();
            m.leaveVehicle();
            snapshots.put(u, new Snapshot(copy(m.getInventory().getContents()), m.getLocation(), m.getGameMode(),
                    m.getHealth(), m.getFoodLevel(), m.getLevel(), m.getExp()));
            sessions.put(u, g);
            g.players.put(u, color);
            g.alive.add(u);
            g.bedsAlive.add(color);
            spawn(m, g);
            msg(m, "Twoj kolor: " + color + ". Mapa: " + getConfig().getString(base + "name"));
        }
        // lozka kolorow bez gracza znikaja
        for (String color : colors) if (!g.bedsAlive.contains(color)) removeBed(g, color);

        ConfigurationSection gens = getConfig().getConfigurationSection(base + "generators");
        if (gens != null) for (String key : gens.getKeys(false)) {
            Material item = Material.valueOf(gens.getString(key + ".item"));
            int amount = gens.getInt(key + ".amount");
            long ticks = gens.getInt(key + ".seconds") * 20L;
            Location loc = read(gens.getString(key + ".loc"));
            g.tasks.add(Bukkit.getScheduler().runTaskTimer(this,
                    () -> loc.getWorld().dropItem(loc, new ItemStack(item, amount)).setVelocity(new org.bukkit.util.Vector()),
                    ticks, ticks));
        }
    }

    private static ItemStack[] copy(ItemStack[] in) {
        ItemStack[] out = new ItemStack[in.length];
        for (int i = 0; i < in.length; i++) out[i] = in[i] == null ? null : in[i].clone();
        return out;
    }

    private Block[] bedParts(String map, String color) {
        String path = "maps." + map + ".teams." + color + ".";
        Block foot = read(getConfig().getString(path + "bed")).getBlock();
        BlockFace face = BlockFace.valueOf(getConfig().getString(path + "facing"));
        return new Block[]{foot, foot.getRelative(face)};
    }

    private void placeBed(Game g, String color) {
        Block[] parts = bedParts(g.id, color);
        BlockFace face = BlockFace.valueOf(getConfig().getString("maps." + g.id + ".teams." + color + ".facing"));
        Material type = Material.valueOf(color.toUpperCase() + "_BED");
        for (int i = 0; i < 2; i++) {
            g.bedBlocks.put(parts[i], parts[i].getBlockData());
            Bed data = (Bed) type.createBlockData();
            data.setPart(i == 0 ? Bed.Part.FOOT : Bed.Part.HEAD);
            data.setFacing(face);
            parts[i].setBlockData(data, false);
        }
    }

    private void removeBed(Game g, String color) {
        for (Block b : bedParts(g.id, color)) b.setType(Material.AIR, false);
    }

    private void spawn(Player p, Game g) {
        String color = g.players.get(p.getUniqueId());
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
        p.setItemOnCursor(null);
        p.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD),
                new ItemStack(Material.valueOf(color.toUpperCase() + "_WOOL"), 16));
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setFireTicks(0);
        p.setFallDistance(0);
        p.setVelocity(new org.bukkit.util.Vector());
        p.teleport(read(getConfig().getString("maps." + g.id + ".teams." + color + ".spawn")));
    }

    private void die(Player p, Game g) {
        UUID id = p.getUniqueId();
        UUID killerId = lastDamager.remove(id);
        Player killer = killerId == null ? null : Bukkit.getPlayer(killerId);
        if (killer != null && g.alive.contains(killerId)) {
            for (ItemStack it : p.getInventory().getContents()) {
                if (it != null && (it.getType() == Material.IRON_INGOT || it.getType() == Material.GOLD_INGOT
                        || it.getType() == Material.DIAMOND || it.getType() == Material.EMERALD)) {
                    killer.getInventory().addItem(it.clone());
                }
            }
        }
        p.getInventory().clear();
        p.setHealth(p.getMaxHealth());
        p.setFireTicks(0);
        p.setGameMode(GameMode.SPECTATOR);
        p.teleport(read(getConfig().getString("maps." + g.id + ".teams." + g.players.get(id) + ".spawn")));
        if (!g.bedsAlive.contains(g.players.get(id))) {
            g.alive.remove(id);
            broadcast(g.players.keySet(), p.getName() + " odpada!");
            checkWin(g);
            return;
        }
        msg(p, "Odrodzisz sie za 5 sekund.");
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (g.running && sessions.get(id) == g && p.isOnline()) spawn(p, g);
        }, 100L);
    }

    private void checkWin(Game g) {
        if (!g.running || g.alive.size() > 1) return;
        String winner = g.alive.isEmpty() ? null : Bukkit.getOfflinePlayer(g.alive.iterator().next()).getName();
        end(g, winner);
    }

    private void end(Game g, String winner) {
        if (!g.running) return;
        g.running = false;
        g.tasks.forEach(BukkitTask::cancel);
        if (winner != null) broadcast(g.players.keySet(), "Wygrywa " + winner + "!");
        for (UUID u : g.players.keySet()) {
            Player p = Bukkit.getPlayer(u);
            if (p != null && sessions.get(u) == g) restore(p);
        }
        g.placed.forEach((b, data) -> b.setBlockData(data, false));
        g.bedBlocks.forEach((b, data) -> b.setBlockData(data, false));
        clearItems(g.id);
        games.remove(g.id);
    }

    private void restore(Player p) {
        UUID id = p.getUniqueId();
        sessions.remove(id);
        lastDamager.remove(id);
        Snapshot s = snapshots.remove(id);
        if (s == null) return;
        p.closeInventory();
        p.setItemOnCursor(null);
        p.getInventory().setContents(s.items());
        p.setGameMode(s.mode());
        p.teleport(s.loc());
        p.setHealth(Math.min(s.health(), p.getMaxHealth()));
        p.setFoodLevel(s.food());
        p.setLevel(s.level());
        p.setExp(s.exp());
        p.setFireTicks(0);
        p.setFallDistance(0);
    }

    private void leaveGame(Player p) {
        Game g = sessions.get(p.getUniqueId());
        if (g == null) return;
        g.alive.remove(p.getUniqueId());
        restore(p);
        checkWin(g);
    }

    private void clearItems(String map) {
        Location a = read(getConfig().getString("maps." + map + ".pos1"));
        for (Item item : a.getWorld().getEntitiesByClass(Item.class)) {
            if (map.equals(mapAt(item.getLocation().getBlock()))) item.remove();
        }
    }

    // ---------------- lokacje ----------------

    private static String write(Location l) {
        return l.getWorld().getName() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch();
    }

    private static Location read(String s) {
        String[] a = s.split(";");
        return new Location(Bukkit.getWorld(a[0]), Double.parseDouble(a[1]), Double.parseDouble(a[2]),
                Double.parseDouble(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5]));
    }

    /** Mapa obejmujaca blok (tylko X i Z, cala wysokosc). */
    private String mapAt(Block b) {
        ConfigurationSection maps = getConfig().getConfigurationSection("maps");
        if (maps == null) return null;
        for (String id : maps.getKeys(false)) {
            String s1 = maps.getString(id + ".pos1"), s2 = maps.getString(id + ".pos2");
            if (s1 == null || s2 == null) continue;
            String[] a = s1.split(";"), c = s2.split(";");
            if (!a[0].equals(b.getWorld().getName())) continue;
            double x1 = Double.parseDouble(a[1]), x2 = Double.parseDouble(c[1]);
            double z1 = Double.parseDouble(a[3]), z2 = Double.parseDouble(c[3]);
            if (b.getX() >= Math.min(x1, x2) && b.getX() <= Math.max(x1, x2)
                    && b.getZ() >= Math.min(z1, z2) && b.getZ() <= Math.max(z1, z2)) return id;
        }
        return null;
    }

    // ---------------- ochrona mapy ----------------

    private boolean admin(Player p) {
        return p.hasPermission("bedwars.admin") && p.getGameMode() == GameMode.CREATIVE;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Block b = e.getBlock();
        Game g = sessions.get(p.getUniqueId());
        String map = mapAt(b);
        if (g == null) {
            if (map != null && (games.containsKey(map) || !admin(p))) e.setCancelled(true);
            return;
        }
        if (!g.id.equals(map)) { e.setCancelled(true); return; }
        if (g.placed.containsKey(b)) return;
        e.setCancelled(true);
        for (String color : new ArrayList<>(g.bedsAlive)) {
            if (!Arrays.asList(bedParts(g.id, color)).contains(b)) continue;
            if (color.equals(g.players.get(p.getUniqueId()))) { msg(p, "To twoje lozko!"); return; }
            g.bedsAlive.remove(color);
            removeBed(g, color);
            broadcast(g.players.keySet(), p.getName() + " zniszczyl lozko " + color + "!");
            // wlasciciel czekajacy na odrodzenie wciaz sie odrodzi
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        Game g = sessions.get(p.getUniqueId());
        List<BlockState> states = e instanceof BlockMultiPlaceEvent m
                ? m.getReplacedBlockStates() : List.of(e.getBlockReplacedState());
        for (BlockState st : states) {
            String map = mapAt(st.getBlock());
            if (g == null) {
                if (map != null && (games.containsKey(map) || !admin(p))) e.setCancelled(true);
            } else if (!g.id.equals(map)) {
                e.setCancelled(true);
            }
        }
        if (g != null && !e.isCancelled()) {
            for (BlockState st : states) g.placed.putIfAbsent(st.getBlock(), st.getBlockData());
        }
    }

    private void protect(List<Block> blocks) {
        blocks.removeIf(b -> {
            String map = mapAt(b);
            if (map == null) return false;
            Game g = games.get(map);
            return g == null || !g.placed.containsKey(b);
        });
    }

    @EventHandler public void onExplode(EntityExplodeEvent e) { protect(e.blockList()); }
    @EventHandler public void onBlockExplode(BlockExplodeEvent e) { protect(e.blockList()); }

    private void cancelInMap(Cancellable e, Block b) {
        if (mapAt(b) != null) e.setCancelled(true);
    }

    @EventHandler public void onBurn(BlockBurnEvent e) { cancelInMap(e, e.getBlock()); }
    @EventHandler public void onSpread(BlockSpreadEvent e) { cancelInMap(e, e.getBlock()); }
    @EventHandler public void onFlow(BlockFromToEvent e) { cancelInMap(e, e.getToBlock()); }
    @EventHandler public void onPush(BlockPistonExtendEvent e) { cancelInMap(e, e.getBlock()); }
    @EventHandler public void onPull(BlockPistonRetractEvent e) { cancelInMap(e, e.getBlock()); }
    @EventHandler public void onEntityChange(EntityChangeBlockEvent e) { cancelInMap(e, e.getBlock()); }

    @EventHandler
    public void onBucket(PlayerBucketEmptyEvent e) {
        if (!admin(e.getPlayer())) cancelInMap(e, e.getBlock());
    }

    @EventHandler
    public void onFill(PlayerBucketFillEvent e) {
        if (!admin(e.getPlayer())) cancelInMap(e, e.getBlock());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && b != null && b.getBlockData() instanceof Bed
                && mapAt(b) != null && !e.getPlayer().isSneaking()) {
            e.setCancelled(true);
        }
    }

    // ---------------- walka i wyjscie ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Game g = sessions.get(p.getUniqueId());
        Player attacker = null;
        if (e instanceof EntityDamageByEntityEvent by) {
            if (by.getDamager() instanceof Player d) attacker = d;
            else if (by.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player d) attacker = d;
        }
        if (attacker != null && sessions.get(attacker.getUniqueId()) != g) { e.setCancelled(true); return; }
        if (g == null) return;
        if (attacker != null) lastDamager.put(p.getUniqueId(), attacker.getUniqueId());
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID || e.getFinalDamage() >= p.getHealth()) {
            e.setCancelled(true);
            if (p.getGameMode() != GameMode.SPECTATOR) die(p, g);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        Game g = sessions.get(p.getUniqueId());
        if (g == null || p.getGameMode() == GameMode.SPECTATOR) return;
        Location spawn = read(getConfig().getString("maps." + g.id + ".teams." + g.players.get(p.getUniqueId()) + ".spawn"));
        if (e.getTo().getY() < spawn.getY() - 30) die(p, g);
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (sessions.containsKey(e.getEntity().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        leaveGame(e.getPlayer());
        leaveParty(e.getPlayer().getUniqueId());
    }
}
