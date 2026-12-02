package asu.shell;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

public class MainTest {
    private final InputStream originalIn = System.in;
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    @After
    public void restoreStreams() {
        System.setIn(originalIn);
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    private Main input(String text) {
        System.setIn(new ByteArrayInputStream(text.getBytes()));
        return new Main();
    }

    @Test(timeout = 2000)
    public void readsSeparateLinesAndStopsAtEof() throws Exception {
        Main main = input("\r\nfirst\r\nsecond\nthird\rfourth");
        assertEquals("first", main.readCommandLine());
        assertEquals("second", main.readCommandLine());
        assertEquals("third", main.readCommandLine());
        assertEquals("fourth", main.readCommandLine());
        assertNull(main.readCommandLine());
    }

    @Test(timeout = 2000)
    public void retainsLongAndMultibyteInput() throws Exception {
        String text = String.join("", java.util.Collections.nCopies(2048, "中文"));
        Main main = input(text + "\nnext\n");
        assertEquals(text, main.readCommandLine());
        assertEquals("next", main.readCommandLine());
    }

    @Test(timeout = 2000)
    public void doesNotConsumeInputNeededByCommands() throws Exception {
        Main main = input("command\npayload\n");
        assertEquals("command", main.readCommandLine());
        assertEquals('p', System.in.read());
    }

    @Test(timeout = 2000)
    public void mainLoopExitsOnEmptyOrWhitespaceOnlyInput() throws Exception {
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        input("").mainLoop();
        input(" \t\n\r\n").mainLoop();
    }

    @Test(timeout = 2000)
    public void malformedCommandDoesNotEndSession() throws Exception {
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        System.setErr(new PrintStream(errors));
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        Main main = input("&\nexit\nremaining\n");
        main.mainLoop();
        assertTrue(errors.toString().contains("Missing command name"));
        assertEquals("remaining", main.readCommandLine());
    }
}
