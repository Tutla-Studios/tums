#!/usr/bin/env python3
"""Builds the reference pages and tables of the docs from the source. Run by generate.sh, not by hand.

    reference.py <src folder> <out folder> <java classes>

It writes to the out folder:

    pages/<page>.md     the title, the summary and the page, for generate.sh to add the frontmatter to
    tables/<name>.md    the tables a page asks for with <!-- table name -->

What it reads, and stops the build over when it is missing or does not match:

    effects      every effect(...) in TumsLanguageInitializer, and print, set and wait. The first sentence of the
                 class's /// comment goes in the tables. "@tums.usage [client:|server:] ..." is a way to write it.
                 Each [word] in one has to be explained in the comment of PlatformEffect. The side comes from whether
                 the code calls onServer or onClient
    events       the constants of EventType. "- `event_x` - ..." lines are its variables. The side comes from the
                 "// client side" and "// server side" comments, and Spigot/Paper from what its code fires
    properties   the all.number("name", ...) calls. any, readOnly and family need "@tums.value <kind>"
    operators    "@tums.operator <written> :: <takes> :: <does> :: <example> :: <gives>" on the expression nodes. The
                 lexer's rules decide which ones there have to be
    structures   "@tums.structure <how to write it, \\n for a new line>" and "@tums.does <what it does>"
    names        the constants of GameNames.Kind, with "- `EXAMPLES`" and "- <wiki link>" lines
    words        the lists in Lexer, the rules in Tusan and TumsLanguageInitializer, and the events
    errors       the ### headings in the comment of ScriptError against every error("Name" in the code
    java         the classes generate.sh names, with their public members
"""
import os
import re
import sys

SRC, OUT, JAVA = sys.argv[1:4]
CORE = "core/src/main/java/net/tutla/tums/"


def fail(message):
    sys.exit("reference: " + message)


def read(path):
    try:
        with open(os.path.join(SRC, path), encoding="utf-8") as f:
            return f.read()
    except FileNotFoundError:
        fail(f"there is no src/{path}")


def write(kind, name, text):
    path = os.path.join(OUT, kind, name + ".md")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text.rstrip("\n") + "\n")


def page(name, title, summary, body):
    write("pages", name, f"{title}\n{summary}\n{body}")


def cell(text):
    """Text for a table: a | in it would start another cell"""
    return re.sub(r"(?<!\\)\|", r"\\|", text).replace("\n", " ").strip()


def table(head, rows):
    lines = ["| " + " | ".join(head) + " |", "| " + " | ".join("---" for _ in head) + " |"]
    return "\n".join(lines + ["| " + " | ".join(cell(c) for c in row) + " |" for row in rows])


def upper(text):
    return text[:1].upper() + text[1:]


# ------------------------------------------------------------------------------ comments

CLASS = re.compile(r"^(?:public |final |abstract |sealed )*(?:class|interface|enum|record) ")


def javadoc(lines):
    """A /** */ comment as markdown lines"""
    text = "\n".join(lines)
    text = re.sub(r"^\s*/\*\*|\*/\s*$", "", text)
    text = "\n".join(re.sub(r"^\s*\* ?", "", line).rstrip() for line in text.split("\n")).strip()
    text = re.split(r"^@(?!param|return|throws)\w+", text, flags=re.M)[0]
    text = re.sub(r"^@param (\S+)\s*", r"\n- `\1`: ", text, flags=re.M)
    text = re.sub(r"^@return\s*", "\nReturns ", text, flags=re.M)
    text = re.sub(r"^@throws (\S+)\s*", r"\nThrows an `\1` ", text, flags=re.M)

    def link(m):
        piece = re.sub(r"\s+", " ", m[2]).strip()
        if m[1] in ("link", "linkplain"):
            piece = piece.split(" ")[0].lstrip("#").replace("#", ".")
        return "`" + piece + "`"
    text = re.sub(r"\{@(link|linkplain|code|literal)\s+([^}]*)\}", link, text)
    text = re.sub(r"\s*<p>\s*", "\n\n", text)
    text = re.sub(r"(?<=\S); @param (\S+)\s*", r"\n- `\1`: ", text)
    paragraphs = [re.sub(r"\s*\n(?!- )\s*", " ", p.strip()) for p in re.split(r"\n\s*\n", text) if p.strip()]
    return re.sub(r"(?m)^(- .*)\n\n(?=- )", r"\1\n", "\n\n".join(paragraphs)).split("\n")


