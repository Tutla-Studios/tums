package net.tutla.tums.paper;

import java.util.function.Consumer;
import net.tutla.tums.platform.object.EntityProperties;
import net.tutla.tums.platform.object.TumsObject;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** An entity on Spigot/Paper. Only Bukkit API is used, so this works on Spigot too. */
@SuppressWarnings("deprecation") // Paper deprecates the text methods Spigot has for ones only it has
public class PaperEntity extends TumsObject implements EntityProperties {
    public Entity main;

    public PaperEntity(String name, Entity entity) {
        super(name);
        main = entity;
        refresh();
    }

    /** The right kind for this entity: a {@link PaperPlayer} for a player */
    public static PaperEntity of(String name, Entity entity) {
        return entity instanceof Player player ? new PaperPlayer(name, player) : new PaperEntity(name, entity);
    }

    /** A player who left and came back, or an entity whose chunk was loaded again, is another object */
    @Override
    protected void prepare() {
        main = TumsPaperActions.entity(main);
    }

    @Override
    protected Consumer<Runnable> game() {
        return TumsPaperActions.game();
    }

    @Override
    protected boolean find() {
        prepare();
        return true;
    }

    @Override
    public String toString() {
        return getName();
    }

    /** The entity as a living one, for what only those have */
    protected LivingEntity living() {
        if (main instanceof LivingEntity living) return living;
        throw new IllegalArgumentException(getName() + " is not a living thing, so it does not have this");
    }

    // ---------------------------------------------------------------- name and kind

    @Override
    public String getName() {
        return main.getName();
    }

    @Override
    public String getNametag() {
        return main.getCustomName();
    }

    @Override
    public void setNametag(String name) {
        if (name != null && name.indexOf('\n') >= 0) {
            try {
                main.customName(ServerInternals.text(name));
                return;
            } catch (LinkageError e) {
                // Spigot
            }
        }
        main.setCustomName(name);
    }

    @Override
    public Boolean isNametagVisible() {
        return main.isCustomNameVisible();
    }

    @Override
    public void setNametagVisible(boolean visible) {
        main.setCustomNameVisible(visible);
    }

    @Override
    public Object getUuid() {
        return main.getUniqueId();
    }

    @Override
    public String getType() {
        return main.getType().getKey().toString();
    }

    @Override
    public List<String> getTags() {
        return new ArrayList<>(main.getScoreboardTags());
    }

    @Override
    public void setTags(List<String> tags) {
        for (String tag : getTags()) main.removeScoreboardTag(tag);
        tags.forEach(main::addScoreboardTag);
    }

    // ---------------------------------------------------------------- position

    @Override
    public double[] getPosition() {
        Location at = main.getLocation();
        return new double[]{at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch()};
    }

    @Override
    public void setPosition(double x, double y, double z, float yaw, float pitch) {
        teleport(new Location(main.getWorld(), x, y, z, yaw, pitch));
    }

    private void teleport(Location to) {
        if (!main.teleport(to)) throw new IllegalArgumentException(getName() + " could not be moved");
    }

    @Override
    public String getWorld() {
        return main.getWorld().getKey().toString();
    }

    @Override
    public void setWorld(String id) {
        NamespacedKey key = NamespacedKey.fromString(id);
        for (World world : Bukkit.getWorlds()) {
            if (!world.getKey().equals(key)) continue;
            Location to = main.getLocation();
            to.setWorld(world);
            teleport(to);
            return;
        }
        throw new IllegalArgumentException("There is no world called " + id);
    }

    @Override
    public double[] getVelocity() {
        Vector speed = main.getVelocity();
        return new double[]{speed.getX(), speed.getY(), speed.getZ()};
    }

    @Override
    public void setVelocity(double x, double y, double z) {
        main.setVelocity(new Vector(x, y, z));
    }

    @Override
    public Boolean isOnGround() {
        return main.isOnGround();
    }

    // ---------------------------------------------------------------- health, attributes and effects

    @Override
    public Double getHealth() {
        return main instanceof LivingEntity living ? (Double) round(living.getHealth()) : null;
    }

    @Override
    public void setHealth(double health) {
        living().setHealth(health);
    }

    @Override
    public Double getAbsorption() {
        return main instanceof LivingEntity living ? (Double) round(living.getAbsorptionAmount()) : null;
    }

    @Override
    public void setAbsorption(double absorption) {
        living().setAbsorptionAmount(absorption);
    }

    // the game keeps these as floats: 0.1 and not 0.10000000149
    static double round(double n) {
        return Double.parseDouble(Float.toString((float) n));
    }

    @Override
    public Map<String, Double> getAttributes() {
        if (!(main instanceof LivingEntity living)) return null;
        Map<String, Double> all = new TreeMap<>();
        for (Attribute attribute : Registry.ATTRIBUTE) {
            AttributeInstance instance = living.getAttribute(attribute);
            if (instance != null) all.put(attribute.getKey().toString(), instance.getValue());
        }
        return all;
    }

    private static Attribute attribute(String id) {
        Attribute attribute = find(Registry.ATTRIBUTE, id);
        if (attribute == null) throw new IllegalArgumentException("There is no attribute called " + id);
        return attribute;
    }

    @Override
    public double[] getAttributeRange(String id) {
        return ServerInternals.range(attribute(id));
    }

    @Override
    public void setAttribute(String id, double base) {
        Attribute attribute = attribute(id);
        AttributeInstance instance = living().getAttribute(attribute);
        if (instance == null) throw new IllegalArgumentException(getName() + " does not have the attribute " + id);
        instance.setBaseValue(base);
    }

