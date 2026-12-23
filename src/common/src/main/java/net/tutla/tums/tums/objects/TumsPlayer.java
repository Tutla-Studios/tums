package net.tutla.tums.tums.objects;

import java.util.function.Consumer;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.tutla.tums.common.TumsCommon;
import net.tutla.tums.platform.object.PlayerProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * The Tums variation of the Minecraft Player, for Fabric and NeoForge: what the two have in common. Each has its
 * own class on top of it. The properties themselves are listed in {@link PlayerProperties}, which Paper shares.
 */
public abstract class TumsPlayer extends TumsEntity implements PlayerProperties {
    protected TumsPlayer(String name, Player player) {
        super(name, player);
    }

    /** The player, which can be a client's copy of them until they are changed */
    public Player player() {
        return (Player) main;
    }

    /** The server's player. Only while changing one */
    protected ServerPlayer serverPlayer() {
        return (ServerPlayer) main;
    }

    @Override
    public String getName() {
        return player().getGameProfile().name();
    }

    @Override
    public String getGamemode() {
        GameType gamemode = player().gameMode();
        return gamemode == null ? null : gamemode.getName();
    }

    @Override
    public void setGamemode(String gamemode) {
        GameType type = GameType.byName(gamemode, null);
        if (type == null) throw new IllegalArgumentException("There is no gamemode called " + gamemode);
        serverPlayer().setGameMode(type);
    }

    @Override
    public Integer getLevel() {
        return player().experienceLevel;
    }

    @Override
    public void setLevel(int level) {
        serverPlayer().setExperienceLevels(level);
    }

    @Override
    public Float getLevelProgress() {
        return player().experienceProgress;
    }

    @Override
    public void setLevelProgress(double progress) {
        ServerPlayer player = serverPlayer();
        player.experienceProgress = (float) progress;
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
    }

    @Override
    public Integer getFood() {
        return player().getFoodData().getFoodLevel();
    }

    @Override
    public void setFood(int food) {
        player().getFoodData().setFoodLevel(food);
    }

    @Override
    public Float getSaturation() {
        return player().getFoodData().getSaturationLevel();
    }

    @Override
    public void setSaturation(double saturation) {
        player().getFoodData().setSaturation((float) saturation);
    }

    @Override
    public Boolean canFly() {
        return player().getAbilities().mayfly;
    }

    @Override
    public void setCanFly(boolean canFly) {
        player().getAbilities().mayfly = canFly;
        if (!canFly) player().getAbilities().flying = false;
        player().onUpdateAbilities();
    }

    @Override
    public Boolean isFlying() {
        return player().getAbilities().flying;
    }

    @Override
    public void setFlying(boolean flying) {
        player().getAbilities().flying = flying;
        player().onUpdateAbilities();
    }

    @Override
    public Float getFlySpeed() {
        return player().getAbilities().getFlyingSpeed();
    }

    @Override
    public void setFlySpeed(double speed) {
        player().getAbilities().setFlyingSpeed((float) speed);
        player().onUpdateAbilities();
    }

    @Override
    public Integer getSelectedSlot() {
        return player().getInventory().getSelectedSlot() + 1;
    }

    @Override
    public void setSelectedSlot(int slot) {
        player().getInventory().setSelectedSlot(slot - 1);
        serverPlayer().connection.send(new ClientboundSetHeldSlotPacket(slot - 1));
    }

    @Override
    public List<Object> getInventory() {
        Inventory inventory = player().getInventory();
        List<Object> all = new ArrayList<>();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItem(i);
            int slot = i;
            all.add(stack.isEmpty() ? null : TumsCommon.objects().item("item", stack, new TumsItem.Slot() {
                @Override
                public ItemStack get() {
                    prepare();
                    return player().getInventory().getItem(slot);
                }

                @Override
                public void set(ItemStack to) {
                    player().getInventory().setItem(slot, to);
                }

                @Override
                public ItemStack look() {
                    return find() ? player().getInventory().getItem(slot) : ItemStack.EMPTY;
                }

                @Override
                public Consumer<Runnable> game() {
                    return TumsPlayer.this.game();
                }
            }));
        }
        return all;
    }

    @Override
    public void setInventory(List<Object> items) {
        List<ItemStack> stacks = items.stream().map(TumsItem::stackOf).toList(); // all made before any is placed
        for (int i = 0; i < stacks.size(); i++) player().getInventory().setItem(i, stacks.get(i));
    }

    @Override
    public Boolean isSneaking() {
        return main.isShiftKeyDown();
    }

    @Override
    public Boolean isSprinting() {
        return main.isSprinting();
    }

    @Override
    public Boolean isSleeping() {
        return player().isSleeping();
    }

    private Integer listedPing;

    /** On a client only the player list has it */
    public void setListedPing(int ping) {
        listedPing = ping;
        refresh();
    }

    @Override
    public Integer getPing() {
        return main instanceof ServerPlayer player && player.connection != null ? player.connection.latency() : listedPing;
    }
}
