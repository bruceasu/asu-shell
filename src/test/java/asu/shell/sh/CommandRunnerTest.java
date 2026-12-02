package asu.shell.sh;

import asu.shell.sh.commands.Command;
import org.junit.Test;
import static org.junit.Assert.*;

public class CommandRunnerTest {
    private final CommandRunner parser = new CommandRunner(null);

    @Test
    public void preservesEmptyAndAdjacentQuotedArguments() {
        assertArrayEquals(new String[]{"echo", "", "--name=a b.txt", "prefixsuffix"},
                parser.parse("echo \"\" --name=\"a b.txt\" pre\"fix\"suffix"));
    }

    @Test
    public void consumesEachEscapeExactlyOnce() {
        assertArrayEquals(new String[]{"echo", "a b", "c d", "\t\n\"\\"},
                parser.parse("echo a\\ b \"c\\ d\" \\t\\n\\\"\\\\"));
    }

    @Test
    public void preservesUnknownEscapesAndTrailingBackslashes() {
        assertArrayEquals(new String[]{"echo", "C:\\work\\file", "tail\\"},
                parser.parse("echo C:\\work\\file tail\\"));
    }

    @Test
    public void acceptsEmptyInputAsNoTokens() {
        assertArrayEquals(new String[0], parser.parse(null));
        assertArrayEquals(new String[0], parser.parse(" \t "));
    }

    @Test
    public void onlyUnquotedUnescapedTrailingAmpersandStartsBackgroundJob() {
        assertTrue(new CommandRunner("echo hello & \t").isBg());
        assertFalse(new CommandRunner("echo \"&\"").isBg());
        assertFalse(new CommandRunner("echo \\&").isBg());
        assertFalse(new CommandRunner("echo & hello").isBg());
        assertArrayEquals(new String[]{"echo", "&"}, parser.parse("echo \\&"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsBareBackgroundMarker() {
        new CommandRunner("&");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnterminatedQuotes() {
        new CommandRunner("echo \"unfinished");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsEmptyCommandName() {
        new CommandRunner("\"\"");
    }

    @Test
    public void suppliesEmptyArgumentArrayForNoArgumentCommands() throws Exception {
        Command capture = new Command() {
            @Override
            public void execute(String... args) {
                assertNotNull(args);
                assertEquals(0, args.length);
            }
        };
        CommandRunner runner = new CommandRunner("capture") {
            @Override
            protected Command getCommand() {
                return capture;
            }
        };
        runner.execute();
        runner.executeBg();
    }

    @Test
    public void emptyCommandIsANoOp() throws Exception {
        new CommandRunner(null).execute();
        new CommandRunner("  ").executeBg();
    }
}
