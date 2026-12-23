package net.tutla.tums.tums.objects;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.tutla.tums.common.TumsCommon;
import net.tutla.tums.common.TumsServerActions;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.ItemProperties;
import net.tutla.tums.platform.object.TumsObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The Tums variation of the Minecraft ItemStack, for Fabric and NeoForge: what the two have in common. Each has its
 * own class on top of it. The properties themselves are listed in {@link ItemProperties}, which Paper shares.
 */
public abstract class TumsItem extends TumsObject implements ItemProperties {
    /** Where an item is, so it can be changed there. Both run on the server's thread */
    public interface Slot {
        ItemStack get();

        void set(ItemStack stack);

        /** What is there now, only to read it. Empty if it is gone */
        default ItemStack look() {
            return get();
        }

        /** What runs something on the thread for {@link #look} */
        default Consumer<Runnable> game() {
            return TumsServerActions.current()::run;
        }
    }

    /** A copy of the item as it was last read */
    public ItemStack stack;
    private final Slot slot;

    protected TumsItem(String name, ItemStack stack, Slot slot) {
        super(name);
        this.stack = stack.copy();
        this.slot = slot;
        refresh();
    }

    @Override
    protected void prepare() {
        if (slot == null) throw new IllegalArgumentException("This " + getType() + " can only be read, not changed");
        ItemStack now = slot.get();
        if (now.isEmpty() || now.getItem() != stack.getItem()) {
            throw new IllegalArgumentException("The " + getType() + " is not there anymore");
        }
        stack = now.copy();
    }

    @Override
    protected Consumer<Runnable> game() {
        return slot == null ? null : slot.game();
    }

    @Override
    protected boolean find() {
        ItemStack now = slot.look();
        if (now.isEmpty() || now.getItem() != stack.getItem()) return false;
        stack = now.copy();
        return true;
    }

    /** Changes a copy and puts that in the slot, so the game notices */
    protected void edit(Consumer<ItemStack> change) {
        ItemStack next = stack.copy();
        change.accept(next);
        place(next);
    }

    private void place(ItemStack next) {
        slot.set(next);
        stack = next.copy();
    }

    /** @param item another item, one made with create, the id of one, or null for none. Only on the server's thread */
    public static ItemStack stackOf(Object item) {
        if (item instanceof Blueprint blueprint) return stackOf(blueprint);
        if (item == null) return ItemStack.EMPTY;
        if (item instanceof TumsItem other) return other.stack.copy();
        if (item instanceof String id) return itemOf(id) == Items.AIR ? ItemStack.EMPTY : new ItemStack(itemOf(id));
        throw new IllegalArgumentException("This needs an item or the name of one, not " + item);
    }

    // a block is given as its item, which has no state
    private static ItemStack stackOf(Blueprint blueprint) {
        if (blueprint.kind == Blueprint.Kind.ENTITY) throw new IllegalArgumentException("This needs an item, and " + blueprint.name + " is an entity");
        ItemStack[] made = {stackOf(blueprint.id())};
        if (blueprint.kind == Blueprint.Kind.ITEM && !made[0].isEmpty()) {
            blueprint.applyTo(TumsCommon.objects().item("item", made[0], new Slot() {
                @Override
                public ItemStack get() {
                    return made[0];
                }

                @Override
                public void set(ItemStack stack) {
                    made[0] = stack;
                }
            }));
        }
        return made[0];
    }

    private static Item itemOf(String id) {
        Identifier name = Identifier.tryParse(fullId(id));
        Item item = name == null ? null : BuiltInRegistries.ITEM.getOptional(name).orElse(null);
        if (item == null) throw new IllegalArgumentException("There is no item called " + id);
        return item;
    }

    private <T> void component(DataComponentType<T> type, T value) {
        edit(next -> {
            if (value == null) next.remove(type); else next.set(type, value);
        });
    }

    @Override
    public String getType() {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    @Override
    public void setType(String id) {
        ItemStack next = stack.transmuteCopy(itemOf(id), stack.getCount());
        next.setCount(Math.min(next.getCount(), next.getMaxStackSize()));
        place(next);
    }

    @Override
    public int getAmount() {
        return stack.getCount();
    }

    @Override
    public void setAmount(int amount) {
        edit(next -> next.setCount(amount));
    }

    @Override
    public int getMaxAmount() {
        return stack.getMaxStackSize();
    }

    @Override
    public void setMaxAmount(int amount) {
        component(DataComponents.MAX_STACK_SIZE, amount);
    }

    @Override
    public String getCustomName() {
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        return name == null ? null : name.getString();
    }

    @Override
    public void setCustomName(String name) {
        component(DataComponents.CUSTOM_NAME, name == null ? null : Component.literal(name));
    }

    @Override
    public List<String> getLore() {
        return stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream().map(Component::getString).toList();
    }

    @Override
    public void setLore(List<String> lines) {
        if (lines.size() > ItemLore.MAX_LINES) {
            throw new IllegalArgumentException("lore can have at most " + ItemLore.MAX_LINES + " lines");
        }
        component(DataComponents.LORE, lines.isEmpty() ? null
                : new ItemLore(lines.stream().map(line -> (Component) Component.literal(line)).toList()));
    }

    @Override
    public int getDamage() {
        return stack.getDamageValue();
    }

    @Override
    public void setDamage(int damage) {
        edit(next -> next.setDamageValue(damage));
    }

    @Override
    public int getMaxDamage() {
        return stack.getMaxDamage();
    }

    @Override
    public void setMaxDamage(int damage) {
        edit(next -> {
            next.set(DataComponents.MAX_DAMAGE, damage);
            next.set(DataComponents.DAMAGE, Math.min(next.getDamageValue(), damage));
        });
    }

    @Override
    public Boolean isUnbreakable() {
        return stack.has(DataComponents.UNBREAKABLE);
    }

    @Override
    public void setUnbreakable(boolean unbreakable) {
        component(DataComponents.UNBREAKABLE, unbreakable ? Unit.INSTANCE : null);
    }

    @Override
    public Boolean getGlint() {
        return stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    @Override
    public void setGlint(Boolean glint) {
        component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint);
    }

    @Override
    public Map<String, Object> getEnchantments() {
        Map<String, Object> all = new LinkedHashMap<>();
        // an enchanted book keeps them elsewhere, which this knows
        EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().forEach(entry ->
                all.put(TumsEntity.id(entry.getKey()), (double) entry.getIntValue()));
        return all;
    }

    @Override
    public void setEnchantment(String id, int level) {
        Identifier name = Identifier.tryParse(id);
        Holder<Enchantment> enchantment = name == null ? null : TumsServerActions.current().server().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).get(name).orElse(null);
        if (enchantment == null) throw new IllegalArgumentException("There is no enchantment called " + id);
        edit(next -> EnchantmentHelper.updateEnchantments(next, all -> all.set(enchantment, level)));
    }

    @Override
    public Object getJavaObject() {
        return stack;
    }
}
