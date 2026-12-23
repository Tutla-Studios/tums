package net.tutla.tums.tums.objects;

import java.util.function.Consumer;
import net.tutla.tums.Tums;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.tutla.tums.common.TumsCommon;
import net.tutla.tums.common.TumsServerActions;
import net.tutla.tums.platform.object.EntityProperties;
import net.tutla.tums.platform.object.TumsObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The Tums variation of the Minecraft Entity, for Fabric and NeoForge: what the two have in common. Each has its
 * own class on top of it. The properties themselves are listed in {@link EntityProperties}, which Paper shares.
 */
public abstract class TumsEntity extends TumsObject implements EntityProperties {
    /** The entity, which can be a client's copy of it until it is changed */
    public Entity main;

    protected TumsEntity(String name, Entity entity) {
        super(name);
        this.main = entity;
        refresh();
    }

    /** The server's own entity: a client has a copy, and a player gets a new one when they respawn */
    @Override
    protected void prepare() {
        main = TumsServerActions.current().entity(main);
    }

    @Override
    protected Consumer<Runnable> game() {
        return onClient() ? Tums.getClientActions()::run : TumsServerActions.current()::run;
    }

    @Override
    protected boolean find() {
        if (!onClient()) {
            prepare();
            return true;
        }
        Entity now = main.level().getEntity(main.getUUID());
        if (now != null) main = now;
        return now != null;
    }

    /** Whether this is a client's copy of it */
    protected boolean onClient() {
        return main.level().isClientSide();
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

    private Mob mob() {
        if (main instanceof Mob mob) return mob;
        throw new IllegalArgumentException(getName() + " is not a mob, so it does not have this");
    }

    // ---------------------------------------------------------------- name and kind

    @Override
    public String getName() {
        return main.getDisplayName().getString();
    }

    @Override
    public String getNametag() {
        return main.getCustomName() == null ? null : main.getCustomName().getString();
    }

    @Override
    public void setNametag(String name) {
        main.setCustomName(name == null ? null : Component.literal(name));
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
        return main.getUUID();
    }

    @Override
    public String getType() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(main.getType()).toString();
    }

    @Override
    public List<String> getTags() {
        return new ArrayList<>(main.entityTags());
    }

    @Override
    public void setTags(List<String> tags) {
        for (String tag : getTags()) main.removeTag(tag);
        tags.forEach(main::addTag);
    }

    // ---------------------------------------------------------------- position

    @Override
    public double[] getPosition() {
        return new double[]{main.getX(), main.getY(), main.getZ(), main.getYRot(), main.getXRot()};
    }

    @Override
    public void setPosition(double x, double y, double z, float yaw, float pitch) {
        teleport((ServerLevel) main.level(), x, y, z, yaw, pitch);
    }

    private void teleport(ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        main.teleportTo(level, x, y, z, Set.of(), yaw, pitch, true);
        try {
            prepare(); // in another world it is another object
        } catch (IllegalArgumentException e) {
            // it went where nothing is loaded, so there is nothing to read until a player is near
        }
    }

    @Override
    public String getWorld() {
        return main.level().dimension().identifier().toString();
    }

    @Override
    public void setWorld(String id) {
        Identifier world = Identifier.tryParse(id);
        ServerLevel level = world == null ? null
                : TumsServerActions.current().server().getLevel(ResourceKey.create(Registries.DIMENSION, world));
        if (level == null) throw new IllegalArgumentException("There is no world called " + id);
        double[] at = getPosition();
        teleport(level, at[0], at[1], at[2], (float) at[3], (float) at[4]);
    }

    @Override
    public double[] getVelocity() {
        Vec3 speed = main.getDeltaMovement();
        return new double[]{speed.x, speed.y, speed.z};
    }

    @Override
    public void setVelocity(double x, double y, double z) {
        main.setDeltaMovement(x, y, z);
        main.syncVelocity = true; // tells the clients, the player's own too
    }

    @Override
    public Boolean isOnGround() {
        return main.onGround();
    }

    // ---------------------------------------------------------------- health, attributes and effects

    @Override
    public Double getHealth() {
        return main instanceof LivingEntity living ? (Double) round(living.getHealth()) : null;
    }

    @Override
    public void setHealth(double health) {
        living().setHealth((float) health);
    }

    @Override
    public Double getAbsorption() {
        return main instanceof LivingEntity living ? (Double) round(living.getAbsorptionAmount()) : null;
    }

    @Override
    public void setAbsorption(double absorption) {
        living().setAbsorptionAmount((float) absorption);
    }

    // a float as it would be written: 0.1 and not 0.10000000149
    private static double round(float n) {
        return Double.parseDouble(Float.toString(n));
    }

    @Override
    public Map<String, Double> getAttributes() {
        if (!(main instanceof LivingEntity living)) return null;
        AttributeMap attributes = living.getAttributes();
        Map<String, Double> all = new TreeMap<>();
        BuiltInRegistries.ATTRIBUTE.listElements().forEach(attribute -> {
            if (attributes.hasAttribute(attribute)) all.put(id(attribute), attributes.getValue(attribute));
        });
        return all;
    }

    private static Holder<Attribute> attribute(String id) {
        Identifier name = Identifier.tryParse(id);
        Holder<Attribute> attribute = name == null ? null : BuiltInRegistries.ATTRIBUTE.get(name).orElse(null);
        if (attribute == null) throw new IllegalArgumentException("There is no attribute called " + id);
        return attribute;
    }

