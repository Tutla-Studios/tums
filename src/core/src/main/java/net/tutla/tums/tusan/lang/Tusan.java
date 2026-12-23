package net.tutla.tums.tusan.lang;

import net.tutla.tums.tusan.lexer.util.WordedPattern;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.lexer.*;
import net.tutla.tums.tusan.node.Token2NodeMap;
import net.tutla.tums.tusan.node.TokenGroup2NodeMap;
import net.tutla.tums.tusan.nodes.base.Statement;
import net.tutla.tums.tusan.nodes.base.If;
import net.tutla.tums.tusan.nodes.base.Return;
import net.tutla.tums.tusan.nodes.base.function.FunctionNode;
import net.tutla.tums.tusan.nodes.base.loops.Loop;
import net.tutla.tums.tusan.nodes.base.loops.While;

import java.util.ArrayList;
import java.util.List;

/// A `Tusan` is a language: its lexer rules, and the nodes that run each kind of line. Tums has one, the global language. Make one of your own if you want scripts that are separate from it, with other syntax or in another folder.
///
/// You then have to run its scripts yourself: Tums only runs those in its own scripts folder, in the global language.
///
/// ```java
/// public class YourMod implements ModInitializer {
///     private static final Tusan LANGUAGE = Tusan.tusan();
///
///     @Override
///     public void onInitialize() {
///         LANGUAGE.registerLexerRule(new LexerRule(MyTokenType.HELLO, WordedPattern.makeOneWordPattern("hello"))
///                 .setGroup(PrebuiltTusanTokenGroup.EFFECT));
///         LANGUAGE.linkNodeToStatement(MyTokenType.HELLO, HelloNode.class);
///
///         Path scripts = FabricLoader.getInstance().getGameDir().resolve("yourmod/scripts");
///         TumsAPI.runAllScripts(scripts, LANGUAGE, MinecraftEnvironment.SERVER);
///     }
/// }
/// ```
///
/// The folder has to exist. As it is your own language nothing else reads it, so here you can register right before running the scripts.
///
/// ## Starting with the defaults
///
/// `Tusan.tusan()` comes with what Tusan itself has:
///
/// - [Expressions](https://wiki.tutla.net/tums/scripting/basic/expressions): values, maths, comparisons and conditions
/// - `if`, `while`, `loop` and `function`, with `return` and `break`
/// - `print` and `set`
///
/// It does not have what Tums adds: `on`, `wait`, the effects for the game, and names like `ITEM_DIAMOND`. For those use the global language.
///
/// ## Starting from nothing
///
/// `new Tusan()`, or `TumsAPI.blank()`, has no rules and no nodes. Not even text, numbers or brackets are known, so register a rule for each token you need, with the types in `PrebuiltTusanTokenType` if you want `Expression` to understand them.
///
/// Some things are part of the lexer itself, and are there in every language:
///
/// - Spaces and new lines are skipped, and so is everything from a `#` to the end of the line
/// - A word no rule matches is an `IDENTIFIER`, unless it is one of Tusan's keywords, types, units of time or event names
/// - The last token is always an `ENDSCRIPT`
///
/// ### Your own statement node
///
/// Every line starts from the *statement node*, which looks at the first token and runs the node that belongs to it. The default one is `Statement`, and it works for a language from nothing too: link your nodes with `linkNodeToStatement` and it finds them.
///
/// Only replace it if lines have to work in another way altogether. Yours is made and its `create()` called once for each line, with the first token of the line as the current one. It has to leave the last token of the line as the current one:
///
/// ```java
/// public class MyStatement extends Node {
///     public MyStatement(TusanContext ctx) {
///         super(ctx);
///     }
///
///     @Override
///     public Object create() {
///         Class<? extends Node> type = ctx.getTusan().getStatementTokenNodeMap().getTokenMap().get(token.type);
///         if (type == null) {
///             interpreter.error("UnexpectedToken", "A line cannot start with " + token.value, null);
///             return null;
///         }
///         Node node = Node.instantiateNode(type, ctx);
///         if (!node.getNodeConfig().isDontSendNext()) ctx.nextToken();   // on to the first argument
///         return node.run();
///     }
/// }
/// ```
///
/// ```java
/// language.setStatementNode(MyStatement.class);
/// ```
///
/// `return` is handled before the statement node gets to see it. `if`, `while`, `loop` and `{ }` run the lines inside of them with the default `Statement`, not with yours.
///
/// !((warning End your own token lists)[If you give an interpreter a list of tokens you put together yourself, for example to run only a part of a script, its last token has to be a PrebuiltTusanTokenType.ENDSCRIPT])
///
/// You might also want your own [context](https://wiki.tutla.net/tums/developer/context).
///
/// ## Methods
///
/// <!-- methods -->
///
/// @tums.title Creating your own language using Tusan
/// @tums.summary A language of your own, with the Tusan defaults or from nothing
public class Tusan {
    private final TusanLanguageRules lang = new TusanLanguageRules();
    private final List<Class<? extends Node>> nodes = new ArrayList<>();

