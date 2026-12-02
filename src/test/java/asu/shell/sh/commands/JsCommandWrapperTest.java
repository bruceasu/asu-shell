package asu.shell.sh.commands;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;

public class JsCommandWrapperTest {
    @Test
    public void scriptsAcceptNoArgumentsInBothExecutionModes() throws Exception {
        Path script = Files.createTempFile("asu-shell-test-", ".js");
        try {
            String source = "function getCmd() { return {"
                    + "getName: function() { return 'test'; },"
                    + "execute: function(args) { if (args.size() !== 0) throw 'unexpected args'; },"
                    + "executeBg: function(args) { this.execute(args); } }; }";
            Files.write(script, source.getBytes(StandardCharsets.UTF_8));
            JsCommandWrapper command = new JsCommandWrapper(script.toString());
            command.execute((String[]) null);
            command.executeBg((String[]) null);
            command.execute();
        } finally {
            Files.deleteIfExists(script);
        }
    }
}
