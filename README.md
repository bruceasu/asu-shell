# asu-shell

A Java interactive command environment with a terminal interface and an optional
Swing console. It combines built-in Java commands, JavaScript commands, local
scripts, and external executables.

## Build

Use **JDK 8** and Maven 3, with `JAVA_HOME` pointing to the JDK. The code uses
Java 8 security-manager APIs and the bundled JavaScript engine; newer JDKs are
not supported by this build.

Two project-specific snapshot dependencies must be available in your local Maven
repository or a configured Maven repository:

- `me.asu:asu-util:1.0.3-SNAPSHOT`
- `me.asu:asu-runner:1.0.0-SNAPSHOT`

Build/install those versions from their respective projects if Maven cannot
resolve them. Keep the included `lib/quaqua.jar` and
`lib/weblaf-complete-1.29.jar` files in place; the POM references them directly.

```sh
mvn test
mvn package
```

The tests cover command parsing, line input and EOF, background job lifecycle,
history retention, and JavaScript invocation without arguments.

## Run

Run from the repository directory so that command discovery can find `script/`,
`shell/`, and, on Windows, `linuxtools/`.

```sh
java -jar target/asu-shell-1.0-SNAPSHOT.one-jar.jar
java -jar target/asu-shell-1.0-SNAPSHOT.one-jar.jar --gui
java -jar target/asu-shell-1.0-SNAPSHOT.one-jar.jar --help
```

On Windows, the external-command dependency also expects a home directory
containing `bin/winutils.exe`. Point it at the included `tools/` directory using
an absolute path (replace the example path with your checkout):

```sh
java -Dmy.home.dir="D:/projects/asu-shell/tools" -jar target/asu-shell-1.0-SNAPSHOT.one-jar.jar
```

`-g` selects the GUI; `-h` or `-u` prints startup help. The GUI requires a desktop
session. Type `exit` or `quit` to end the session. Terminal input also exits on
EOF, including after the last command in redirected input.

## Commands

| Command | Purpose |
| --- | --- |
| `help` / `help command` | List registered commands or show command-specific usage. |
| `history [n]` | Print the last `n` foreground commands, or all retained commands. |
| `jobs` | List background jobs; completed jobs are shown once and removed. |
| `killjob id ...` | Request interruption of the jobs identified by `jobs`. |
| `reload` | Rediscover Java, JavaScript, and filesystem commands. |
| `native2ascii -s "text"` | Convert non-ASCII text to Unicode escapes; add `-r` to reverse. |
| `t2s "繁體中文"` | Convert traditional Chinese characters to simplified Chinese. |
| `gc` | Request JVM garbage collection. |
| `ls` | Invoke the external directory-listing program. |
| `clear` | Clear the Swing console when using the GUI. |
| `exit` / `quit` | End the session. |

Unknown command names are passed to the external command executor. External
programs must be installed and executable on the host platform. The files under
`linuxtools/` are Windows programs.

Arguments are separated by whitespace. Double quotes preserve whitespace and
empty arguments, and quoted fragments can be joined to unquoted text:

```text
echo "hello world" ""
echo --name="a b.txt"
echo "a quoted &"
echo literal\&
```

Recognized escapes are `\\`, `\"`, `\t`, `\n`, `\&`, and a backslash followed by
whitespace. Other backslash sequences and a trailing backslash stay literal.
For Windows paths, use forward slashes or double every backslash, for example
`"C:/temp/file.txt"` or `"C:\\temp\\file.txt"`, so `\t` and `\n` are not interpreted
as control characters. Single quotes have no special meaning.

An unquoted, unescaped trailing `&` runs a command in the background:

```text
echo "background message" &
jobs
killjob 42
```

Replace `42` with an ID reported by `jobs`. Cancellation is cooperative: commands
must respond to thread interruption, and termination of external processes depends
on the executor. A job that is still running remains listed after an interruption
request. Background external-command output is discarded; Java and JavaScript
commands control their own output.

The parser does not implement pipes, redirection, variable expansion, or compound
shell expressions. Use an explicit platform shell or a script when needed.
Malformed quotes or an empty background command report an error and leave the
session running.

## Add commands

- Java: extend `asu.shell.sh.commands.Command` in the
  `asu.shell.sh.commands` package and annotate the class with `@Cmd("name")`.
  Add the class to the built-in list in `RegisterCommand.initJavaCommands()`
  when distributing it in One-Jar, whose loader does not enumerate package
  directories. Ordinary classpath execution also scans the package.
- JavaScript: place a `.js` file in `script/`. It must define `getCmd()` returning
  an object with `getName()`, `execute(args)`, `executeBg(args)`, and `usage()`.
  Arguments arrive as a Java list. See `script/echo.js`.
- External scripts: place `.sh` or `.bat` files in `shell/`. Their filename
  without the extension becomes the command name; execution requires a suitable
  host interpreter or executable setup.

Discovery runs in this order: Java commands, JavaScript, `shell/`, then Windows
`linuxtools/`. Later registrations replace earlier commands with the same name;
for example, the Windows `echo.exe` replaces the sample JavaScript `echo`.
`reload` reruns discovery but does not reload already loaded Java classes.

## Configuration

Set JVM properties before `-jar`:

```sh
java -Dasu.shell.page=false -Dasu.shell.history_size=200 -jar target/asu-shell-1.0-SNAPSHOT.one-jar.jar
```

| Property | Default | Purpose |
| --- | --- | --- |
| `asu.shell.prompt` | `asu-toolkits >  ` | Terminal prompt. |
| `asu.shell.page` | `true` | Pause paged built-in output for Enter; disabled in GUI mode. |
| `asu.shell.lines` | `25` | Page height, including the continuation prompt. |
| `asu.shell.history_size` | `100` | Maximum retained commands; zero disables retention. |

Disable paging for redirected input. History is kept in memory for the current
session; it is not saved to disk.