    private final Token2NodeMap statementTokenNodeMap = new Token2NodeMap();
    private final TokenGroup2NodeMap statementTokenGroupNodeMap = new TokenGroup2NodeMap();
    private Class<? extends Node> statementNode = Statement.class;

    private static final List<LexerRule> DEFAULT_LEXER_RULES = List.of( // ORDER MATTERS!
            // 's right after a name (box's size), so a string like 'single' is not read as a property
            new LexerRule(PrebuiltTusanTokenType.PROPERTY, "(?<=[A-Za-z0-9_)\\]])'s(?![A-Za-z0-9_'\"])"),
            new LexerRule(PrebuiltTusanTokenType.STRING, "\"(?:[^\"\\\\]++|\\\\.)*+\"|'(?:[^'\\\\]++|\\\\.)*+'"), // ++ and *+, or a long text overflows the stack
            new LexerRule(PrebuiltTusanTokenType.IDENTIFIER, "\\b\\d+(?:st|nd|rd|th)\\b").setGroup(PrebuiltTusanTokenGroup.IDENTIFIER), // ordinals: 1st, 2nd, 3rd...
            new LexerRule(PrebuiltTusanTokenType.NUMBER, "\\d+(\\.\\d+)?"),
            new LexerRule(PrebuiltTusanTokenType.BOOL, WordedPattern.makeWordedPattern(List.of("true", "false")) ),
            new LexerRule(PrebuiltTusanTokenType.NOTHING, WordedPattern.makeOneWordPattern("nothing")),

            new LexerRule(PrebuiltTusanTokenType.OPERATOR, "\\*\\*|[+\\-*/%^]"),
            new LexerRule(PrebuiltTusanTokenType.LOGIC, "(?:\\b(?:and|or|not|contains|in)\\b|\\|\\||&&)"),
            new LexerRule(PrebuiltTusanTokenType.COMPARISON, ">=|<=|==|!=|>|<|\\bis\\b"),
            new LexerRule(PrebuiltTusanTokenType.EQUAL, "="),

            new LexerRule(PrebuiltTusanTokenType.LEFT_CURLY, WordedPattern.makeSpecialCharacterPattern('{')),
            new LexerRule(PrebuiltTusanTokenType.RIGHT_CURLY, WordedPattern.makeSpecialCharacterPattern('}')),
            new LexerRule(PrebuiltTusanTokenType.LEFT_PAR, WordedPattern.makeSpecialCharacterPattern('(')),
            new LexerRule(PrebuiltTusanTokenType.RIGHT_PAR, WordedPattern.makeSpecialCharacterPattern(')')),
            new LexerRule(PrebuiltTusanTokenType.LEFT_SQUARE, WordedPattern.makeSpecialCharacterPattern('[')),
            new LexerRule(PrebuiltTusanTokenType.RIGHT_SQUARE, WordedPattern.makeSpecialCharacterPattern(']')),
            new LexerRule(PrebuiltTusanTokenType.SEMICOLON, ";"),
            new LexerRule(PrebuiltTusanTokenType.COLON, ":"),
            new LexerRule(PrebuiltTusanTokenType.COMMA, ","),

            new LexerRule(PrebuiltTusanTokenType.IF, WordedPattern.makeOneWordPattern("if"))
                    .setGroup(PrebuiltTusanTokenGroup.STRUCTURE),
            new LexerRule(PrebuiltTusanTokenType.WHILE, WordedPattern.makeOneWordPattern("while"))
                    .setGroup(PrebuiltTusanTokenGroup.STRUCTURE),
            new LexerRule(PrebuiltTusanTokenType.LOOP, WordedPattern.makeOneWordPattern("loop"))
                    .setGroup(PrebuiltTusanTokenGroup.STRUCTURE),
            new LexerRule(PrebuiltTusanTokenType.FUNCTION, WordedPattern.makeOneWordPattern("function"))
                    .setGroup(PrebuiltTusanTokenGroup.STRUCTURE),

            new LexerRule(PrebuiltTusanTokenType.PRINT, WordedPattern.makeOneWordPattern("print")).setGroup(PrebuiltTusanTokenGroup.EFFECT),
            new LexerRule(PrebuiltTusanTokenType.SET, WordedPattern.makeOneWordPattern("set")).setGroup(PrebuiltTusanTokenGroup.EFFECT)
    );

