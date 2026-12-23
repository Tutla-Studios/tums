package net.tutla.tums.tusan.node;

import net.tutla.tums.tusan.lexer.TokenType;

import java.util.HashMap;

public class Token2NodeMap {
    // replaced and never changed, so a script can run while a node is added
    private volatile HashMap<TokenType, Class<? extends Node>> tokenMap = new HashMap<>();

    public synchronized void add(TokenType tokenType, Class<? extends Node> node){
        HashMap<TokenType, Class<? extends Node>> next = new HashMap<>(tokenMap);
        next.put(tokenType, node);
        tokenMap = next;
    }

    public HashMap<TokenType, Class<? extends Node>> getTokenMap() {
        return tokenMap;
    }
}
