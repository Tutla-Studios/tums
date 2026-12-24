package net.tutla.tums.common;

import net.tutla.tums.tums.objects.TumsPlayer;
import net.tutla.tums.platform.object.Properties;
import net.minecraft.util.StringUtil;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.tutla.tums.Tums;
import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.platform.GameNames;
import net.tutla.tums.platform.GameThread;
import net.tutla.tums.platform.Walk;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tums.objects.TumsListedPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The client effects on Fabric and NeoForge. Uses client-only Minecraft classes, so nothing may touch this class
 * on a dedicated server.
 */
final class TumsClientActions implements ClientActions {
    private static final int MAX_CHAT_LENGTH = 256; // a server kicks for anything longer

    private TumsClientActions() {}

    static void install() {
        Tums.setClientActions(new TumsClientActions());
    }

    @Override
    public void run(Runnable action) {
        client(client -> action.run());
    }

    private static void client(Consumer<Minecraft> action) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) throw new IllegalStateException("The game is still starting");
        GameThread.run(client, () -> action.accept(client));
    }

    private static void player(Consumer<LocalPlayer> action) {
        client(client -> {
            if (client.player == null) throw new IllegalArgumentException("You are not in a world");
            action.accept(client.player);
        });
    }

    @Override
    public List<TumsObject> players() {
        List<TumsObject> all = new ArrayList<>();
        player(you -> you.connection.getListedOnlinePlayers().forEach(listed -> all.add(listed(you, listed))));
        return all;
    }

    // one who is not near is only known by what the player list has
    private static TumsObject listed(LocalPlayer you, PlayerInfo listed) {
        Player near = you.level().getPlayerByUUID(listed.getProfile().id());
        if (near == null) {
            return new TumsListedPlayer("player", listed.getProfile().name(), listed.getProfile().id(),
                    listed.getGameMode().getName(), listed.getLatency());
        }
        TumsPlayer player = TumsCommon.objects().player("player", near);
        player.setListedPing(listed.getLatency());
        return player;
    }

    @Override
    public List<String> playerNames() {
        LocalPlayer you = Minecraft.getInstance().player;
        if (you == null) return List.of();
        return you.connection.getListedOnlinePlayers().stream().map(listed -> listed.getProfile().name()).toList();
    }

    @Override
    public TumsObject player(String name) {
        LocalPlayer you = Minecraft.getInstance().player;
        if (you == null) return null;
        return you.connection.getListedOnlinePlayers().stream().filter(listed -> listed.getProfile().name().equalsIgnoreCase(name))
                .findFirst().map(listed -> listed(you, listed)).orElse(null);
    }

    @Override
    public List<String> names(GameNames.Kind kind) {
        LocalPlayer you = Minecraft.getInstance().player;
        if (you == null) return List.of();
        return switch (kind) {
            case ENCHANTMENT -> you.connection.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElementIds()
                    .map(key -> key.identifier().toString()).toList();
            case WORLD -> you.connection.levels().stream().map(key -> key.identifier().toString()).toList();
            default -> List.of();
        };
    }

    @Override
    public void send(String text) {
        String message = text.strip();
        if (message.isEmpty() || message.equals("/")) throw new IllegalArgumentException("There is nothing to send");
        if (message.length() > MAX_CHAT_LENGTH) {
            throw new IllegalArgumentException("A chat message can be at most " + MAX_CHAT_LENGTH + " characters long");
        }
        message.codePoints().filter(character -> !StringUtil.isAllowedChatCharacter(character)).findFirst().ifPresent(character -> {
            throw new IllegalArgumentException("A chat message cannot have " + (character == '\n' ? "more than one line"
                    : Character.isISOControl(character) ? "the character with the number " + character : Character.toString(character) + " in it"));
        });
        player(player -> {
            if (message.startsWith("/")) {
                player.connection.sendCommand(message.substring(1));
            } else {
                player.connection.sendChat(message);
            }
        });
    }

    @Override
    public void show(String text) {
        player(player -> player.sendSystemMessage(Component.literal(text)));
    }

    @Override
    public void toast(String title, String text) {
        client(client -> SystemToast.add(client.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.literal(title), text.isEmpty() ? null : Component.literal(text)));
    }

    @Override
    public void playSound(String sound) {
        client(client -> {
            Identifier id = Identifier.tryParse(sound.toLowerCase(Locale.ROOT));
            // asked of the sound manager, so sounds a resource pack adds work too
            if (id == null || client.getSoundManager().getSoundEvent(id) == null) {
                throw new IllegalArgumentException("There is no sound called " + sound);
            }
            client.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvent.createVariableRangeEvent(id)), 1.0F, 1.0F));
        });
    }

    @Override
    public void copy(String text) {
        client(client -> client.keyboardHandler.setClipboard(text));
    }

    @Override
    public void look(double yaw, double pitch) {
        float to = Properties.yaw(yaw);
        Properties.between("pitch", pitch, -90, 90);
        player(player -> {
            player.setYRot(to);
            player.setXRot((float) pitch);
        });
    }

    @Override
    public Walk.Walker walk(Walk.Direction direction) {
        return new KeyWalker(direction);
    }

    /** Holds down one of the keys to walk */
    private static final class KeyWalker implements Walk.Walker {
        private static final double SLIDE = 2.2; // on the ground each tick is 0.546 of the one before, which adds up to this

        private final Walk.Direction direction;
        private Vec3 last;
        private double slide;

        KeyWalker(Walk.Direction direction) {
            this.direction = direction;
        }

        private KeyMapping key(Minecraft client) {
            return switch (direction) {
                case FORWARD -> client.options.keyUp;
                case BACKWARD -> client.options.keyDown;
                case LEFT -> client.options.keyLeft;
                case RIGHT -> client.options.keyRight;
            };
        }

        @Override
        public double step(double left) {
            double[] moved = {0};
            player(player -> {
                key(Minecraft.getInstance()).setDown(true);
                Vec3 now = player.position();
                if (last != null) moved[0] = now.subtract(last).horizontalDistance();
                last = now;
                // half a step more, so it ends up as often too short as too far: a slow frame can be a few ticks at once
                slide = moved[0] / 2 + (player.onGround() ? player.getDeltaMovement().horizontalDistance() * SLIDE : 0);
            });
            return moved[0];
        }

        @Override
        public double slide() {
            return slide;
        }

        @Override
        public void stop() {
            client(client -> key(client).setDown(false));
        }
    }

    @Override
    public void selectSlot(int slot) {
        if (slot < 1 || slot > 9) throw new IllegalArgumentException("There is no hotbar slot " + slot + ", only 1 to 9");
        player(player -> player.getInventory().setSelectedSlot(slot - 1));
    }

    @Override
    public void swing() {
        player(player -> {
            player.swing(InteractionHand.MAIN_HAND, player.getMainHandItem().getAttackAnimation(), false);
            player.connection.send(ServerboundPunchPacket.INSTANCE); // so other players see it
        });
    }
}
