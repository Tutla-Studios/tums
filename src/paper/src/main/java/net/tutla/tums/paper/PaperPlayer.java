package net.tutla.tums.paper;

import net.tutla.tums.platform.object.PlayerProperties;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A player on Spigot/Paper. Only Bukkit API is used, so this works on Spigot too. */
public class PaperPlayer extends PaperEntity implements PlayerProperties {
    public PaperPlayer(String name, Player player) {
        super(name, player);
    }

    public Player player() {
        return (Player) main;
    }

    @Override
    public String getGamemode() {
        return player().getGameMode().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public void setGamemode(String gamemode) {
        player().setGameMode(gamemode(gamemode));
    }

    static GameMode gamemode(String name) {
        for (GameMode mode : GameMode.values()) {
            if (mode.name().equalsIgnoreCase(name)) return mode;
        }
        throw new IllegalArgumentException("There is no gamemode called " + name);
    }

    @Override
    public Integer getLevel() {
        return player().getLevel();
    }

    @Override
    public void setLevel(int level) {
        player().setLevel(level);
    }

    @Override
    public Float getLevelProgress() {
        return player().getExp();
    }

    @Override
    public void setLevelProgress(double progress) {
        player().setExp((float) progress);
    }

    @Override
    public Integer getFood() {
        return player().getFoodLevel();
    }

    @Override
    public void setFood(int food) {
        player().setFoodLevel(food);
    }

    @Override
    public Float getSaturation() {
        return player().getSaturation();
    }

    @Override
    public void setSaturation(double saturation) {
        player().setSaturation((float) saturation);
    }

    @Override
    public Boolean canFly() {
        return player().getAllowFlight();
    }

    @Override
    public void setCanFly(boolean canFly) {
        player().setAllowFlight(canFly);
    }

    @Override
    public Boolean isFlying() {
        return player().isFlying();
    }

    @Override
    public void setFlying(boolean flying) {
        player().setFlying(flying);
    }

    // Bukkit counts twice what the game does

    @Override
    public Float getFlySpeed() {
        return player().getFlySpeed() / 2;
    }

    @Override
    public void setFlySpeed(double speed) {
        player().setFlySpeed((float) speed * 2);
    }

    @Override
    public Integer getSelectedSlot() {
        return player().getInventory().getHeldItemSlot() + 1;
    }

    @Override
    public void setSelectedSlot(int slot) {
        player().getInventory().setHeldItemSlot(slot - 1);
    }

    @Override
    public List<Object> getInventory() {
        List<Object> all = new ArrayList<>();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack stack = player().getInventory().getItem(i);
            int slot = i;
            all.add(PaperItem.isEmpty(stack) ? null : new PaperItem("item", stack, new PaperItem.Slot() {
                @Override
                public ItemStack get() {
                    prepare();
                    return player().getInventory().getItem(slot);
                }

                @Override
                public void set(ItemStack to) {
                    player().getInventory().setItem(slot, to);
                }
            }));
        }
        return all;
    }

    @Override
    public void setInventory(List<Object> items) {
        List<ItemStack> stacks = new ArrayList<>(); // all made before any is placed
        for (Object item : items) stacks.add(PaperItem.stackOf(item));
        for (int i = 0; i < stacks.size(); i++) player().getInventory().setItem(i, stacks.get(i));
    }

    @Override
    public Boolean isSneaking() {
        return player().isSneaking();
    }

    @Override
    public Boolean isSprinting() {
        return player().isSprinting();
    }

    @Override
    public Boolean isSleeping() {
        return player().isSleeping();
    }

    @Override
    public Integer getPing() {
        return player().getPing();
    }
}
