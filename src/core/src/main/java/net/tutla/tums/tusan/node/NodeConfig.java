package net.tutla.tums.tusan.node;

import net.tutla.tums.tusan.lexer.TokenType;

/// How a [node](https://wiki.tutla.net/tums/developer/node#how-a-node-is-run) is run. The setters return it, so they can be chained.
public class NodeConfig {
    private TokenType END;

    private boolean category = false;
    private boolean forceUseCustom = false; // for ppl who want their own node implementation on top of the template
    private boolean dontSendNext = false;

    private final Token2NodeMap effectiveTokens = new Token2NodeMap();

    private SyntaxPattern syntax;

    /// Creates a config that changes nothing
    public NodeConfig(){
        // TODO: add various templates
    }

    /// Makes the node a category, which runs this node when a token of this type is the current one
    public NodeConfig addCategoryToken(TokenType e,  Class<? extends Node> node){ // TODO: TokenType should be SyntaxPattern
        category = true;
        effectiveTokens.add(e, node);
        return this;
    }

    /// Returns the nodes of a category, by token type
    public Token2NodeMap getEffectiveTokens(){
        return effectiveTokens;
    }

    /// Returns whether the node is a category
    public boolean isCategory(){
        return category;
    }

    /// Stops `run()` from calling `create()`, for a node that overrides `run()`. There is no way back: `false` does the same as `true`
    public NodeConfig setForceUseCustom(boolean custom){
        forceUseCustom = true;
        return this;
    }

    /// Returns whether `run()` leaves out `create()`
    public boolean isUseCustom(){
        return forceUseCustom;
    }

    /// Returns whether `create()` starts on the node's own word
    public boolean isDontSendNext() {
        return dontSendNext;
    }

    /// With `true`, `create()` starts on the node's own word instead of on the token after it
    public NodeConfig setDontSendNextToken(boolean dontSendNext) {
        this.dontSendNext = dontSendNext;
        return this;
    }
}