    /// Creates an empty language, with no lexer rules or nodes
    public Tusan(){

    }

    /// Creates a language with the Tusan defaults already registered
    public static Tusan tusan(){
        Tusan tsn = new Tusan();
        tsn.registerAllDefaultRules();
        tsn.registerAllDefaultNodes();
        return tsn;
    }

    // ---------------------------------------------------------------- nodes
    /// Adds a [node](https://wiki.tutla.net/tums/developer/node/) to the ones `getNodes()` returns. This does not make it run, use `linkNodeToStatement` for that
    public void registerNode(Class<? extends Node> node){
        // TODO: Verify if node already exists
        // TODO: Nodes should be able to be linked to: 1) the main statement loop and its direct descendants (Effects/Structures) 2) Expressions/Terms/Factors
        nodes.add(node);
    }

    /// Returns every node added with `registerNode`
    public List<Class<? extends Node>> getNodes(){
        return nodes;
    }

    /// Runs a node from the main statement loop whenever a token of this type starts a statement
    public void linkNodeToStatement(TokenType tokenType, Class<? extends Node> node){ // TODO: links for category nodes aswell
        statementTokenNodeMap.add(tokenType, node);
    }

    /// Runs a node from the main statement loop whenever a token of this group starts a statement
    public void linkNodeToStatement(TokenGroup tokenGroup, Class<? extends Node> node){ // TODO: links for category nodes aswell
        statementTokenGroupNodeMap.add(tokenGroup, node);
    }

    /// Returns the token types linked to nodes with `linkNodeToStatement`
    public Token2NodeMap getStatementTokenNodeMap(){
        return statementTokenNodeMap;
    }

    /// Returns the token groups linked to nodes with `linkNodeToStatement`
    public TokenGroup2NodeMap getStatementTokenGroupNodeMap(){
        return statementTokenGroupNodeMap;
    }

    // ---------------------------------------------------------------- lexer rules

    /// Adds a [lexer rule](https://wiki.tutla.net/tums/developer/lexer/rules), your syntax
    public void registerLexerRule(LexerRule rule){
        lang.registerRule(rule);
    }

    private void registerAllDefaultRules(){
        DEFAULT_LEXER_RULES.forEach(this::registerLexerRule);
    }

    private void registerAllDefaultNodes(){
        linkNodeToStatement(PrebuiltTusanTokenType.IF, If.class);
        linkNodeToStatement(PrebuiltTusanTokenType.WHILE, While.class);
        linkNodeToStatement(PrebuiltTusanTokenType.LOOP, Loop.class);
        linkNodeToStatement(PrebuiltTusanTokenType.FUNCTION, FunctionNode.class);
    }

    // ---------------------------------------------------------------- compiling

    /// Runs the main statement loop over the interpreter's tokens. Called by `Interpreter.compile()`
    public void compile(TusanContext ctx){
        if (!ctx.isFunction){
            System.out.println("================ OUTPUT ===============");
        }
        while (ctx.getPos()<= ctx.tokenContext.length()-1){
            Token currentToken = ctx.getCurrentToken();
            if (ctx.interpreter.end){
                return;
            }
            if (currentToken.type == PrebuiltTusanTokenType.ENDSCRIPT){ // how did you get here?
                return;
            } else if (currentToken.type == PrebuiltTusanTokenType.BREAKSTRUCTURE && currentToken.value.equals("return")){
                new Return(ctx).create();
            } else {
                Node stmtNode = Node.instantiateNode(statementNode, ctx);
                stmtNode.create();
            }
            if (ctx.getPos() >= ctx.tokenContext.length()-1){
                ctx.interpreter.meetEnd();
            } else {
                Token e = ctx.tokenContext.nextToken();
                if (e.type == PrebuiltTusanTokenType.ENDSCRIPT){
                    ctx.interpreter.meetEnd();
                }
            }

        }
        ctx.interpreter.meetEnd();
    }

    /// Returns the lexer rules of this language
    public TusanLanguageRules getLang(){
        return lang;
    }

    /// Returns the node every statement starts from
    public Class<? extends Node> getStatementNode() {
        return statementNode;
    }

    /// Replaces the node every statement starts from
    public void setStatementNode(Class<? extends Node> statementNode) {
        this.statementNode = statementNode;
    }
}