def comment_above(lines, i):
    """The comment right above line i, annotations in between allowed, as markdown lines"""
    i -= 1
    while i >= 0 and lines[i].strip().startswith("@"):
        i -= 1
    end = i
    if i >= 0 and lines[i].strip().startswith("///"):
        while i >= 0 and lines[i].strip().startswith("///"):
            i -= 1
        return [re.sub(r"^\s*/// ?", "", line) for line in lines[i + 1:end + 1]]
    if i >= 0 and lines[i].rstrip().endswith("*/"):
        while i >= 0 and "/**" not in lines[i]:
            if i < end and "*/" in lines[i]:
                return []
            i -= 1
        if i >= 0 and lines[i].strip().startswith("/**"):
            return javadoc(lines[i:end + 1])
    return []


def split_tags(lines):
    """The description, and the values of each @tag by its name"""
    body, tags, fence = [], {}, False
    for line in lines:
        if line.lstrip().startswith("```"):
            fence = not fence
        m = None if fence else re.match(r"@([\w.]+)\s*(.*)", line)
        if m:
            tags.setdefault(m[1], []).append(m[2].strip())
        elif not tags:
            body.append(line)
    return "\n".join(body).strip("\n"), tags


def class_doc(path):
    lines = read(path).split("\n")
    for i, line in enumerate(lines):
        if CLASS.match(line):
            return split_tags(comment_above(lines, i))
    fail(f"there is no class in src/{path}")


def first_sentence(text):
    return re.split(r"(?<=[.!?])\s", text.replace("\n", " ").strip())[0]


def find_class(name):
    for folder, _, files in os.walk(os.path.join(SRC, CORE)):
        if name + ".java" in files:
            return os.path.relpath(os.path.join(folder, name + ".java"), SRC)
    fail(f"there is no class {name}")


def class_name(path):
    return path[path.index("net/tutla"):-len(".java")].replace("/", ".")


# ------------------------------------------------------------------------------ effects

ANYWHERE, BOTH, SERVER, CLIENT = "anywhere", "both", "server", "client"
ALL_LOADERS, MODS = "Fabric, NeoForge and Spigot/Paper", "Fabric and NeoForge"


def effects():
    setup = read(CORE + "tums/TumsLanguageInitializer.java")
    found = [("print", "Print"), ("set", "Set"), ("wait", "Wait")]
    found += [(word.lower(), name) for word, name in re.findall(r"effect\(TumsTokenType\.(\w+), (\w+)\.class\)", setup)]
    intro, _ = class_doc(CORE + "tums/nodes/effect/PlatformEffect.java")
    explained = {word for line in intro.split("\n") if line.startswith("- ") for word in re.findall(r"`\[(\w+)\]`", line)}
    all_effects = []
    for word, name in found:
        path = find_class(name)
        code = read(path)
        server, client = "onServer(" in code, "onClient(" in code
        side = BOTH if server and client else SERVER if server else CLIENT if client else ANYWHERE
        doc, tags = class_doc(path)
        usages = tags.get("tums.usage", [])
        if not doc or not usages:
            fail(f"src/{path} needs a /// comment with a @tums.usage")
        for usage in usages:
            for part in re.findall(r"\[(\w+)\]", usage):
                if part not in explained:
                    fail(f"[{part}] in the usage of {word} is not explained in the comment of PlatformEffect")
            bare = re.sub(r"^(client|server): ", "", usage)
            if bare.split(" ")[0] != word:
                fail(f"a usage of {word} starts with another word: {usage}")
        if "```lua" not in doc:
            fail(f"src/{path} has no example")
        all_effects.append(dict(word=word, path=path, side=side, doc=doc, usages=usages))
    return intro, all_effects


SIDES = {ANYWHERE: "Anywhere", BOTH: "The client and the server, each in its own way", SERVER: "The server",
         CLIENT: "The client"}


