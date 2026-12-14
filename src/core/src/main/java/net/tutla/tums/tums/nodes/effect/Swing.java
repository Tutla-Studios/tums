package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.NodeConfig;

/// ### swing
/// ```swing```
///
/// - Swings your main hand, without hitting anything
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
