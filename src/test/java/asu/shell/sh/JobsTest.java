package asu.shell.sh;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import static org.junit.Assert.*;

public class JobsTest {
    @Test(timeout = 5000)
    public void tracksLiveWorkerAndInterruptsItInsteadOfCaller() throws Exception {
        Jobs jobs = new Jobs();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();
        CommandRunner runner = new CommandRunner("blocking &") {
            @Override
            public void executeBg() throws Exception {
                started.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    interrupted.set(true);
                    throw e;
                }
            }
        };
        try {
            jobs.add(runner);
            assertTrue(started.await(2, TimeUnit.SECONDS));
            assertTrue(runner.getThread().isAlive());
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            jobs.print(new PrintStream(output));
            assertFalse(output.toString().contains("done"));
            assertSame(runner, jobs.job(runner.getThread().getId()));
            jobs.kill(new int[]{(int) runner.getThread().getId()});
            assertFalse(Thread.currentThread().isInterrupted());
            runner.getThread().join(2000);
            assertFalse(runner.getThread().isAlive());
            assertTrue(interrupted.get());
            jobs.print(new PrintStream(output));
            assertNull(jobs.job(runner.getThread().getId()));
        } finally {
            release.countDown();
            runner.kill();
            Thread.interrupted();
            runner.getThread().join(2000);
        }
    }

    @Test(timeout = 5000)
    public void cancellationBeforeStartPreventsExecution() throws Exception {
        AtomicBoolean executed = new AtomicBoolean();
        CommandRunner runner = new CommandRunner("cancelled &") {
            @Override
            public void executeBg() {
                executed.set(true);
            }
        };
        runner.kill();
        runner.getThread().start();
        runner.getThread().join(2000);
        assertFalse(executed.get());
        assertFalse(Thread.currentThread().isInterrupted());
    }

    @Test(timeout = 5000)
    public void printsAndRemovesAllCompletedJobsInOnePass() throws Exception {
        Jobs jobs = new Jobs();
        for (int i = 0; i < 3; i++) {
            CommandRunner runner = new CommandRunner("job" + i) {
                @Override
                public void executeBg() { }
            };
            jobs.add(runner);
            runner.getThread().join(2000);
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        jobs.print(new PrintStream(output));
        for (int i = 0; i < 3; i++) {
            assertTrue(output.toString().contains("job" + i + " done"));
        }
        output.reset();
        jobs.print(new PrintStream(output));
        assertEquals("", output.toString());
    }
}