def gen_effects():
    intro, found = effects()
    for side in SIDES:
        write("tables", "effects-" + side, table(["Effect", "What it does"], [
            [f"[`{e['word']}`](/tums/reference/effects#{e['word']})", first_sentence(e["doc"])]
            for e in found if e["side"] == side]))
    body = [intro, ""]
    heads = {ANYWHERE: "For anything", BOTH: "For both sides", SERVER: "On the server", CLIENT: "On the client"}
    for side, head in heads.items():
        body += ["## " + head, ""]
        for e in found:
            if e["side"] != side:
                continue
            body += [f"### {e['word']}", "", "```lua"]
            shown = None
            for usage in e["usages"]:
                m = re.match(r"(client|server): (.*)", usage)
                if m and m[1] != shown:
                    shown = m[1]
                    body.append(f"# on the {shown}")
                body.append(m[2] if m else usage)
            body += ["```", "", table(["", ""], [
                ["Runs on", SIDES[side]],
                ["Loaders", MODS if side == CLIENT else ALL_LOADERS],
                ["Java class", f"`{class_name(e['path'])}`"]]), "", e["doc"], ""]
    page("reference/effects", "Effects", "Every effect: how to write it, where it works and what it does", "\n".join(body))
    return len(found)


# ------------------------------------------------------------------------------ events


def events():
    lines = read(CORE + "tums/EventType.java").split("\n")
    paper = read("paper/src/main/java/net/tutla/tums/paper/TumsPaperEvents.java") + read("paper/src/main/java/net/tutla/tums/paper/TumsPaper.java")
    side, found, started = None, [], False
    for i, line in enumerate(lines):
        started = started or line.startswith("public enum")
        m = re.match(r"\s*// (client|server) side", line)
        if m:
            side = m[1]
        m = re.match(r"    ([A-Z][A-Z0-9_]*)\s*[,;]?\s*$", line)
        if not started or not m:
            continue
        doc = comment_above(lines, i)
        about = " ".join(l for l in doc if l and not l.startswith("- "))
        variables = []
        for l in doc:
            if l.startswith("- "):
                v = re.match(r"- (`event_\w+`(?:, `event_\w+`)*) - (.*)", l)
                if not v:
                    fail(f"a line of the event {m[1]} is not a variable: {l}")
                variables.append((v[1], v[2]))
        if not about:
            fail(f"the event {m[1]} has no /// comment")
        found.append(dict(word=m[1].lower(), side=side, about=about, variables=variables, paper=f'"{m[1]}"' in paper))
    missing = [e["word"] for e in found if e["side"] == "server" and not e["paper"]]
    if missing:
        fail(f"these events of the server are not on Spigot/Paper: {missing}")
    return found


def gen_events():
    found = events()
    for side in ("client", "server"):
        rows = [[f"[`{e['word']}`](/tums/reference/events#{e['word']})", e["about"]]
                + ([ALL_LOADERS if e["paper"] else MODS] if side == "client" else [])
                for e in found if e["side"] == side]
        write("tables", "events-" + side, table(["Event", "When"] + (["Loaders"] if side == "client" else []), rows))
    body = ["Every event `on` can wait for, with the variables it has. [Events](/tums/scripting/events) explains how to use them.", "",
            "```lua", "on [event]", "    ...", "end", "```", ""]
    heads = {"client": ("Client events", "These are about you, and run on the client. On Spigot/Paper, the ones it has are about any player and run on the server."),
             "server": ("Server events", "These work on every loader, and always run on the server. In your own game that is the singleplayer world.")}
    for side, (head, text) in heads.items():
        body += ["## " + head, "", text, ""]
        for e in found:
            if e["side"] != side:
                continue
            body += ["### " + e["word"], "", e["about"], ""]
            if side == "client":
                body += [f"*{ALL_LOADERS if e['paper'] else MODS}*", ""]
            body += [table(["Variable", "What it is"], e["variables"]) if e["variables"] else "It has no variables.", ""]
    page("reference/events", "Events", "Every event and the variables it has", "\n".join(body))
    return len(found)


# ------------------------------------------------------------------------------ properties

VALUES = {"number": "a number", "whole": "a whole number", "flag": "true or false", "text": "text", "id": "a name",
          "texts": "a list of texts"}


def properties(name):
    path = f"{CORE}platform/object/{name}Properties.java"
    lines = read(path).split("\n")
    found = []
    for i, line in enumerate(lines):
        m = re.match(r'\s+all\.(\w+)\("([^"]+)"', line)
        if not m:
            continue
        doc, tags = split_tags(comment_above(lines, i))
        value = tags.get("tums.value", [VALUES.get(m[1])])[0]
        if not doc or not value:
            fail(f"the property {m[2]} in src/{path} needs a /// comment" + ("" if value else " with a @tums.value"))
        found.append((m[2] + ("..." if m[1] == "family" else ""), value, "no" if m[1] == "readOnly" else "yes", doc.replace("\n", " ")))
    return found


