package net.tutla.tums.tusan.interpreter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.lang.Tusan;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.lexer.*;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

/// An `Interpreter` runs one script. Tums makes one for each file in the scripts folder, for each function call and for each run of an event.
///
/// ## Running a script
///
/// Usually you do not need to make one. This queues a file to run after the scripts that are already loading, and registers its events:
///
/// ```java
/// TumsAPI.runScript(path, TumsAPI.getGlobalTusan(), MinecraftEnvironment.SERVER);
/// ```
///
/// To run code from text, or to have the results, make one yourself:
///
/// ```java
/// Interpreter interpreter = new Interpreter(TumsAPI.getGlobalTusan());
/// interpreter.setup(null, null, "set answer to 6 * 7", null, MinecraftEnvironment.SERVER);
/// interpreter.compile();
///
/// if (!interpreter.caughtError) {
///     System.out.println(interpreter.data.vars.get("answer").value);   // 42.0
/// }
/// ```
///
/// `compile()` runs the whole script before it returns, including every `wait`. Never call it on the game's own thread: a `wait` would freeze the game, and on Spigot/Paper an effect would wait for the thread it is holding up.
///
/// An error in the script is printed, and `caughtError` is `true` afterwards. It is not thrown.
///
/// If the script has events, register them when it is done:
///
/// ```java
/// TumsAPI.getRegister().add(interpreter.data);
/// ```
///
/// ## Setting it up
///
/// `setup` takes these, and any of them can be `null`:
///
/// | Argument | What it is | When `null` |
/// | --- | --- | --- |
/// | `data` | An `InterpreterData` with the variables and functions it starts with | It starts with none |
/// | `tknmanager` | Tokens to run, in place of those of the text | The text is cut into tokens |
/// | `_text` | The script as text | |
/// | `file` | The script as a file, which goes before the text | |
/// | `env` | The side it runs on, `CLIENT` or `SERVER` | `SERVER` |
///
/// It needs a text, a file or tokens. To give a script a variable, put it in the data:
///
/// ```java
/// InterpreterData data = new InterpreterData(null, null, null, null);
/// data.vars.put("answer", new Variable("answer", 42.0, null));
/// interpreter.setup(data, null, text, null, MinecraftEnvironment.SERVER);
/// ```
///
/// Numbers have to be a `Double`, like every number in a script.
///
/// ## Methods
///
/// <!-- methods -->
///
/// ## Fields
///
/// <!-- fields -->
///
/// @tums.title Interpreter
/// @tums.summary Running scripts from Java
public class Interpreter {

    private final Tusan tusan;
    private TusanLanguageRules lang;

    private TusanContext ctx = null;

    /// Helpers for working with values and identifiers
    public Utils util = new Utils();

    /// All the data the script has made: variables, functions, events, etc
    public InterpreterData data;
    /// The token manager, read about it in [Parsing](https://wiki.tutla.net/tums/developer/node/parsing)
    public TokenManager tokenManager = new TokenManager(this);

    /// The script's code
    public String text;
    /// The absolute path of the script file, or `<stdin>` when running code from a string
    public String file;
    /// The value a `return` gave back, when running a function
    public Object returned;
    /// Whether this interpreter is running a function's body
    public Boolean isFunction = false;

    private Path filePath;

    /// Whether the script has finished
    public Boolean end = false;
    /// Whether an error has been reported
    public Boolean caughtError = false;
    /// The position of the current token
    public int pos = 0;
    /// The current token
    public Token currentToken;
    /// How many loops the current statement is inside. `break` is only allowed when this is above 0
    public int loopDepth = 0;
    /// Set by `break` until the innermost loop sees it and stops
    public boolean breaking = false;

    private MinecraftEnvironment compileEnvironment = MinecraftEnvironment.SERVER;


    /// Creates an interpreter for a language
    public Interpreter(Tusan tusan) {
        this.tusan = tusan;
        this.lang = tusan.getLang();
    }

    /// Prepares the interpreter to run a script. Any argument can be `null`
    public void setup(InterpreterData data, TokenManager tknmanager, String _text, Path file, MinecraftEnvironment env){
        this.data = data != null ? data : new InterpreterData(null, null, null, null);

        if (_text != null) {
            this.text = _text;
        }
        if (file != null) {
            this.text = readFileContents(file);
            this.file = String.valueOf(file.toAbsolutePath());
            this.filePath = file;
        }
        else {
            this.file = "<stdin>";
        }

        if (tknmanager == null){
            Lexer lexer = new Lexer(this.text, this, lang);
            tokenManager.setTokens(lexer.classify());
        } else {
            tokenManager.setTokens(tknmanager.getAll());
            tokenManager.changeTokensParent(this);
        }

        if (env != null){
            compileEnvironment = env;
        }

        this.currentToken = tokenManager.get(this.pos);
    }

