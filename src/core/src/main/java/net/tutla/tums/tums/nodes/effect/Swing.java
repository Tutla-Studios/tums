package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.NodeConfig;

/// Swings your main hand, without hitting anything. Other players see it.
///
/// ```lua
/// on key_press
///     if event_key == "g" then
///         swing
///     end
/// end
/// ```
///
/// @tums.usage swing
public class Swing extends PlatformEffect {
    public Swing(TusanContext ctx) {
        super(ctx);
        setNodeConfig(new NodeConfig().setDontSendNextToken(true)); // takes no arguments
    }

    public Swing create() {
        onClient(ClientActions::swing);
        return this;
    }
}
