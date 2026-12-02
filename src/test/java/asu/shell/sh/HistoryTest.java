package asu.shell.sh;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

public class HistoryTest {
    private final String oldLimit = System.getProperty("asu.shell.history_size");

    @After
    public void restoreLimit() {
        if (oldLimit == null) {
            System.clearProperty("asu.shell.history_size");
        } else {
            System.setProperty("asu.shell.history_size", oldLimit);
        }
    }

    @Test
    public void returnsOnlyRetainedCommandsAfterTrimming() {
        System.setProperty("asu.shell.history_size", "2");
        History history = new History();
        history.record("first");
        history.record("second");
        history.record("third");
        assertArrayEquals(new String[]{"second", "third"}, history.getHistArray());
        assertNull(history.commandLine(0));
        assertEquals(2, history.lastCommandId());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        history.printLast(0, new PrintStream(output));
        assertEquals("1: second" + System.lineSeparator() + "2: third"
                + System.lineSeparator(), output.toString());
    }

    @Test
    public void zeroOrNegativeLimitKeepsNoRecords() {
        for (String limit : new String[]{"0", "-1"}) {
            System.setProperty("asu.shell.history_size", limit);
            History history = new History();
            history.record("command");
            assertArrayEquals(new String[0], history.getHistArray());
        }
    }

    @Test
    public void usesDefaultLimitWithoutEnvironmentInitialization() {
        System.clearProperty("asu.shell.history_size");
        History history = new History();
        for (int i = 0; i < 101; i++) {
            history.record("command " + i);
        }
        assertEquals(100, history.getHistArray().length);
        assertEquals("command 1", history.getHistArray()[0]);
    }
}
