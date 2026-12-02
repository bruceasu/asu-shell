package asu.shell.sh;

import java.io.IOException;
import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;
import org.junit.Test;
import static org.junit.Assert.*;

public class RegisterCommandTest {
    @Test
    public void builtinsRemainAvailableWithoutPackageDirectoryResources() {
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        ClassLoader nestedJarLoader = new ClassLoader(original) {
            @Override
            public Enumeration<URL> getResources(String name) throws IOException {
                if (name.equals("asu/shell/sh/commands")) {
                    return Collections.enumeration(Collections.<URL>emptyList());
                }
                return super.getResources(name);
            }
        };
        try {
            thread.setContextClassLoader(nestedJarLoader);
            RegisterCommand.reload();
            assertTrue(RegisterCommand.getCommand("help") instanceof asu.shell.sh.commands.Help);
            assertTrue(RegisterCommand.getCommand("history") instanceof asu.shell.sh.commands.History);
            assertTrue(RegisterCommand.getCommand("jobs") instanceof asu.shell.sh.commands.Jobs);
            assertTrue(RegisterCommand.getCommand("killjob") instanceof asu.shell.sh.commands.Kill);
            assertTrue(RegisterCommand.getCommand("native2ascii")
                    instanceof asu.shell.sh.commands.Native2ascii);
            assertNotNull(RegisterCommand.getCommand("t2s"));
            assertNotNull(RegisterCommand.getCommand("reload"));
            assertNotNull(RegisterCommand.getCommand("gc"));
            assertNotNull(RegisterCommand.getCommand("exit"));
            assertNotNull(RegisterCommand.getCommand("ls"));
        } finally {
            thread.setContextClassLoader(original);
        }
    }
}
