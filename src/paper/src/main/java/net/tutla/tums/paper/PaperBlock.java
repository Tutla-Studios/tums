package net.tutla.tums.paper;

import java.util.function.Consumer;
import java.util.List;
import net.tutla.tums.platform.object.BlockProperties;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.TumsObject;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

import java.util.LinkedHashMap;
import java.util.Map;

/** A block on Spigot/Paper. Only Bukkit API is used, so this works on Spigot too. */
public class PaperBlock extends TumsObject implements BlockProperties {
    public final Block block;
    /** The block as it was last read */
    public BlockData data;

    public PaperBlock(String name, Block block) {
        super(name);
        this.block = block;
        this.data = block.getBlockData();
        refresh();
    }

    @Override
    protected void prepare() {
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) {
            throw new IllegalArgumentException("The block at " + block.getX() + ", " + block.getY() + ", " + block.getZ() + " is not loaded anymore");
        }
        data = block.getBlockData();
    }

    @Override
    protected Consumer<Runnable> game() {
        return TumsPaperActions.game();
    }

    @Override
    protected boolean find() {
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) return false;
        data = block.getBlockData();
        return true;
    }

    private void place(BlockData to) {
        block.setBlockData(to);
        data = block.getBlockData();
    }

    @Override
    public String getType() {
        return data.getMaterial().getKey().toString();
    }

    @Override
    public void setType(String id) {
        place(defaultData(id));
    }

    private static BlockData defaultData(String id) {
        Material type = Material.matchMaterial(id.strip());
        if (type == null || !type.isBlock()) throw new IllegalArgumentException("There is no block called " + id);
        return type.createBlockData();
    }

    /** What a block made with create looks like in the world */
    static BlockData dataOf(Blueprint blueprint) {
        return with(defaultData(blueprint.id()), BlockProperties.settings(blueprint.changed("state", null)));
    }

    // Bukkit has a class for each kind of block, but writes them all like minecraft:oak_door[facing=north,open=false]
    @Override
    public Map<String, String> getState() {
        return settingsOf(data);
    }

    private static Map<String, String> settingsOf(BlockData data) {
        Map<String, String> all = new LinkedHashMap<>();
        String text = data.getAsString();
        int start = text.indexOf('[');
        if (start < 0) return all;
        for (String setting : text.substring(start + 1, text.length() - 1).split(",")) {
            String[] parts = setting.split("=", 2);
            all.put(parts[0], parts[1]);
        }
        return all;
    }

    @Override
    public void setState(Map<String, String> changes) {
        place(with(data, changes));
    }

    private static BlockData with(BlockData data, Map<String, String> changes) {
        String type = data.getMaterial().getKey().toString();
        Map<String, String> all = settingsOf(data);
        changes.forEach((name, value) -> {
            if (!all.containsKey(name)) throw new IllegalArgumentException(type + " has no state called " + name);
            try {
                Bukkit.createBlockData(type + "[" + name + "=" + value + "]");
            } catch (IllegalArgumentException e) {
                List<String> values = ServerInternals.values(data, name);
                throw new IllegalArgumentException(name + " cannot be " + value + (values.isEmpty() ? "" : ", only " + String.join(", ", values)));
            }
            all.put(name, value);
        });
        if (all.isEmpty()) return data;
        StringBuilder text = new StringBuilder();
        all.forEach((name, value) -> text.append(text.isEmpty() ? "" : ",").append(name).append('=').append(value));
        return Bukkit.createBlockData(type + "[" + text + "]");
    }

    @Override
    public int getX() {
        return block.getX();
    }

    @Override
    public int getY() {
        return block.getY();
    }

    @Override
    public int getZ() {
        return block.getZ();
    }

    @Override
    public String getWorld() {
        return block.getWorld().getKey().toString();
    }

    @Override
    public String getBiome() {
        return block.getBiome().getKey().toString();
    }

    @Override
    public int getLight() {
        return block.getLightLevel();
    }

    @Override
    public int getPower() {
        return block.getBlockPower();
    }

    @Override
    public Object getJavaObject() {
        return block;
    }
}