def gen_properties():
    body = ["Everything a script can read of the things in the game, and what of it it can change:", "", "```lua",
            "on player_join", "    print event_player's health", "    change event_player's health to 20", "end", "```", "",
            "A property the thing does not have is `nothing`. Changing one that cannot be changed, or to a value that does not fit, is an `EffectError`.", "",
            "The kind of value is what you get when you read it, and what `change` needs:", "",
            "- *a name* is the id of something in the game: `ITEM_DIAMOND`, or as text `\"minecraft:diamond\"`",
            "- *an item* is one like `event_item`, one made with `create`, a name, or `nothing` for none",
            "- *text* can be changed to `nothing` to take it away",
            "- *a Java object* is only of use to mods and plugins", ""]
    count = 0
    heads = {"Player": "A player also has everything an [entity](#entity) has. These are the ones only players have, or that work differently on them.",
             "Entity": "Animals, monsters, dropped items, arrows, and players too.",
             "Item": "An item someone holds, wears or carries, one on the ground, or one made with `create`.",
             "Block": "A block in the world, or one made with `create`."}
    for name, about in heads.items():
        found = properties(name)
        count += len(found)
        body += ["## " + name, "", about + f" More about it on [its own page](/tums/scripting/types/{name.lower()}).", "",
                 table(["Property", "Value", "Can change", "What it is"], [[f"`{p[0]}`", *p[1:]] for p in found]), ""]
    page("reference/properties", "Properties", "Every property of a player, an entity, an item and a block", "\n".join(body))
    return count


# ------------------------------------------------------------------------------ language

EXPRESSION = CORE + "tusan/nodes/expression/"
PRECEDENCE = ["Or", "And", "Not", "Comparison", "Sum", "Term", "Factor", "Power"]  # loosest first


def gen_operators():
    rows, written, count = [], set(), 0
    for level, name in enumerate(PRECEDENCE, 1):
        _, tags = class_doc(EXPRESSION + name + ".java")
        if "tums.operator" not in tags:
            fail(f"{name} has no @tums.operator")
        for tag in tags["tums.operator"]:
            parts = [p.strip() for p in tag.split(" :: ")]
            if len(parts) != 5:
                fail(f"the @tums.operator of {name} needs 5 parts: {tag}")
            signs = [s.strip() for s in parts[0].split(", ")]
            written.update(signs)
            count += len(signs)
            rows.append([str(level), " or ".join(f"`{s}`" for s in signs), parts[1], parts[2], f"`{parts[3]}` is `{parts[4]}`"])
    rules = [re.sub(r"\\\\", r"\\", r) for r in re.findall(r"PrebuiltTusanTokenType\.(?:OPERATOR|LOGIC|COMPARISON), \"((?:[^\"\\]|\\.)*)\"", read(CORE + "tusan/lang/Tusan.java"))]
    if len(rules) != 3:
        fail("cannot find the rules of the operators in Tusan")
    signs = "+-*/%^=<>!&|~?"
    words = {w for r in rules for w in re.findall(r"[a-z]{2,}", re.sub(r"\\b", " ", r))}
    known = {s for s in words | set(signs) | {a + b for a in signs for b in signs} if any(re.fullmatch(r, s) for r in rules)}
    if known != written:
        fail(f"operators without a @tums.operator: {sorted(known - written)}, and with one but not in the language: {sorted(written - known)}")
    body = ["Every operator an [expression](/tums/scripting/basic/expressions) can have.", "",
            f"The higher the level, the earlier it is worked out: `*` is level {PRECEDENCE.index('Term') + 1} and `+` is level {PRECEDENCE.index('Sum') + 1}, so `1 + 2 * 3` is `7`. Operators of the same level go left to right, except for powers. Brackets go before everything.", "",
            table(["Level", "Written", "Takes", "Gives", "Example"], rows), "",
            "A value of another kind is a `TypeError`. Both sides are always worked out, also when the first of an `and` or an `or` already decides it."]
    page("reference/operators", "Operators", "Every operator, and which comes first", "\n".join(body))
    return count


