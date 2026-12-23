package net.tutla.tums.common;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.util.Collections;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.tutla.tums.Tums;
import net.tutla.tums.platform.CustomContent;
import net.tutla.tums.platform.object.Blueprint;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * The items, blocks and entities scripts add with {@code create custom}, on Fabric and NeoForge. Each loader calls
 * the register methods when it takes new things: blocks, then items, and entities last.
 */
public final class TumsCustomContent implements CustomContent {
    private static final String DEFAULT_ITEM = "minecraft:paper";
    private static final String DEFAULT_BLOCK = "minecraft:stone";

    /**
     * @param base   the id of what it is made from, which is there
     * @param shaped whether the script gives it a model
     */
    record Custom(Blueprint.Kind kind, String name, Identifier base, boolean shaped) {
        Identifier id() {
            return Identifier.fromNamespaceAndPath(NAMESPACE, name);
        }
    }

    private static final int WAIT_SECONDS = 60;
    /** These are drawn in a way that cannot be copied */
    private static final Set<String> PEOPLE = Set.of("minecraft:player", "minecraft:mannequin");

    private final CountDownLatch ready = new CountDownLatch(1);
    private final Map<String, Custom> all = Collections.synchronizedMap(new LinkedHashMap<>());
    private final Map<String, String> problems = new ConcurrentHashMap<>();
    /** The ones that are there, but do not look as the script says. They stay, as a world may have them in it */
    private final Map<String, String> lookProblems = new ConcurrentHashMap<>();
    private final Map<String, Block> blocks = new LinkedHashMap<>();
    private final Map<EntityType<? extends LivingEntity>, EntityType<?>> entities = new LinkedHashMap<>();
    /** How they look, only known on a client */
    private final TumsPack pack;

    /** @param pack where to put how they look, or null on a server */
    TumsCustomContent(TumsPack pack) {
        this.pack = pack;
        for (Declaration declaration : CustomContent.find(Tums.getScriptsDir(), Tums.getTusan())) {
            String key = key(declaration.kind(), declaration.name());
            if (all.containsKey(key)) continue; // several scripts can use the same one, the first says what it is made from
            Identifier base = base(declaration);
            String problem = problem(declaration, base);
            if (problem != null) {
                problems.put(key, problem);
                continue;
            }
            Custom custom = new Custom(declaration.kind(), declaration.name(), base, declaration.model() != null);
            problems.remove(key);
            all.put(key, custom);
            if (pack != null) {
                String wrong = pack.add(custom, declaration.texture(), declaration.model());
                if (wrong != null) lookProblems.put(key, wrong);
            }
        }
        String unwritten = pack == null ? null : pack.write();
        if (unwritten != null) all.keySet().forEach(key -> lookProblems.put(key, unwritten));
    }

    private static String key(Blueprint.Kind kind, String name) {
        return kind + ":" + name;
    }

    private static Identifier base(Declaration declaration) {
        String base = declaration.base();
        if (base == null && declaration.kind() == Blueprint.Kind.ITEM) base = DEFAULT_ITEM;
        if (base == null && declaration.kind() == Blueprint.Kind.BLOCK) base = DEFAULT_BLOCK;
        return base == null ? null : Identifier.tryParse(base);
    }

    private String problem(Declaration declaration, Identifier base) {
        String name = declaration.name();
        if (declaration.base() == null && declaration.kind() == Blueprint.Kind.ENTITY) {
            return "A custom entity needs something to be made from, like create custom entity \"" + name + "\" from ENTITY_ZOMBIE";
        }
        // a block has an item of the same name
        Blueprint.Kind other = declaration.kind() == Blueprint.Kind.ITEM ? Blueprint.Kind.BLOCK : Blueprint.Kind.ITEM;
        if (declaration.kind() != Blueprint.Kind.ENTITY && all.containsKey(key(other, name))) {
            return "There is already a custom " + other.name().toLowerCase() + " called " + name;
        }
        boolean there = base != null && switch (declaration.kind()) {
            case ITEM -> BuiltInRegistries.ITEM.containsKey(base);
            case BLOCK -> BuiltInRegistries.BLOCK.containsKey(base);
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE.containsKey(base);
        };
        if (there && declaration.kind() == Blueprint.Kind.ENTITY && PEOPLE.contains(base.toString())) {
            return "No custom entity can be made from " + base + ", only from a mob";
        }
        return there ? null : declaration.base() + " is not " + declaration.kind().text + " of Minecraft's own, so nothing can be made from it";
    }

