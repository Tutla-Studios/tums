package net.tutla.tums.tums.objects;

import java.util.function.Consumer;
import net.tutla.tums.common.TumsServerActions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.tutla.tums.platform.object.BlockProperties;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.TumsObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Tums variation of a Minecraft block in a world, for Fabric and NeoForge: what the two have in common. Each has
 * its own class on top of it. The properties themselves are listed in {@link BlockProperties}, which Paper shares.
 */
public abstract class TumsBlock extends TumsObject implements BlockProperties {
    public final Level level;
    public final BlockPos pos;
    /** The block as it was last read */
    public BlockState state;

    protected TumsBlock(String name, Level level, BlockPos pos, BlockState state) {
        super(name);
        this.level = level;
        this.pos = pos.immutable();
        this.state = state;
        refresh();
    }

    @Override
    protected void prepare() {
        if (!(level instanceof ServerLevel) || !level.isLoaded(pos)) {
            throw new IllegalArgumentException("The block at " + pos.toShortString() + " is not loaded anymore");
        }
        state = level.getBlockState(pos);
    }

    @Override
    protected Consumer<Runnable> game() {
        return level instanceof ServerLevel ? TumsServerActions.current()::run : null;
    }

    @Override
    protected boolean find() {
        if (!level.isLoaded(pos)) return false;
        state = level.getBlockState(pos);
        return true;
    }

    /** Puts a block there */
    protected void place(BlockState to) {
        level.setBlockAndUpdate(pos, to);
        state = level.getBlockState(pos);
    }

    @Override
    public String getType() {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    @Override
    public void setType(String id) {
        place(defaultState(id));
    }

    private static BlockState defaultState(String id) {
        Identifier name = Identifier.tryParse(id);
        Block block = name == null ? null : BuiltInRegistries.BLOCK.getOptional(name).orElse(null);
        if (block == null) throw new IllegalArgumentException("There is no block called " + id);
        return block.defaultBlockState();
    }

    /** What a block made with create looks like in the world */
    public static BlockState stateOf(Blueprint blueprint) {
        return with(defaultState(blueprint.id()), BlockProperties.settings(blueprint.changed("state", null)));
    }

    @Override
    public Map<String, String> getState() {
        Map<String, String> all = new LinkedHashMap<>();
        for (Property<?> property : state.getProperties()) all.put(property.getName(), valueOf(state, property));
        return all;
    }

    private static <T extends Comparable<T>> String valueOf(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    @Override
    public void setState(Map<String, String> changes) {
        place(with(state, changes));
    }

    private static BlockState with(BlockState state, Map<String, String> changes) {
        BlockState next = state;
        for (Map.Entry<String, String> change : changes.entrySet()) {
            Property<?> property = state.getProperties().stream()
                    .filter(it -> it.getName().equals(change.getKey())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(BuiltInRegistries.BLOCK.getKey(state.getBlock()) + " has no state called " + change.getKey()));
            next = with(next, property, change.getValue());
        }
        return next;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        T to = property.getValue(value).orElseThrow(() -> new IllegalArgumentException(property.getName() + " cannot be "
                + value + ", only " + String.join(", ", property.getPossibleValues().stream().map(property::getName).toList())));
        return state.setValue(property, to);
    }

    @Override
    public int getX() {
        return pos.getX();
    }

    @Override
    public int getY() {
        return pos.getY();
    }

    @Override
    public int getZ() {
        return pos.getZ();
    }

    @Override
    public String getWorld() {
        return level.dimension().identifier().toString();
    }

    @Override
    public String getBiome() {
        return TumsEntity.id(level.getBiome(pos));
    }

    @Override
    public int getLight() {
        return level.getMaxLocalRawBrightness(pos);
    }

    @Override
    public int getPower() {
        return level.getBestNeighborSignal(pos);
    }

    @Override
    public Object getJavaObject() {
        return state;
    }
}