STRUCTURES = [("on", "tums/nodes/structure/On", "scripting/events"),
              ("command", "tums/nodes/structure/Command", "scripting/commands"), ("if", "tusan/nodes/base/If", "scripting/basic/if"),
              ("loop", "tusan/nodes/base/loops/Loop", "scripting/basic/loops"), ("while", "tusan/nodes/base/loops/While", "scripting/basic/loops#while"),
              ("function", "tusan/nodes/base/function/FunctionNode", "scripting/basic/functions"),
              ("return", "tusan/nodes/base/Return", "scripting/basic/functions#giving-back-a-value"),
              ("break", "tusan/nodes/base/Statement", "scripting/basic/loops#break")]


def command_words(setup):
    words = re.search(r"for \(TumsTokenType type : List\.of\(([^)]*)\)\) \{\s*rule\(type, PrebuiltTusanTokenGroup\.STRUCTURE\)", setup)
    return [w.lower() for w in re.findall(r"TumsTokenType\.(\w+)", words[1])] if words else fail("cannot find the structures of TumsLanguageInitializer")


def gen_structures():
    setup = read(CORE + "tums/TumsLanguageInitializer.java")
    linked = set(re.findall(r"linkNodeToStatement\(PrebuiltTusanTokenType\.(\w+),", read(CORE + "tusan/lang/Tusan.java") + setup)) | set(command_words(setup))
    missing = {w.lower() for w in linked} - {s[0] for s in STRUCTURES} - {"client_command"}  # which is on the page of command
    if missing:
        fail(f"these structures are not in STRUCTURES: {sorted(missing)}")
    body = ["What decides which lines of a script run, and how often. `...` is any number of lines, and what is in square brackets is yours to fill in.", ""]
    for word, path, guide in STRUCTURES:
        _, tags = class_doc(CORE + path + ".java")
        if "tums.structure" not in tags or "tums.does" not in tags:
            fail(f"{path} needs a @tums.structure and a @tums.does")
        body += ["## " + word, "", "```lua", "\n\n".join(t.replace("\\n", "\n") for t in tags["tums.structure"]), "```", "",
                 tags["tums.does"][0] + f". Read more in [its guide](/tums/{guide}).", ""]
    page("reference/structures", "Structures", "on, command, if, loop, while, function, return and break", "\n".join(body))
    return len(STRUCTURES)


def gen_names():
    lines = read(CORE + "platform/GameNames.java").split("\n")
    start = next(i for i, l in enumerate(lines) if "enum Kind" in l)
    intro, _ = split_tags(comment_above(lines, start))
    rows = []
    for i in range(start, len(lines)):
        m = re.match(r"        ([A-Z]+),?$", lines[i])
        if not m:
            continue
        doc = comment_above(lines, i)
        points = [l[2:] for l in doc if l.startswith("- ")]
        if len(points) != 2:
            fail(f"GameNames.Kind.{m[1]} needs an example and a link")
        for name in re.findall(r"`(\w+)`", points[0]):
            if not name.startswith(m[1] + "_"):
                fail(f"{name} is not a name of the kind {m[1]}")
        rows.append([f"`{m[1]}_`", doc[0], points[0].replace("` `", "`, `"), f"[All of them]({points[1]})"])
    page("reference/names", "Names in the game", "Names like ITEM_DIAMOND, and when they are checked",
         intro.replace("<!-- names -->", table(["Starts with", "What it is", "Examples", "On the Minecraft wiki"], rows)))
    return len(rows)


def java_list(text, name):
    m = re.search(name + r" = (?:Arrays\.asList|List\.of)\(([^;]*)\);", text)
    return m[1] if m else fail(f"cannot find the list {name}")