    /// Runs the script
    public void compile() {
        tokenManager.changeTokensParent(this);
        end = false;
        caughtError = false;
        pos = 0;
        currentToken = tokenManager.get(pos);

        /*for (Token t : tokenManager.getAll()){
            System.out.print(t.type);
            System.out.print(":");
            System.out.print(t.value);
            System.out.print("\n");
        }*/

        if (ctx == null){
            setContext(new TusanContext(this));
        }
        if (compileEnvironment == MinecraftEnvironment.CLIENT){
            ctx.setEnvironment(MinecraftEnvironment.CLIENT);
        }
        try {
            if (!isFunction) checkCharacters();
            tusan.compile(ctx);
        } catch (ScriptError e) {
            // the error is printed already. A function passes it on, so the script that called it stops too
            if (isFunction) throw e;
            end = true;
            caughtError = true;
        } catch (StackOverflowError e) {
            if (isFunction) throw e;
            stop(() -> error("RecursionError", "This goes too deep", List.of("Does a function call itself without ever stopping?")));
        } catch (OutOfMemoryError e) {
            if (isFunction) throw e;
            stop(() -> error("MemoryError", "This needs more memory than there is", null));
        }
    }

    // what is not Tusan at all is an error before any of it runs
    private void checkCharacters() {
        for (int i = 0; i < tokenManager.length(); i++) {
            Token token = tokenManager.get(i);
            if (token.type != PrebuiltTusanTokenType.UNKNOWN) continue;
            pos = i;
            currentToken = token;
            if (token.value.startsWith("\"") || token.value.startsWith("'")) {
                error("SyntaxError", "This text has no " + token.value.charAt(0) + " at its end", null);
            }
            error("UnexpectedToken", token.value + " means nothing here", List.of("Names can only have the letters a to z, digits and _. Anything else goes in quotes"));
        }
    }

    // an error of the whole script, which is over already
    private void stop(Runnable error) {
        try {
            error.run();
        } catch (ScriptError e) {
            end = true;
        }
    }

    /// Uses a custom [context](https://wiki.tutla.net/tums/developer/context) instead of the default one
    public void setContext(TusanContext ctx){
        this.ctx = ctx;
    }

    // utils




    /// Reports an error with the position it happened at, and stops the script by throwing a `ScriptError`, which `compile()` catches
    public void error(String name, String detail, List<String> notes){
        if (!caughtError){
            printError(name, detail, arrowsAtPosition(), notes);
            meetEnd();
        }
        caughtError = true;
        throw new ScriptError(name, detail); // stop right here: nothing else on the line or in the script runs
    }

    /// Prints an error the way `error` does, without stopping anything. The position is what `arrowsAtPosition` returned
    public static void printError(String name, String detail, String position, List<String> notes){
        System.out.println("================ ERROR ================");
        System.out.println(name+" : "+detail);
        System.out.println("============== POSITION ===============");
        System.out.println(position);
        if (notes != null){
            System.out.println("================ NOTES ================");
            for (String note : notes){
                System.out.println(note);
            }
        }
        System.out.println("=======================================");
    }

    /// Returns the code around the current position, with arrows pointing at the current token. Used by `error`
    public String arrowsAtPosition(){
        StringBuilder recreated = new StringBuilder();
        StringBuilder arrows = new StringBuilder();
        int npos = 0;
        String target = "NOTHING:UNKNOWN";
        for (Token i : tokenManager.getAll()){
            npos++;
            if (npos >= pos-2 && npos <= pos+4){
                String tokenStr;
                int width;
                tokenStr = " "+i.value; // a string token keeps its own quotes
                width = i.value.length()+1;

                recreated.append(tokenStr);
                String tt;
                if (npos == pos+1){
                    tt = "^";
                    target = i.value;
                } else {
                    tt = " ";
                }
                arrows.append(tt.repeat(width));
            }
        }
        recreated.append("\t\t<----- "+target).append("\n").append(arrows);
        return recreated.toString();
    }

    /// Reads a whole script file
    public static String readFileContents(Path path) {
        try {
            return Files.readString(path);
        }
        catch (IOException ex) {
            throw new RuntimeException(ex);
        }
    }



    /// Marks the script as finished, so nothing after the current token runs
    public void meetEnd(){
        this.end = true;
        if (!isFunction){
            System.out.println("=======================================");
        }
        // System.exit(0);
    }

    /// Returns a new interpreter set up with the same data and its own copy of the tokens
    public Interpreter clone(){
        Interpreter intr = new Interpreter(tusan);
        // tokens of its own: a token points back at its interpreter, and clones run at the same time
        TokenManager tokens = new TokenManager(intr);
        List<Token> copies = new ArrayList<>();
        for (Token token : tokenManager.getAll()) copies.add(token.copyFor(intr));
        tokens.setTokens(copies);
        intr.setup(data, tokens, text, filePath, compileEnvironment);
        return intr;
    }

    /// Replaces the lexer rules this interpreter reads the script with
    public void setLanguage(TusanLanguageRules lang){
        this.lang = lang;
    }

    /// Returns the language this interpreter runs
    public Tusan getTusan(){
        return tusan;
    }

    /// Returns the environment the script runs in
    public MinecraftEnvironment getCompileEnvironment(){
        return compileEnvironment;
    }

    /// Sets the environment the script runs in, `SERVER` when `null`
    public void setCompileEnvironment(MinecraftEnvironment env){
        if (env == null){
            env = MinecraftEnvironment.SERVER;
        }
        this.compileEnvironment = env;
    }

}
