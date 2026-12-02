package asu.shell;

import static asu.shell.sh.util.EnvManager.ASU_SHELL_COLUMNS;
import static asu.shell.sh.util.EnvManager.ASU_SHELL_LINES;
import static asu.shell.sh.util.EnvManager.ASU_SHELL_PAGE;

import asu.shell.gui.GuiConsole;
import asu.shell.sh.AsuShellSecurityManager;
import asu.shell.sh.CommandRunner;
import asu.shell.sh.Jobs;
import asu.shell.sh.util.EnvManager;
import asu.shell.sh.util.Util;
import java.awt.EventQueue;
import java.io.File;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.commons.cli.*;
import org.apache.commons.lang.StringUtils;
import me.asu.util.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    class Exitcall implements Runnable {
        @Override
        public void run() {
            exit(0);
        }
    }



    private static AsuShellSecurityManager security_manager = (AsuShellSecurityManager) EnvManager
            .getContextValue("security_manager");
    ;

    public static void exit(int i) {
        security_manager.okToExit();
        System.exit(i);
    }

    public static void main(String[] args) {
        Main main = new Main();
        main.parseCmdLine(args);
        try {
            main.initialize();
        } catch (Exception e) {
            LOGGER.error("", e);
            exit(1);
            return;
        }
        try {
            main.mainLoop();
            exit(0);
        } catch (IOException e) {
            e.printStackTrace();
            exit(1);
        }

    }

    private String startPath = "";

    private GuiConsole guiConsole;

    private boolean useGUI = false;

    private boolean skipLineFeed;

    public void initialize() throws Exception {
        if (useGUI) {
            guiConsole = new GuiConsole();
            guiConsole.setExitCall(new Exitcall());
            // console.setVisible(true);
            EnvManager.addContext("console", guiConsole);
            Util.systemProperty(ASU_SHELL_PAGE, "false", false);
            Util.systemProperty(ASU_SHELL_COLUMNS, "120", true);
            Util.systemProperty(ASU_SHELL_LINES, "30", true);
        }

    }

    void mainLoop() throws IOException {
        if (useGUI) {
            EventQueue.invokeLater(() -> guiConsole.setVisible(true));

        }
        while (true) {
            if (!useGUI) {
                prompt();
            }
            String cmd = readCommandLine();
            if (cmd == null) {
                return;
            }
            String trimmed = StringUtils.strip(cmd);
            if ("exit".equalsIgnoreCase(trimmed) || "quit".equalsIgnoreCase(trimmed)) {
                return;
            }
            if (useGUI && "clear".equalsIgnoreCase(trimmed)) {
                guiConsole.clear();
                continue;
            }

            try {
                CommandRunner commandRunner = parseCmd(cmd);
                if (commandRunner.isBg()) {
                    Jobs.getInstance().add(commandRunner);
                } else {
                    commandRunner.execute();
                }
            } catch (Exception e) {
                System.err.println(e.getMessage());
                LOGGER.error("Command failed", e);
            }
        }
    }

    private void parseCmdLine(String[] args) {
        // 启动命令行参数处理
        File f = new File(".");
        startPath = f.getAbsolutePath();
        EnvManager.addContext("startPath", startPath);
        EnvManager.addContext("cmdline_args", args);

        Options opt = new Options();
        opt.addOption("h", "help", false, "显示帮助信息。");
        opt.addOption("u", "usage", false, "显示帮助信息。");
        opt.addOption("g", "gui", false, "使用控制台版。");
        // opt.addOption("dsn", true, "The data source to use");
        DefaultParser parser = new DefaultParser();
        CommandLine cl;
        try {
            cl = parser.parse(opt, args);
            if (cl.hasOption('h') || cl.hasOption('u')) {
                HelpFormatter help = new HelpFormatter();
                help.setSyntaxPrefix("使用方法：");
                help.printHelp(" java " + this.getClass().getName() + " [options] ", Strings.dup(
                        '=', 60), opt, Strings.dup('-', 60));
                exit(0);
            }
            if (cl.hasOption('g')) {
                useGUI = true;
            }
        } catch (ParseException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        EnvManager.addContext("useGUI", useGUI);
    }

    private CommandRunner parseCmd(String cmd) {
        // TODO: 分析命令。
        return new CommandRunner(cmd);
    }

    private void prompt() {
        System.out.print(EnvManager.getContextValue("asu.shell.prompt"));
    }

    String readCommandLine() throws IOException {
        String str;
        while ((str = readline()) != null) {
            if (!str.trim().isEmpty()) {
                return str;
            }
        }
        return null;
    }

    private String readline() throws IOException {
        // Do not read ahead: commands and the pager also consume System.in.
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int ch;
        while ((ch = System.in.read()) != -1) {
            if (skipLineFeed) {
                skipLineFeed = false;
                if (ch == '\n') {
                    continue;
                }
            }
            if (ch == '\r' || ch == '\n') {
                skipLineFeed = ch == '\r';
                return line.toString();
            }
            line.write(ch);
        }
        return line.size() == 0 ? null : line.toString();
    }

}
