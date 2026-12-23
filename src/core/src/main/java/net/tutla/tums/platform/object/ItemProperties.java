package net.tutla.tums.platform.object;

import java.util.List;
import java.util.Map;

/// An item, like `event_item` in an `item_use` event or a player's `held_item`. Here are all of its properties:
///
/// <!-- properties -->
///
/// Change one with the [change](https://wiki.tutla.net/tums/scripting/basic/effects) effect, like `change event_player's held_item's amount to 5`. This changes the item where it is: in a hand, an inventory or on the ground. If it is not there anymore the script stops with an error. The `event_item` of `item_pickup` can only be read, as it may have joined other items in the inventory.
///
/// `event_item == ITEM_DIAMOND` is true when the item is a diamond, and printing an item prints its type.
///
/// The properties are read again after an effect or a `wait`, and at least four times a second, as long as that item is where it was.
///
/// ## Enchantments
///
/// There is a property for each enchantment, called `ENCHANTMENT_` and its name in capitals. `change event_item's ENCHANTMENT_SHARPNESS to 5` adds it, `to nothing` takes it away. Levels go up to 255.
///
/// `enchantments` has all of them at once, like `{ENCHANTMENT_SHARPNESS: 5, ENCHANTMENT_LOOTING: 3}`. Use it with text like `"somemod:soulbound"` for ones a mod or datapack added.
///
/// @tums.title Item
/// @tums.summary What a script can read and change about an item
public interface ItemProperties extends HasProperties {
    @Override
    default void properties(Properties all) {
        /// What item it is, like `minecraft:diamond` or `ITEM_DIAMOND`
        all.id("type", this::getType, this::setType);
        /// How many there are, up to `max_amount`. `0` removes the item
        all.whole("amount", this::getAmount, to -> setAmount((int) Properties.between("amount", to, 0, getMaxAmount())));
        /// How many fit in one stack, from 1 to 99. More than 1 only for an item that does not wear
        all.whole("max_amount", this::getMaxAmount, this::changeMaxAmount);
        /// The name an anvil gives, or `nothing`
        all.text("name", this::getCustomName, this::setCustomName);
        /// The lines of text under the name, as a list of at most 256
        all.texts("lore", this::getLore, this::setLore);
        /// How worn it is, up to `max_damage`. `0` is new
        all.whole("damage", this::getDamage, this::changeDamage);
        /// How much `damage` it can take, or `0` if it does not wear. Only for an item that does not stack
        all.whole("max_damage", this::getMaxDamage, this::changeMaxDamage);
        /// Whether it never wears
        all.flag("unbreakable", this::isUnbreakable, this::setUnbreakable);
        /// Whether it shines as if enchanted, or `nothing` to leave that to its enchantments
        /// @tums.value true or false
        all.any("glint", this::getGlint, to -> setGlint(to == null ? null : (Boolean) Properties.flag("glint", to)));
        /// All its enchantments with their levels as a TSON, like `{"minecraft:sharpness": 5}`
        /// @tums.value a TSON
        all.any("enchantments", this::getEnchantments, this::changeEnchantments);
        /// The level of one enchantment, from 0 to 255, like `ENCHANTMENT_SHARPNESS`. `0` or `nothing` takes it away
        /// @tums.value a whole number
        all.family("ENCHANTMENT_", this::getEnchantments, (id, to) -> setEnchantment(id, level(id, to)));
        /// The Minecraft item stack itself, for addons working in Java
        /// @tums.value a Java object
        all.readOnly("javaclass", this::getJavaObject);
    }

    String getType();
    void setType(String id);
    int getAmount();
    void setAmount(int amount);
    int getMaxAmount();
    void setMaxAmount(int amount);
    String getCustomName();
    void setCustomName(String name);
    List<String> getLore();
    void setLore(List<String> lines);
    int getDamage();
    void setDamage(int damage);
    int getMaxDamage();
    void setMaxDamage(int damage);
    Boolean isUnbreakable();
    void setUnbreakable(boolean unbreakable);
    Boolean getGlint();
    void setGlint(Boolean glint);
    /** @return the levels by the enchantment's id, as Doubles */
    Map<String, Object> getEnchantments();
    /** @param level 0 takes it away */
    void setEnchantment(String id, int level);
    Object getJavaObject();

    private static int level(String id, Object value) {
        return value == null ? 0 : (int) Properties.between(id, Properties.whole(id, value), 0, 255);
    }

    private void changeEnchantments(Object value) {
        Map<String, Object> wanted = Properties.tson("enchantments", value);
        wanted.replaceAll(ItemProperties::level); // checked before any is changed
        List.copyOf(getEnchantments().keySet()).forEach(id -> setEnchantment(id, 0));
        wanted.forEach((id, level) -> setEnchantment(TumsObject.fullId(id), (int) level));
    }

    private void changeDamage(int to) {
        if (getMaxDamage() == 0) throw new IllegalArgumentException(this + " does not wear, so it has no damage");
        setDamage((int) Properties.between("damage", to, 0, getMaxDamage()));
    }

    // An item that both wears and stacks is broken: the game cannot save it

    private void changeMaxDamage(int to) {
        if (to < 1) throw new IllegalArgumentException("max_damage has to be at least 1. To have it never wear, change unbreakable to true");
        if (getMaxAmount() > 1) throw new IllegalArgumentException(this + " stacks, so it cannot wear. Change max_amount to 1 first");
        setMaxDamage(to);
    }

    private void changeMaxAmount(int to) {
        Properties.between("max_amount", to, 1, 99);
        if (to > 1 && getMaxDamage() > 0) throw new IllegalArgumentException(this + " wears, so it cannot stack");
        if (getAmount() > to) setAmount(to);
        setMaxAmount(to);
    }
}