def gen_words():
    lexer, tusan, setup = (read(CORE + p) for p in ("tusan/lexer/Lexer.java", "tusan/lang/Tusan.java", "tums/TumsLanguageInitializer.java"))
    _, found = effects()
    strings = lambda text: re.findall(r'"(\w+)"', text)
    units = sorted({u.rstrip("s") for u in strings(java_list(lexer, "timeReprs"))}, key=["millisecond", "second", "minute", "hour", "day", "week", "month", "year"].index)
    types = re.findall(r"^    ([A-Z]+),?$", read(CORE + "tusan/Types.java"), flags=re.M)
    values = strings(re.search(r"BOOL, WordedPattern\.makeWordedPattern\(List\.of\(([^)]*)\)", tusan)[1]) + strings(re.search(r"NOTHING, WordedPattern\.makeOneWordPattern\(([^)]*)\)", tusan)[1])
    logic = re.findall(r"[a-z]{2,}", re.sub(r"\\\\b", " ", re.search(r'LOGIC, "([^"]*)"', tusan)[1])) + ["is"]
    groups = [("Effects", "Every line starts with one of these, or with a structure.", [e["word"] for e in found]),
              ("Structures", "", strings(java_list(lexer, "structures")) + command_words(setup) + ["end", "return", "break"]),
              ("Words inside of effects and structures", "", strings(java_list(lexer, "keywords")) + [w.lower() for w in re.findall(r"TumsTokenType\.(\w+)", java_list(setup, "WORDS"))]),
              ("Operators", "", logic), ("Values", "", values),
              ("Types", "For the [parameters of a function](/tums/scripting/basic/functions#parameters). In capitals only.", types),
              ("Types of arguments", "For the [arguments of a command](/tums/scripting/commands#arguments), next to `STRING`, `NUMBER` and `BOOL`. In capitals only.", strings(java_list(setup, "ARGUMENT_TYPES"))),
              ("Units of time", "With an `s` at the end too.", units),
              ("Events", "These are reserved in lower case, in capitals and anything in between.", [e["word"] for e in events()])]
    body = ["The words the language uses itself. None of them can be the name of a variable, a function or a parameter: that is a `ReservedWord` error. Except for events they are only reserved exactly as written, so `Title` is fine and `title` is not.", "",
            "A longer name with one in it is always fine, like `my_title` or `wait_time`. They can also be the name of a property (`box's title`) and, apart from types and units of time, of a value in a TSON (`{title: \"x\"}`).", ""]
    count = 0
    for head, text, words in groups:
        words = list(dict.fromkeys(words))
        count += len(words)
        body += ["## " + head, ""] + ([text, ""] if text else []) + [" ".join(f"`{w}`" for w in words), ""]
    body += ["## Names in the game", "", "Every word that starts with the kind of a [name in the game](/tums/reference/names) in capitals: "
             + ", ".join(f"`{k}_`" for k in re.findall(r"^        ([A-Z]+),?$", read(CORE + "platform/GameNames.java"), flags=re.M)) + ".", "",
             "## Not reserved, but special", "", "`it` and `this` are variables that every `set` changes, and `loop_item` is the one a `loop` uses. Mods and plugins that add effects reserve words of their own."]
    page("reference/words", "Reserved words", "The words that cannot be a name", "\n".join(body))
    return count


def gen_errors():
    path = CORE + "tusan/interpreter/ScriptError.java"
    doc, tags = class_doc(path)
    documented = re.findall(r"^### (\w+)$", doc, flags=re.M)
    raised = set()
    for part in ("core", "common", "fabric", "neoforge", "paper"):
        for folder, _, files in os.walk(os.path.join(SRC, part, "src")):
            for f in files:
                if f.endswith(".java"):
                    with open(os.path.join(folder, f), encoding="utf-8") as code:
                        raised.update(re.findall(r'^(?!\s*(?:///|\*)).*\berror\("(\w+)"', code.read(), flags=re.M))
    if raised != set(documented):
        fail(f"errors missing from the comment of ScriptError: {sorted(raised - set(documented))}, and in it but not in the code: {sorted(set(documented) - raised)}")
    page("reference/errors", tags["tums.title"][0], tags["tums.summary"][0], doc)
    return len(documented)


# ------------------------------------------------------------------------------ java

MEMBER = re.compile(r"^    (?:public|protected|static|default|abstract|final|synchronized|<|[A-Za-z])")


def signature(lines, i):
    text = lines[i]
    while not re.search(r"[;{]\s*(//.*)?$|[;{].*\}\s*(//.*)?$", text) and i + 1 < len(lines):
        i += 1
        text += " " + lines[i].strip()
    text = re.sub(r"\s*//.*$", "", text).strip()
    text = re.sub(r"\s*(\{.*|=(?!=).*|;)$", "", text) if not re.match(r".*\)\s*[^=]*$", text) else re.sub(r"\s*(\{.*|;)$", "", text)
    return re.sub(r" = new .*$", "", re.sub(r"\s+", " ", text))


