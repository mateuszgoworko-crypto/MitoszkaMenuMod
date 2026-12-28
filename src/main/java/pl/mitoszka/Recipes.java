package pl.mitoszka;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Receptury vanilla czytane z plików gry (serwer ich klientowi nie wysyła). */
public class Recipes {
    /** grid: 9 pól, każde to lista pasujących przedmiotów (pusta = puste pole). */
    record Recipe(ItemStack result, String station, List<List<ItemStack>> grid) { }

    private static final Map<String, JsonObject> tags = new HashMap<>();
    private static List<Recipe> all;

    static List<Recipe> all() {
        if (all != null) return all;
        all = new ArrayList<>();
        VanillaPackResources pack = ServerPacksSource.createVanillaPackSource();
        pack.listResources(PackType.SERVER_DATA, "minecraft", "tags/item", (id, supplier) -> {
            JsonObject json = read(supplier);
            String path = id.getPath();
            if (json != null) tags.put("minecraft:" + path.substring("tags/item/".length(), path.length() - 5), json);
        });
        pack.listResources(PackType.SERVER_DATA, "minecraft", "recipe", (id, supplier) -> {
            JsonObject json = read(supplier);
            if (json == null) return;
            try {
                parse(json);
            } catch (Exception ignored) { }   // nietypowa receptura: pomijamy
        });
        all.sort((a, b) -> a.result().getHoverName().getString().compareTo(b.result().getHoverName().getString()));
        return all;
    }

    private static JsonObject read(IoSupplier<InputStream> supplier) {
        try (Reader reader = new InputStreamReader(supplier.get(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static ItemStack stack(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        return new ItemStack(item);
    }

    private static void expand(String entry, List<ItemStack> out, int depth) {
        if (!entry.startsWith("#")) {
            out.add(stack(entry));
            return;
        }
        JsonObject tag = tags.get(entry.substring(1));
        if (tag == null || depth > 5) return;
        for (JsonElement value : tag.getAsJsonArray("values")) {
            if (value.isJsonPrimitive()) expand(value.getAsString(), out, depth + 1);
        }
    }

    private static List<ItemStack> ingredient(JsonElement element) {
        List<ItemStack> out = new ArrayList<>();
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) expand(e.getAsString(), out, 0);
        } else {
            expand(element.getAsString(), out, 0);
        }
        return out;
    }

    private static void parse(JsonObject json) {
        String type = json.get("type").getAsString().replace("minecraft:", "");
        List<List<ItemStack>> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) grid.add(List.of());
        String station = "Stół rzemieślniczy";
        switch (type) {
            case "crafting_shaped" -> {
                JsonObject key = json.getAsJsonObject("key");
                int row = 0;
                for (JsonElement line : json.getAsJsonArray("pattern")) {
                    String s = line.getAsString();
                    for (int col = 0; col < s.length(); col++) {
                        if (s.charAt(col) != ' ') grid.set(row * 3 + col, ingredient(key.get(String.valueOf(s.charAt(col)))));
                    }
                    row++;
                }
            }
            case "crafting_shapeless" -> {
                int i = 0;
                for (JsonElement e : json.getAsJsonArray("ingredients")) grid.set(i++, ingredient(e));
            }
            case "crafting_transmute" -> {
                grid.set(0, ingredient(json.get("input")));
                grid.set(1, ingredient(json.get("material")));
            }
            case "smelting" -> {
                station = "Piec";
                grid.set(4, ingredient(json.get("ingredient")));
            }
            case "stonecutting" -> {
                station = "Przecinarka do kamienia";
                grid.set(4, ingredient(json.get("ingredient")));
            }
            default -> {
                return;
            }
        }
        JsonObject result = json.getAsJsonObject("result");
        ItemStack out = stack(result.get("id").getAsString());
        if (result.has("count")) out.setCount(result.get("count").getAsInt());
        all.add(new Recipe(out, station, grid));
    }
}