    @Override
    public List<PotionEffect> getEffects() {
        if (!(main instanceof LivingEntity living)) return null;
        List<PotionEffect> all = new ArrayList<>();
        for (org.bukkit.potion.PotionEffect effect : living.getActivePotionEffects()) {
            all.add(new PotionEffect(effect.getType().getKey().toString(), effect.getAmplifier() + 1,
                    effect.isInfinite() ? FOREVER : effect.getDuration(), !effect.hasParticles()));
        }
        return all;
    }

    @Override
    public void setEffect(PotionEffect effect) {
        PotionEffectType type = effect(effect.id());
        LivingEntity living = living();
        living.removePotionEffect(type); // a weaker one would not replace a stronger one
        int ticks = effect.ticks() == FOREVER ? org.bukkit.potion.PotionEffect.INFINITE_DURATION : effect.ticks();
        if (!living.addPotionEffect(new org.bukkit.potion.PotionEffect(type, ticks, effect.level() - 1, false, !effect.hidden(), true))) {
            throw new IllegalArgumentException(getName() + " cannot have the effect " + effect.id());
        }
    }

    @Override
    public void removeEffect(String id) {
        living().removePotionEffect(effect(id));
    }

    private static PotionEffectType effect(String id) {
        PotionEffectType type = find(Registry.EFFECT, id);
        if (type == null) throw new IllegalArgumentException("There is no potion effect called " + id);
        return type;
    }

    /** @return the one by this id, or null */
    static <T extends org.bukkit.Keyed> T find(Registry<T> registry, String id) {
        NamespacedKey key = NamespacedKey.fromString(id);
        return key == null ? null : registry.get(key);
    }

    // ---------------------------------------------------------------- state

    @Override
    public Integer getFireTicks() {
        return main.getFireTicks();
    }

    @Override
    public void setFireTicks(int ticks) {
        main.setFireTicks(ticks);
    }

    @Override
    public Integer getFreezeTicks() {
        return main.getFreezeTicks();
    }

    @Override
    public void setFreezeTicks(int ticks) {
        main.setFreezeTicks(ticks);
    }

    @Override
    public Integer getAirTicks() {
        return main instanceof LivingEntity living ? (Integer) living.getRemainingAir() : null;
    }

    @Override
    public void setAirTicks(int ticks) {
        living().setRemainingAir(ticks);
    }

    @Override
    public Boolean isGlowing() {
        return main.isGlowing();
    }

    @Override
    public void setGlowing(boolean glowing) {
        main.setGlowing(glowing);
    }

    @Override
    public Boolean isInvisible() {
        return main instanceof LivingEntity living ? (Boolean) living.isInvisible() : null;
    }

    @Override
    public void setInvisible(boolean invisible) {
        living().setInvisible(invisible);
    }

    @Override
    public Boolean isInvulnerable() {
        return ServerInternals.invulnerable(main);
    }

    @Override
    public void setInvulnerable(boolean invulnerable) {
        main.setInvulnerable(invulnerable);
    }

    @Override
    public Boolean isSilent() {
        return main.isSilent();
    }

    @Override
    public void setSilent(boolean silent) {
        main.setSilent(silent);
    }

    @Override
    public Boolean hasGravity() {
        return main.hasGravity();
    }

    @Override
    public void setGravity(boolean gravity) {
        main.setGravity(gravity);
    }

    @Override
    public Boolean hasAi() {
        return main instanceof Mob mob ? (Boolean) mob.hasAI() : null;
    }

    @Override
    public void setAi(boolean ai) {
        if (!(main instanceof Mob mob)) throw new IllegalArgumentException(getName() + " is not a mob, so it does not have this");
        mob.setAI(ai);
    }

    @Override
    public Boolean isBaby() {
        return main instanceof Ageable ageable ? (Boolean) !ageable.isAdult() : main instanceof Mob ? (Boolean) false : null;
    }

    @Override
    public void setBaby(boolean baby) {
        if (!(main instanceof Ageable ageable)) throw new IllegalArgumentException(getName() + " has no babies");
        if (baby) ageable.setBaby(); else ageable.setAdult();
    }

    // ---------------------------------------------------------------- equipment

    private static EquipmentSlot slot(String name) {
        return switch (name) {
            case "mainhand" -> EquipmentSlot.HAND;
            case "offhand" -> EquipmentSlot.OFF_HAND;
            case "head" -> EquipmentSlot.HEAD;
            case "chest" -> EquipmentSlot.CHEST;
            case "legs" -> EquipmentSlot.LEGS;
            case "feet" -> EquipmentSlot.FEET;
            default -> throw new IllegalArgumentException("There is no slot called " + name);
        };
    }

    private EntityEquipment equipment() {
        EntityEquipment equipment = living().getEquipment();
        if (equipment == null) throw new IllegalArgumentException(getName() + " cannot hold or wear anything");
        return equipment;
    }

    @Override
    public Object getEquipment(String name) {
        if (!(main instanceof LivingEntity living) || living.getEquipment() == null) return null;
        EquipmentSlot slot = slot(name);
        ItemStack stack = living.getEquipment().getItem(slot);
        return PaperItem.isEmpty(stack) ? null : new PaperItem("item", stack, new PaperItem.Slot() {
            @Override
            public ItemStack get() {
                prepare();
                return equipment().getItem(slot);
            }

            @Override
            public void set(ItemStack to) {
                equipment().setItem(slot, to);
            }
        });
    }

    @Override
    public void setEquipment(String name, Object item) {
        equipment().setItem(slot(name), PaperItem.stackOf(item));
    }

    @Override
    public Object getJavaObject() {
        return main;
    }
}
