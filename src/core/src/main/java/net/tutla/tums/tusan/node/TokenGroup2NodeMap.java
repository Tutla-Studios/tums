package net.tutla.tums.tusan.node;

import net.tutla.tums.tusan.lexer.TokenGroup;
import net.tutla.tums.tusan.lexer.TokenType;

import java.util.HashMap;

public class TokenGroup2NodeMap {
    // replaced and never changed, so a script can run while a node is added
    private volatile HashMap<TokenGroup, Class<? extends Node>> tokenMap = new HashMap<>();

    public synchronized void add(TokenGroup tokenTypeGroup, Class<? extends Node> node){
        HashMap<TokenGroup, Class<? extends Node>> next = new HashMap<>(tokenMap);
        next.put(tokenTypeGroup, node);
        tokenMap = next;
    }

    public HashMap<TokenGroup, Class<? extends Node>> getTokenMap() {
        return tokenMap;
    }
}
