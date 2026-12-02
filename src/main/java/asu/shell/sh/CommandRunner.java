package asu.shell.sh;

import asu.shell.sh.commands.Command;
import asu.shell.sh.commands.ShellCommandWrapper;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CommandRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandRunner.class);

    private final String commandLine;

    private String cmd;

    private String[] cmdOpts = new String[0];

    private boolean bg;

    private ThreadRunner runner;

    private Map context = new HashMap();

    public void addContext(Map m) {
        if (m == null) {
            return;
        }
        context.putAll(m);
    }

    public void addContext(String key, Object value) {
        getContext().put(key, value);
    }

    public Map getContext() {
        return context;
    }

    public void setContext(Map context) {
        this.context = context;
    }

    public class ThreadRunner extends Thread {

        private volatile boolean cancelled;

        @Override
        public void run() {
            if (cancelled) {
                return;
            }
            try {
                executeBg();
            } catch (InterruptedException e) {
                interrupt();
            } catch (Throwable t) {
                LOGGER.error("", t);
            }
        }

        public void kill() {
            cancelled = true;
            interrupt();
        }
    }

    public synchronized Thread getThread() {
        if (runner == null) {
            runner = new ThreadRunner();
        }
        return runner;
    }

    public synchronized void kill() {
        ((ThreadRunner) getThread()).kill();
    }

    public boolean isBg() {
        return bg;
    }

    public void setBg(boolean bg) {
        this.bg = bg;
    }

    public CommandRunner(String cmd) {
        this.commandLine = cmd;
        praseCmd();
    }

    public String getCommandLine() {
        return commandLine;
    }

    public void execute() throws Exception {
        Command cmd = getCommand();
        if (cmd != null) {
            History.getInstance().record(commandLine);
            cmd.addContext(getContext());
            cmd.execute(cmdOpts);
        }
    }

    public void executeBg() throws Exception {
        Command cmd = getCommand();
        if (cmd != null) {
            cmd.addContext(getContext());
            cmd.executeBg(cmdOpts);
        }
    }

    protected Command getCommand() {
        if (this.cmd == null) {
            return null;
        }
        // to find the Command
        // find it at register first
        Command cmd = RegisterCommand.getCommand(this.cmd);
        if (cmd != null) {
            return cmd;
        }
        // consider as a shell cmd
        return new ShellCommandWrapper(this.cmd);
    }

    protected void praseCmd() {
        String cl = getCommandLine();
        if (cl == null || cl.trim().isEmpty()) {
            return;
        }

        int last = cl.length() - 1;
        while (last >= 0 && Character.isWhitespace(cl.charAt(last))) {
            last--;
        }
        boolean quoted = false;
        for (int i = 0; i <= last; i++) {
            char ch = cl.charAt(i);
            if (ch == '\\') {
                i++;
            } else if (ch == '"') {
                quoted = !quoted;
            } else if (ch == '&' && i == last && !quoted) {
                bg = true;
                cl = cl.substring(0, last);
            }
        }

        String[] opts = parse(cl);
        if (opts.length == 0 || opts[0].isEmpty()) {
            throw new IllegalArgumentException("Missing command name");
        }
        cmd = opts[0];
        cmdOpts = new String[opts.length - 1];
        System.arraycopy(opts, 1, cmdOpts, 0, cmdOpts.length);
    }

    /** Splits arguments, preserving empty quotes and adjoining quoted fragments. */
    String[] parse(String line) {
        if (line == null) {
            return new String[0];
        }
        List<String> tokens = new LinkedList<>();
        StringBuilder buffer = new StringBuilder();
        boolean quoted = false;
        boolean started = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '\\') {
                started = true;
                if (i + 1 < line.length()) {
                    char next = line.charAt(i + 1);
                    if (next == 't' || next == 'n') {
                        buffer.append(next == 't' ? '\t' : '\n');
                        i++;
                    } else if (next == '\\' || next == '"' || next == '&'
                            || Character.isWhitespace(next)) {
                        buffer.append(next);
                        i++;
                    } else {
                        // Unknown escapes (including Windows path separators) stay literal.
                        buffer.append(ch);
                    }
                } else {
                    buffer.append(ch);
                }
            } else if (ch == '"') {
                quoted = !quoted;
                started = true;
            } else if (Character.isWhitespace(ch) && !quoted) {
                if (started) {
                    tokens.add(buffer.toString());
                    buffer.setLength(0);
                    started = false;
                }
            } else {
                buffer.append(ch);
                started = true;
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unterminated double quote");
        }
        if (started) {
            tokens.add(buffer.toString());
        }
        return tokens.toArray(new String[0]);
    }
}