    @Override
    public double[] getAttributeRange(String id) {
        return attribute(id).value() instanceof RangedAttribute range ? new double[]{range.getMinValue(), range.getMaxValue()} : null;
    }

    @Override
    public void setAttribute(String id, double base) {
        Holder<Attribute> attribute = attribute(id);
        AttributeInstance instance = living().getAttribute(attribute);
        if (instance == null) throw new IllegalArgumentException(getName() + " does not have the attribute " + id);
        instance.setBaseValue(base);
    }

    @Override
    public List<PotionEffect> getEffects() {
        if (!(main instanceof LivingEntity living)) return null;
        List<PotionEffect> all = new ArrayList<>();
        for (MobEffectInstance effect : living.getActiveEffects()) {
            all.add(new PotionEffect(id(effect.getEffect()), effect.getAmplifier() + 1,
                    effect.isInfiniteDuration() ? FOREVER : effect.getDuration(), !effect.isVisible()));
        }
        return all;
    }

    @Override
    public void setEffect(PotionEffect effect) {
        Holder<MobEffect> type = effect(effect.id());
        LivingEntity living = living();
        living.removeEffect(type); // a weaker one would not replace a stronger one
        int ticks = effect.ticks() == FOREVER ? MobEffectInstance.INFINITE_DURATION : effect.ticks();
        if (!living.addEffect(new MobEffectInstance(type, ticks, effect.level() - 1, false, !effect.hidden(), true))) {
            throw new IllegalArgumentException(getName() + " cannot have the effect " + effect.id());
        }
    }

    @Override
    public void removeEffect(String id) {
        living().removeEffect(effect(id));
    }

    private static Holder<MobEffect> effect(String id) {
        Identifier name = Identifier.tryParse(id);
        Holder<MobEffect> effect = name == null ? null : BuiltInRegistries.MOB_EFFECT.get(name).orElse(null);
        if (effect == null) throw new IllegalArgumentException("There is no potion effect called " + id);
        return effect;
    }

    static String id(Holder<?> holder) {
        return holder.unwrapKey().map(key -> key.identifier().toString()).orElse("unknown");
    }

    // ---------------------------------------------------------------- state

    @Override
    public Integer getFireTicks() {
        return main.getRemainingFireTicks();
    }

    @Override
    public void setFireTicks(int ticks) {
        main.setRemainingFireTicks(ticks);
    }

    @Override
    public Integer getFreezeTicks() {
        return main.getTicksFrozen();
    }

    @Override
    public void setFreezeTicks(int ticks) {
        main.setTicksFrozen(ticks);
    }

    @Override
    public Integer getAirTicks() {
        return main.getAirSupply();
    }

    @Override
    public void setAirTicks(int ticks) {
        main.setAirSupply(ticks);
    }

    @Override
    public Boolean isGlowing() {
        return main.isCurrentlyGlowing();
    }

    @Override
    public void setGlowing(boolean glowing) {
        main.setGlowingTag(glowing);
    }

    @Override
    public Boolean isInvisible() {
        return main.isInvisible();
    }

    @Override
    public void setInvisible(boolean invisible) {
        main.setInvisible(invisible);
    }

    @Override
    public Boolean isInvulnerable() {
        return main.isPermanentlyInvulnerable();
    }

    @Override
    public void setInvulnerable(boolean invulnerable) {
        main.setPermanentlyInvulnerable(invulnerable);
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
        return !main.isNoGravity();
    }

    @Override
    public void setGravity(boolean gravity) {
        main.setNoGravity(!gravity);
    }

    @Override
    public Boolean hasAi() {
        return main instanceof Mob mob ? (Boolean) !mob.isNoAi() : null;
    }

    @Override
    public void setAi(boolean ai) {
        mob().setNoAi(!ai);
    }

    @Override
    public Boolean isBaby() {
        return main instanceof Mob mob ? (Boolean) mob.isBaby() : null;
    }

    @Override
    public void setBaby(boolean baby) {
        Mob mob = mob();
        mob.setBaby(baby);
        if (mob.isBaby() != baby) throw new IllegalArgumentException(getName() + " has no babies");
    }

    // ---------------------------------------------------------------- equipment

    @Override
    public Object getEquipment(String slot) {
        EquipmentSlot at = EquipmentSlot.byName(slot);
        if (!(main instanceof LivingEntity living)) return null;
        ItemStack stack = living.getItemBySlot(at);
        return stack.isEmpty() ? null : TumsCommon.objects().item("item", stack, new TumsItem.Slot() {
            @Override
            public ItemStack get() {
                prepare();
                return living().getItemBySlot(at);
            }

            @Override
            public void set(ItemStack to) {
                living().setItemSlot(at, to);
            }

            @Override
            public ItemStack look() {
                return find() ? living().getItemBySlot(at) : ItemStack.EMPTY;
            }

            @Override
            public Consumer<Runnable> game() {
                return TumsEntity.this.game();
            }
        });
    }

    @Override
    public void setEquipment(String slot, Object item) {
        living().setItemSlot(EquipmentSlot.byName(slot), TumsItem.stackOf(item));
    }

    @Override
    public Object getJavaObject() {
        return main;
    }
}
