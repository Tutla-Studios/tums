package net.tutla.tums.platform.object;

import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.platform.Walk;

/** Moves an entity on the server, by giving it a player's walking speed again every tick */
public final class EntityWalker implements Walk.Walker {
    private static final double SPEED = 4.317 / 20; // blocks in a tick

    private final ServerActions server;
    private final TumsObject object;
    private final EntityProperties entity;
    private final double x, z;
    private double[] last;

    /** @param entity one of the loader's own, which this keeps to itself. Only on the server's thread */
    public <T extends TumsObject & EntityProperties> EntityWalker(ServerActions server, T entity, Walk.Direction direction) {
        this.server = server;
        this.object = entity;
        this.entity = entity;
        double yaw = Math.toRadians(entity.getPosition()[3] + direction.turn);
        x = -Math.sin(yaw);
        z = Math.cos(yaw);
    }

    @Override
    public double step(double left) {
        double[] moved = {0};
        server.run(() -> {
            object.prepare();
            double[] now = entity.getPosition();
            double fallen = last == null ? 0 : now[1] - last[1];
            if (last != null) moved[0] = Math.hypot(now[0] - last[0], now[2] - last[2]);
            last = now;
            double speed = Math.clamp(left - moved[0], 0, SPEED);
            // a player falls on their own side, the server only sees where they are: without this they would hover
            boolean falling = entity instanceof PlayerProperties && !entity.isOnGround();
            entity.setVelocity(x * speed, falling ? fallen : entity.getVelocity()[1], z * speed);
        });
        return moved[0];
    }

    @Override
    public void stop() {
        try {
            server.run(() -> {
                object.prepare();
                entity.setVelocity(0, entity.getVelocity()[1], 0);
            });
        } catch (IllegalArgumentException | IllegalStateException gone) {
            // it died or left on the way: there is nothing to stop, and step has told the script
        }
    }
}
