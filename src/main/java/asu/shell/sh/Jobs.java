package asu.shell.sh;

import java.io.PrintStream;
import java.util.Enumeration;
import java.util.Vector;

public class Jobs {

    private static Jobs instance = new Jobs();

    private final Vector<CommandRunner> jobs = new Vector<CommandRunner>();

    public static Jobs getInstance() {
        return instance;
    }

    public synchronized void add(CommandRunner paramCommandRunner) {
        paramCommandRunner.getThread().start();
        this.jobs.addElement(paramCommandRunner);
    }

    public synchronized CommandRunner job(long paramInt) {
        Enumeration<CommandRunner> localEnumeration = this.jobs.elements();
        while (localEnumeration.hasMoreElements()) {
            CommandRunner localCommandRunner = localEnumeration.nextElement();

            if (localCommandRunner.getThread().getId() == paramInt) {
                return localCommandRunner;
            }
        }
        return null;
    }

    public synchronized void remove(CommandRunner paramCommandRunner) {
        if (paramCommandRunner != null) {
            this.jobs.removeElement(paramCommandRunner);
        }
    }

    public synchronized void print(PrintStream paramPrintStream) {
        for (CommandRunner localCommandRunner : jobs.toArray(new CommandRunner[0])) {
            boolean done = false;
            if (!localCommandRunner.getThread().isAlive()) {
                this.remove(localCommandRunner);
                done = true;
            }
            paramPrintStream.print(localCommandRunner.getThread().getId());
            paramPrintStream.print(": ");
            paramPrintStream.println(localCommandRunner.getCommandLine() + (done ? " done " : ""));

        }
    }

    public synchronized void kill(int[] paramArrayOfInt) {
        for (int i = 0; i < paramArrayOfInt.length; i++) {
            int j = paramArrayOfInt[i];
            CommandRunner localCommandRunner = find(j);
            if (localCommandRunner == null) {
                continue;
            }
            localCommandRunner.kill();
        }
    }

    private CommandRunner find(long paramInt) {
        Enumeration<CommandRunner> localEnumeration = this.jobs.elements();
        while (localEnumeration.hasMoreElements()) {
            CommandRunner localCommandRunner = localEnumeration.nextElement();

            if (localCommandRunner.getThread().getId() == paramInt) {
                return localCommandRunner;
            }
        }
        return null;
    }
}