    @Override
    public String problem(Blueprint.Kind kind, String name) {
        String key = key(kind, name);
        if (all.containsKey(key)) {
            boolean done = false;
            try {
                done = ready.await(WAIT_SECONDS, TimeUnit.SECONDS); // scripts already run while NeoForge is still registering
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (!done || broken) return "The game could not add the custom " + kind.name().toLowerCase() + " " + name;
        }
        if (all.containsKey(key)) return lookProblems.get(key);
        return problems.getOrDefault(key, "The game does not have the custom " + kind.name().toLowerCase() + " " + name
                + " yet, restart it to add it");
    }

    private List<Custom> of(Blueprint.Kind kind) {
        synchronized (all) {
            return all.values().stream().filter(custom -> custom.kind == kind).toList();
        }
    }

    private volatile boolean broken = false;

    // when something goes wrong here the scripts have to know, or they would wait for it
    private void registering(Runnable register) {
        try {
            register.run();
        } catch (RuntimeException | Error e) {
            broken = true;
            ready.countDown();
            throw e;
        }
    }

    // ---------------------------------------------------------------- registering

    public void registerBlocks(BiConsumer<Identifier, Block> register) {
        registering(() -> addBlocks(register));
    }

    private void addBlocks(BiConsumer<Identifier, Block> register) {
        for (Custom custom : of(Blueprint.Kind.BLOCK)) {
            Block base = BuiltInRegistries.BLOCK.getValue(custom.base);
            BlockState state = base.defaultBlockState();
            // Not a full copy: some of that asks for settings the other block has and this one does not
            int light = state.getLightEmission();
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, custom.id()))
                    .mapColor(base.defaultMapColor())
                    .strength(base.defaultDestroyTime(), base.getExplosionResistance())
                    .friction(base.getFriction())
                    .lightLevel(it -> light);
            // the sides of its neighbours can be seen past one that does not fill the whole block, like a fence or one
            // with a model
            if (custom.shaped || !state.isSolidRender()) properties.noOcclusion();
            Private.copy(BlockBehaviour.Properties.class, "blockSoundSet", base.properties(), properties);
            Block block = new CustomBlock(properties, state);
            blocks.put(custom.name, block);
            register.accept(custom.id(), block);
        }
    }

    public void registerItems(BiConsumer<Identifier, Item> register) {
        registering(() -> addItems(register));
    }

    private void addItems(BiConsumer<Identifier, Item> register) {
        blocks.forEach((name, block) -> {
            Identifier id = Identifier.fromNamespaceAndPath(NAMESPACE, name);
            register.accept(id, new BlockItem(block, new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        });
        for (Custom custom : of(Blueprint.Kind.ITEM)) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, custom.id());
            Item item = new Item(new Item.Properties().setId(key));
            copyComponents(ResourceKey.create(Registries.ITEM, custom.base), key, item.getDescriptionId(),
                    pack != null && pack.hasItemLook(custom.name) ? custom.id() : null);
            register.accept(custom.id(), item);
        }
    }

    // What an item does is mostly in its components, which the game only works out once a world loads. This goes
    // after the item's own, so it replaces them
    private static void copyComponents(ResourceKey<Item> from, ResourceKey<Item> to, String name, Identifier model) {
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(to, (components, context, key) -> {
            for (DataComponentInitializers.Initializer<Item> initializer : Private.initializers(from)) {
                initializer.run(components, context, from);
            }
            components.set(DataComponents.ITEM_NAME, Component.translatable(name));
            if (model != null) components.set(DataComponents.ITEM_MODEL, model); // or it looks like the other
        });
    }

    public void registerEntities(BiConsumer<Identifier, EntityType<?>> register) {
        registering(() -> addEntities(register));
    }

    private void addEntities(BiConsumer<Identifier, EntityType<?>> register) {
        for (Custom custom : of(Blueprint.Kind.ENTITY)) {
            EntityType<?> base = BuiltInRegistries.ENTITY_TYPE.getValue(custom.base);
            // only asked now, as NeoForge does not have every attribute any earlier
            if (!DefaultAttributes.hasSupplier(base)) {
                String key = key(custom.kind, custom.name);
                all.remove(key);
                problems.put(key, custom.base + " is not a living thing, so no custom entity can be made from it");
                continue;
            }
            EntityType<? extends LivingEntity> type = copyEntity(base, custom.id());
            entities.put(type, base);
            register.accept(custom.id(), type);
        }
        ready.countDown();
    }

    @SuppressWarnings("unchecked")
    private static <T extends LivingEntity> EntityType<T> copyEntity(EntityType<?> base, Identifier id) {
        EntityType.EntityFactory<T> factory = (EntityType.EntityFactory<T>) Private.get(EntityType.class, "factory", base);
        EntityType.Builder<T> builder = EntityType.Builder.of(factory, base.getCategory())
                .clientTrackingRange(base.clientTrackingRange())
                .updateInterval(base.updateInterval());
        if (base.fireImmune()) builder.fireImmune();
        if (!base.isAllowedInPeaceful()) builder.notInPeaceful();
        if (base.canSpawnFarFromPlayer()) builder.canSpawnFarFromPlayer();
        EntityType<T> type = builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id));
        Private.copy(EntityType.class, "dimensions", base, type); // with where riders sit and names float
        Private.copy(EntityType.class, "spawnDimensionsScale", base, type);
        Private.copy(EntityType.class, "immuneTo", base, type);
        Private.copy(EntityType.class, "lootTable", base, type);
        return type;
    }

    @SuppressWarnings("unchecked")
    public void registerAttributes(BiConsumer<EntityType<? extends LivingEntity>, AttributeSupplier> register) {
        entities.forEach((type, base) ->
                register.accept(type, DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) base)));
    }

    /** The custom entities, with the ones they are made from */
    Map<Identifier, Identifier> entities() {
        Map<Identifier, Identifier> ids = new LinkedHashMap<>();
        of(Blueprint.Kind.ENTITY).forEach(custom -> ids.put(custom.id(), custom.base));
        return ids;
    }

    /** Drops itself, without needing a loot table from a datapack */
    private static final class CustomBlock extends Block {
        private final BlockState madeFrom;

        CustomBlock(Properties properties, BlockState madeFrom) {
            super(properties);
            this.madeFrom = madeFrom;
        }

        // which tools are good for a block comes from datapacks, which know the other one
        @Override
        protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return madeFrom.getDestroyProgress(player, level, pos);
        }

        @Override
        protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
            return List.of(new ItemStack(this));
        }
    }

    /** What Minecraft keeps to itself. Its names are not scrambled anymore, so they are the same on every loader */
    private static final class Private {
        static Object get(Class<?> in, String field, Object from) {
            try {
                return field(in, field).get(from);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("This version of Minecraft is not supported", e);
            }
        }

        static void copy(Class<?> in, String field, Object from, Object to) {
            try {
                field(in, field).set(to, field(in, field).get(from));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("This version of Minecraft is not supported", e);
            }
        }

        private static Field field(Class<?> in, String name) throws NoSuchFieldException {
            Field field = in.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }

        @SuppressWarnings("unchecked")
        static List<DataComponentInitializers.Initializer<Item>> initializers(ResourceKey<Item> item) {
            List<DataComponentInitializers.Initializer<Item>> found = new ArrayList<>();
            try {
                for (Object entry : (List<?>) get(DataComponentInitializers.class, "initializers", BuiltInRegistries.DATA_COMPONENT_INITIALIZERS)) {
                    Method key = entry.getClass().getDeclaredMethod("key");
                    Method initializer = entry.getClass().getDeclaredMethod("initializer");
                    key.setAccessible(true);
                    initializer.setAccessible(true);
                    if (key.invoke(entry).equals(item)) found.add((DataComponentInitializers.Initializer<Item>) initializer.invoke(entry));
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("This version of Minecraft is not supported", e);
            }
            return found;
        }
    }
}
