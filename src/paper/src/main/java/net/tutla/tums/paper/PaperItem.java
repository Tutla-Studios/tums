package net.tutla.tums.paper;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.ItemProperties;
import net.tutla.tums.platform.object.TumsObject;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** An item on Spigot/Paper. Only Bukkit API is used, so this works on Spigot too. */
@SuppressWarnings("deprecation") // Paper deprecates the text methods Spigot has for ones only it has
public class PaperItem extends TumsObject implements ItemProperties {
    private static final int MAX_LORE = 256;

    /** Where an item is, so it can be changed there. Both run on the server's thread */
    public interface Slot {
        ItemStack get();

        void set(ItemStack stack);
    }

    /** A copy of the item as it was last read */
    public ItemStack stack;
    private final Slot slot;

    /** @param slot where the item is, or null if it cannot be changed */
    public PaperItem(String name, ItemStack stack, Slot slot) {
        super(name);
        this.stack = stack.clone();
        this.slot = slot;
        refresh();
    }

    static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getType().isAir() || stack.getAmount() <= 0;
    }

    @Override
    protected void prepare() {
        if (slot == null) throw new IllegalArgumentException("This " + getType() + " can only be read, not changed");
        ItemStack now = slot.get();
        if (isEmpty(now) || now.getType() != stack.getType()) {
            throw new IllegalArgumentException("The " + getType() + " is not there anymore");
        }
        stack = now.clone();
    }

    @Override
    protected Consumer<Runnable> game() {
        return slot == null ? null : TumsPaperActions.game();
    }

    @Override
    protected boolean find() {
        ItemStack now = slot.get();
        if (isEmpty(now) || now.getType() != stack.getType()) return false;
        stack = now.clone();
        return true;
    }

    private void edit(Consumer<ItemStack> change) {
        ItemStack next = stack.clone();
        change.accept(next);
        slot.set(next);
        stack = next.clone();
    }

    private void meta(Consumer<ItemMeta> change) {
        edit(next -> {
            ItemMeta meta = next.getItemMeta();
            change.accept(meta);
            next.setItemMeta(meta);
        });
    }

    /** @param item another item, one made with create, the id of one, or null for none. Null if there is none */
    static ItemStack stackOf(Object item) {
        if (item instanceof Blueprint blueprint) return stackOf(blueprint);
        if (item == null) return null;
        if (item instanceof PaperItem other) return other.stack.clone();
        if (item instanceof String id) return typeOf(id).isAir() ? null : new ItemStack(typeOf(id));
        throw new IllegalArgumentException("This needs an item or the name of one, not " + item);
    }

    // a block is given as its item, which has no state
    private static ItemStack stackOf(Blueprint blueprint) {
        if (blueprint.kind == Blueprint.Kind.ENTITY) throw new IllegalArgumentException("This needs an item, and " + blueprint.name + " is an entity");
        ItemStack[] made = {stackOf(blueprint.id())};
        if (blueprint.kind == Blueprint.Kind.ITEM && made[0] != null) {
            blueprint.applyTo(new PaperItem("item", made[0], new Slot() {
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

    private static Material typeOf(String id) {
        Material type = Material.matchMaterial(id.strip());
        if (type == null || !type.isItem()) throw new IllegalArgumentException("There is no item called " + id);
        return type;
    }

    @Override
    public String getType() {
        return stack.getType().getKey().toString();
    }

    @Override
    public void setType(String id) {
        Material type = typeOf(id);
        edit(next -> {
            if (type.isAir()) {
                next.setAmount(0);
                return;
            }
            next.setType(type);
            next.setAmount(Math.min(next.getAmount(), next.getMaxStackSize()));
        });
    }

    @Override
    public int getAmount() {
        return stack.getAmount();
    }

    @Override
    public void setAmount(int amount) {
        edit(next -> next.setAmount(amount));
    }

    @Override
    public int getMaxAmount() {
        return stack.getMaxStackSize();
    }

    @Override
    public void setMaxAmount(int amount) {
        meta(meta -> meta.setMaxStackSize(amount));
    }

    @Override
    public String getCustomName() {
        ItemMeta meta = stack.getItemMeta();
        return meta != null && meta.hasDisplayName() ? meta.getDisplayName() : null;
    }

    @Override
    public void setCustomName(String name) {
        meta(meta -> {
            if (name != null && (name.isEmpty() || name.indexOf('\n') >= 0)) {
                try {
                    meta.displayName(ServerInternals.text(name));
                    return;
                } catch (LinkageError e) {
                    // Spigot
                }
            }
            meta.setDisplayName(name);
        });
    }

    @Override
    public List<String> getLore() {
        ItemMeta meta = stack.getItemMeta();
        return meta != null && meta.hasLore() ? meta.getLore() : List.of();
    }

    @Override
    public void setLore(List<String> lines) {
        if (lines.size() > MAX_LORE) throw new IllegalArgumentException("lore can have at most " + MAX_LORE + " lines");
        meta(meta -> meta.setLore(lines.isEmpty() ? null : lines));
    }

    @Override
    public int getDamage() {
        return stack.getItemMeta() instanceof Damageable damageable ? damageable.getDamage() : 0;
    }

    @Override
    public void setDamage(int damage) {
        meta(meta -> ((Damageable) meta).setDamage(damage));
    }

    @Override
    public int getMaxDamage() {
        return stack.getItemMeta() instanceof Damageable damageable && damageable.hasMaxDamage()
                ? damageable.getMaxDamage()
                : stack.getType().getMaxDurability();
    }

    @Override
    public void setMaxDamage(int damage) {
        int now = Math.min(getDamage(), damage);
        meta(meta -> {
            ((Damageable) meta).setMaxDamage(damage);
            ((Damageable) meta).setDamage(now);
        });
    }

    @Override
    public Boolean isUnbreakable() {
        return stack.getItemMeta() != null && stack.getItemMeta().isUnbreakable();
    }

    @Override
    public void setUnbreakable(boolean unbreakable) {
        meta(meta -> meta.setUnbreakable(unbreakable));
    }

    @Override
    public Boolean getGlint() {
        ItemMeta meta = stack.getItemMeta();
        return meta != null && meta.hasEnchantmentGlintOverride() ? meta.getEnchantmentGlintOverride() : null;
    }

    @Override
    public void setGlint(Boolean glint) {
        meta(meta -> meta.setEnchantmentGlintOverride(glint));
    }

    // an enchanted book keeps them elsewhere

    @Override
    public Map<String, Object> getEnchantments() {
        Map<String, Object> all = new LinkedHashMap<>();
        Map<Enchantment, Integer> levels = stack.getItemMeta() instanceof EnchantmentStorageMeta book
                ? book.getStoredEnchants()
                : stack.getEnchantments();
        levels.forEach((enchantment, level) -> all.put(enchantment.getKey().toString(), (double) level));
        return all;
    }

    @Override
    public void setEnchantment(String id, int level) {
        Enchantment enchantment = PaperEntity.find(Registry.ENCHANTMENT, id);
        if (enchantment == null) throw new IllegalArgumentException("There is no enchantment called " + id);
        meta(meta -> {
            if (meta instanceof EnchantmentStorageMeta book) {
                if (level == 0) book.removeStoredEnchant(enchantment); else book.addStoredEnchant(enchantment, level, true);
            } else {
                if (level == 0) meta.removeEnchant(enchantment); else meta.addEnchant(enchantment, level, true);
            }
        });
    }

    @Override
    public Object getJavaObject() {
        return stack;
    }
}
