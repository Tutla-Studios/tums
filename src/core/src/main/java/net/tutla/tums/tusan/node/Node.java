package net.tutla.tums.tusan.node;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.TokenType;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/// A node does the work of a piece of script. They work in a chain: the statement node looks at the first word of a line and runs the node for it, say the one of `print`, which runs an `Expression` for the value after it, and so on.
///
/// To make one, extend `Node`, give it a constructor that takes a `TusanContext`, and override `create()`:
///
/// ```java
/// import net.tutla.tums.tusan.TusanContext;
/// import net.tutla.tums.tusan.node.Node;
/// import net.tutla.tums.tusan.nodes.expression.Expression;
///
/// public class Print extends Node {
///     public Print(TusanContext ctx) {
///         super(ctx);
///     }
///
///     @Override
///     public Print create() {
///         System.out.println(new Expression(ctx).create().value);
///         return this;
///     }
/// }
/// ```
///
/// This is all there is to the `print` of Tums. As an expression can have brackets around it, `print 5 + 5` and `print("Hi world!")` both work.
///
/// [Parsing](https://wiki.tutla.net/tums/developer/node/parsing) explains how to read what comes after the word.
///
/// ## Linking a node
///
/// A node only runs once it is linked to the token that starts its line:
///
/// ```java
/// tusan.registerLexerRule(new LexerRule(MyTokenType.PRINT, WordedPattern.makeOneWordPattern("print"))
///         .setGroup(PrebuiltTusanTokenGroup.EFFECT));
/// tusan.linkNodeToStatement(MyTokenType.PRINT, Print.class);
/// ```
///
/// `linkNodeToStatement` also takes a `TokenGroup`, for a node that handles every token of a group.
///
/// `registerNode` only adds a node to the list `getNodes()` returns. It does not make it run.
///
/// ## How a node is run
///
/// A `NodeConfig`, set in the constructor with `setNodeConfig`, changes how a node is run:
///
/// - `setDontSendNextToken(true)` - `create()` starts on the word of the node itself, instead of on the token after it. Use it for an effect without arguments, like `swing`
/// - `addCategoryToken(type, node)` - Makes it a category: instead of calling `create()` it runs the node that belongs to the current token. This is how the `Effect` node finds `print` and `set`
/// - `setForceUseCustom(true)` - `run()` does not call `create()`, so override `run()` as well
///
/// ```java
/// public Swing(TusanContext ctx) {
///     super(ctx);
///     setNodeConfig(new NodeConfig().setDontSendNextToken(true));
/// }
/// ```
///
/// ## Methods
///
/// <!-- methods -->
///
/// ## Fields
///
/// <!-- fields -->
///
/// @tums.title Node
/// @tums.summary Making a node, and when it runs
public class Node {
    /// The interpreter running this node
    public Interpreter interpreter;
    /// The [context](https://wiki.tutla.net/tums/developer/context) this node was created with
    public TusanContext ctx;
    private NodeConfig nodeConf = new NodeConfig();
    /// The token that was current when this node was created
    public Token token;

    /// Creates the node at the current token. Every node needs a constructor taking its context
    public Node(TusanContext ctx){
        this.ctx = ctx;
        this.token = ctx.getCurrentToken();
        this.interpreter = ctx.interpreter;
    }

    /// Returns how this node is run
    public NodeConfig getNodeConfig(){
        return nodeConf;
    }

    /// Changes how this node is run, for example to make it a category node
    public void setNodeConfig(NodeConfig conf){
        nodeConf = conf;
    }

    /// Does nothing by default. Override it to check your node before it runs
    public void verify(){

    }

    /// Runs the node: a category node runs the node mapped to the current token, any other node sets `token` to the current token and calls `create()`, unless its `NodeConfig` says to use a custom implementation
    public Node run(){
        boolean runCreate = true;
        if (nodeConf.isCategory()){
            nodeConf.getEffectiveTokens().getTokenMap().forEach((ttype, node) -> {
                if (ttype == ctx.getCurrentToken().type){
                    Node newNode = Node.instantiateNode(node, ctx);
                    if(!newNode.getNodeConfig().isDontSendNext()) {
                        ctx.nextToken();
                    }
                    newNode.run();
                }
            });

            runCreate = false;
        }

        if (runCreate && !nodeConf.isUseCustom()){
            // the node was created on its keyword, but by now the statement loop has moved on to the
            // token after it (unless the config says dontSendNext), which is what create() works from
            token = ctx.getCurrentToken();
            create();
        }

        return this;
    }

    /// Your node's logic. Override this, read [Parsing](https://wiki.tutla.net/tums/developer/node/parsing)
    public Object create(){
        return this;
    }

    /// Creates a node from its class, finding the constructor that fits the arguments
    public static <T> T instantiateNode(Class<T> clazz, Object... args) { // for creating nodes with custom context.
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            if (ctor.getParameterCount() != args.length) continue;
            boolean matches = true;
            for (int i = 0; i < args.length; i++) {
                if (!ctor.getParameterTypes()[i].isAssignableFrom(args[i].getClass())) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                ctor.setAccessible(true);
                try {
                    return clazz.cast(ctor.newInstance(args));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        }
        throw new RuntimeException("No matching constructor found in " + clazz.getName());
    }
}