def members(path):
    """(signature, comment) of every public member at the class's own indent"""
    text = read(path)
    lines = text.split("\n")
    start = next(i for i, l in enumerate(lines) if CLASS.match(l))
    kind = re.search(r"\b(class|interface|enum|record)\b", lines[start])[1]
    found = []
    if kind == "enum":
        for i in range(start + 1, len(lines)):
            m = re.match(r"    ([A-Z][A-Z0-9_]*)\b\s*(?:\([^)]*\))?\s*[,;]?\s*(?://.*)?$", lines[i])
            if m:
                found.append((m[1], comment_above(lines, i)))
    for i in range(start + 1, len(lines)):
        line = lines[i]
        if not re.match(r"    [A-Za-z<]", line):
            continue
        if kind == "interface":
            if line.strip().startswith("private"):
                continue
        elif not line.startswith("    public "):
            continue
        sig = signature(lines, i)
        if kind == "enum" and re.fullmatch(r"[A-Z0-9_]+,?", sig):
            continue
        found.append((sig, comment_above(lines, i)))
    return found


def gen_java():
    rows = []
    for entry in filter(None, (l.strip() for l in JAVA.split("\n"))):
        path, _, guide = entry.partition("\t")
        name = os.path.basename(path)[:-len(".java")]
        doc, tags = class_doc(path)
        if not doc:
            fail(f"src/{path} is in the java reference, but its class has no comment")
        about = doc.split("\n\n")[0] if guide else doc
        full = class_name(path)
        body = [about, ""]
        if guide:
            body += [f"How to use it is in [its guide](/tums/{guide}).", ""]
        body += ["```java", f"import {full};", "```", "", "## Members", ""]
        for sig, comment in members(path):
            text, _ = split_tags(comment)
            body += [f"### `{sig}`", ""] + ([text, ""] if text else [])
        slug = "reference/java/" + name.lower()
        page(slug, name, first_sentence(re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", about)).replace("`", ""), "\n".join(body))
        rows.append([f"[{name}](/tums/{slug})", first_sentence(about)])
    loaders = "Those in `net.tutla.tums.common` are only there on Fabric and NeoForge, and those in `net.tutla.tums.paper` only on Spigot/Paper. The rest is the same everywhere."
    page("reference/java/index", "Java API", "The classes a mod or plugin works with",
         "The classes to use when you add to Tums from a mod or plugin. [Getting started](/tums/developer) has the guide.\n\n" + loaders + "\n\n" + table(["Class", "What it is for"], rows))
    return len(rows)


# ------------------------------------------------------------------------------ index


def main():
    counts = dict(effects=gen_effects(), events=gen_events(), properties=gen_properties(), structures=gen_structures(),
                  operators=gen_operators(), names=gen_names(), words=gen_words(), errors=gen_errors(), java=gen_java())
    pages = [("Effects", "effects", "The {} effects, with every way to write them"),
             ("Events", "events", "The {} events, with their variables"),
             ("Properties", "properties", "The {} properties of players, entities, items and blocks"),
             ("Structures", "structures", "The {} words that decide what runs, like `if` and `loop`"),
             ("Operators", "operators", "The {} operators, and which comes first"),
             ("Names in the game", "names", "The {} kinds of names, like `ITEM_DIAMOND`"),
             ("Reserved words", "words", "The {} words that cannot be a name"),
             ("Errors", "errors", "The {} errors, and what causes them"),
             ("Java API", "java", "The {} classes a mod or plugin works with")]
    body = """The whole of Tums, as the code has it. Every page here is generated from the source, so it says what this version really does. To learn how to use it all, start with [Scripting](/tums/scripting).

""" + table(["Page", "What is in it"], [[f"[{t}](/tums/reference/{p})", text.format(counts[p])] for t, p, text in pages]) + """

Tums has no commands of its own. Scripts are read when the game or the server starts.

## Writing the reference

`scripts/generate.sh` builds these pages from the comments in `src/`, and stops with a message if something is not documented:

| Tag | On | What it is |
| --- | --- | --- |
| `@tums.usage` | The class of an effect | One way to write it. Starts with `client:` or `server:` if it is only for that side |
| `@tums.value` | A property | The kind of value, where the code does not tell |
| `@tums.operator` | The class of an expression | How it is written, what it takes, what it gives, an example and its result, with `::` in between |
| `@tums.structure`, `@tums.does` | The class of a structure | How it is written, and what it does |
| `@tums.title`, `@tums.summary` | A class with a page of its own | The title and the summary of the page |

The rest comes from the code itself: which effects, events, properties and words there are, the side an effect works on, and the loaders an event is on. An error needs a heading in the comment of `ScriptError`.

Run it after changing any of them:

```bash
./scripts/generate.sh
```"""
    page("reference/index", "Reference", "Every effect, event, property, word and error, and the Java API", body)


main()
