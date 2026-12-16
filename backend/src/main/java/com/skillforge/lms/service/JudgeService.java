package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.JudgeResultResponse;
import com.skillforge.lms.entity.TestCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Автопроверка Java-кода: компиляция (javac) + запуск (java) по тест-кейсам с таймаутами.
 *
 * Два режима (app.judge.mode):
 *  - container — изолированный sandbox: каждый шаг в одноразовом контейнере
 *                (без сети, read-only ФС, лимиты памяти/PID, cap-drop ALL, не-root);
 *  - local     — процессы javac/java на хосте приложения (только dev/test, требует app.judge.allow-local=true).
 * Код студента должен объявлять public class Main с методом main(String[] args).
 */
@Slf4j
@Service
public class JudgeService {

    private static final String IMAGE = "docker.io/library/eclipse-temurin:21-jdk-jammy";
    private static final List<String> HARDENING = List.of(
            "--rm", "-i", "--network=none", "--read-only",
            "--tmpfs=/tmp:rw,noexec,nosuid,size=64m",
            "--memory=256m", "--pids-limit=64",
            "--cap-drop=ALL", "--security-opt=no-new-privileges",
            "--user=65534:65534");

    /** Максимум символов вывода программы, читаемых в память (защита от stdout-бомбы). */
    private static final int MAX_RUN_OUTPUT_CHARS = 100_000;
    /** Максимум символов вывода компилятора, возвращаемых студенту. */
    private static final int MAX_COMPILE_OUTPUT_CHARS = 8_000;
    private static final String TRUNCATED_MARK = "\n…(вывод обрезан)";

    private final boolean containerMode;
    private final String runtime;
    private final int compileTimeoutSeconds;
    private final int runTimeoutSeconds;

    // Old-style two-arg constructor for backward compatibility (used in unit tests): local + allow-local
    public JudgeService(int compileTimeoutSeconds, int runTimeoutSeconds) {
        this("local", "podman", true, compileTimeoutSeconds, runTimeoutSeconds);
    }

    @Autowired
    public JudgeService(@Value("${app.judge.mode:container}") String mode,
                        @Value("${app.judge.container-runtime:podman}") String runtime,
                        @Value("${app.judge.allow-local:false}") boolean allowLocal,
                        @Value("${app.judge.compile-timeout-seconds:30}") int compileTimeoutSeconds,
                        @Value("${app.judge.run-timeout-seconds:10}") int runTimeoutSeconds) {
        this.containerMode = "container".equalsIgnoreCase(mode);
        if (!this.containerMode && !allowLocal) {
            throw new IllegalStateException(
                    "Режим app.judge.mode=local запрещён: код студентов исполнялся бы на хосте без изоляции. "
                            + "Используйте container или явно задайте APP_JUDGE_ALLOW_LOCAL=true (только dev/test)");
        }
        this.runtime = runtime;
        this.compileTimeoutSeconds = compileTimeoutSeconds;
        this.runTimeoutSeconds = runTimeoutSeconds;
    }

    public JudgeResultResponse judge(String code, List<TestCase> tests) {
        if (tests.isEmpty()) {
            throw new IllegalArgumentException("У задания нет тест-кейсов");
        }
        Path dir;
        try {
            dir = Files.createTempDirectory("sf-judge-");
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось создать временную директорию", e);
        }
        try {
            return judgeIn(dir, code, tests);
        } finally {
            deleteRecursively(dir);
        }
    }

    private JudgeResultResponse judgeIn(Path dir, String code, List<TestCase> tests) {
        try {
            Files.writeString(dir.resolve("Main.java"), code, StandardCharsets.UTF_8);
            if (containerMode) {
                // Контейнер работает под uid nobody (65534):
                //  - сам каталог и исходник читает (755/644), хост не world-writable;
                //  - писать .class контейнер может только в подкаталог classes (777).
                Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwxr-xr-x"));
                Files.setPosixFilePermissions(dir.resolve("Main.java"),
                        PosixFilePermissions.fromString("rw-r--r--"));
                Path classes = Files.createDirectories(dir.resolve("classes"));
                Files.setPosixFilePermissions(classes, PosixFilePermissions.fromString("rwxrwxrwx"));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось записать код студента", e);
        }

        String compileName = containerMode ? containerName() : null;
        ProcResult compile = runProcess(dir, compileCommand(compileName), null,
                compileTimeoutSeconds, MAX_COMPILE_OUTPUT_CHARS, compileName);
        if (!compile.finished()) {
            return JudgeResultResponse.compileError(tests.size(), "Компиляция превысила таймаут");
        }
        if (compile.exitCode() != 0) {
            return JudgeResultResponse.compileError(tests.size(), trimOutput(compile.output()));
        }

        List<JudgeResultResponse.TestResult> results = new ArrayList<>();
        int passed = 0;
        int index = 0;
        for (TestCase tc : tests) {
            String runName = containerMode ? containerName() : null;
            ProcResult run = runProcess(dir, runCommand(runName), tc.getInputData(),
                    runTimeoutSeconds, MAX_RUN_OUTPUT_CHARS, runName);
            boolean ok;
            String actual;
            if (!run.finished()) {
                ok = false;
                actual = "<таймаут>";
            } else if (run.exitCode() != 0) {
                ok = false;
                actual = "<ошибка выполнения: exit " + run.exitCode() + ">";
            } else {
                actual = trimOutput(run.output());
                ok = normalize(actual).equals(normalize(tc.getExpectedOutput()));
            }
            if (ok) passed++;
            boolean hidden = Boolean.TRUE.equals(tc.getIsHidden());
            results.add(new JudgeResultResponse.TestResult(index++, ok,
                    hidden ? null : tc.getExpectedOutput(), hidden ? null : actual, hidden));
        }
        return new JudgeResultResponse(passed, tests.size(), null, results);
    }

    private List<String> compileCommand(String containerName) {
        if (!containerMode) {
            return List.of("javac", "-encoding", "UTF-8", "Main.java");
        }
        // timeout внутри контейнера гарантированно убивает javac даже если клиент podman отвалится
        return containerized(containerName,
                "mkdir -p /work/classes && exec timeout " + compileTimeoutSeconds
                        + "s javac -encoding UTF-8 -Xmaxerrs 50 Main.java -d /work/classes");
    }

    private List<String> runCommand(String containerName) {
        if (!containerMode) {
            return List.of("java", "Main");
        }
        return containerized(containerName,
                "exec timeout " + runTimeoutSeconds + "s java -cp /work/classes Main");
    }

    private static String containerName() {
        return "sf-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** Оборачивает shell-команду в одноразовый контейнер с жёсткими ограничениями. */
    private List<String> containerized(String name, String shellCommand) {
        List<String> cmd = new ArrayList<>();
        cmd.add(runtime);
        cmd.add("run");
        cmd.add("--name");
        cmd.add(name);
        cmd.addAll(HARDENING);
        // workdir монтируется rw (компиляция пишет .class в /work/classes); :z — SELinux-метка
        cmd.add("-v");
        cmd.add("__DIR__");
        cmd.add("--workdir=/work");
        cmd.add(IMAGE);
        cmd.add("sh");
        cmd.add("-c");
        cmd.add(shellCommand);
        return cmd;
    }

    private record ProcResult(boolean finished, int exitCode, String output) {}

    /**
     * Запускает процесс, читает stdout (с лимитом) и пишет stdin в отдельных потоках,
     * чтобы не блокироваться на pipe-буфере. Возвращает finished=false при таймауте.
     */
    private ProcResult runProcess(Path workDir, List<String> rawCommand, String stdin,
                                  int timeoutSeconds, int outputLimit, String containerName) {
        List<String> command = new ArrayList<>(rawCommand.size());
        for (String part : rawCommand) {
            command.add("__DIR__".equals(part) ? workDir.toAbsolutePath().toString() + ":/work:z" : part);
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(workDir.toFile());
            pb.redirectErrorStream(true);
            Process p = pb.start();

            final String[] outRef = new String[1];
            Thread reader = new Thread(() -> outRef[0] = readLimited(p.getInputStream(), outputLimit),
                    "sf-judge-out");
            reader.setDaemon(true);
            reader.start();

            Thread writer = new Thread(() -> {
                try (OutputStream os = p.getOutputStream()) {
                    if (stdin != null) {
                        os.write(stdin.getBytes(StandardCharsets.UTF_8));
                    }
                } catch (IOException ignored) {
                }
            }, "sf-judge-in");
            writer.setDaemon(true);
            writer.start();

            boolean finished = p.waitFor(containerMode ? (long) timeoutSeconds + 15 : (long) timeoutSeconds,
                    TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                cleanupContainer(containerName);
            }
            reader.join(5_000);
            String output = outRef[0] == null ? "" : outRef[0];
            return new ProcResult(finished, finished ? p.exitValue() : -1, output);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            cleanupContainer(containerName);
            return new ProcResult(false, -1, "");
        }
    }

    /** Читает поток не более maxChars символов; при превышении обрезает и добавляет маркер. */
    private static String readLimited(java.io.InputStream in, int maxChars) {
        StringBuilder sb = new StringBuilder();
        boolean truncated = false;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int n;
            while ((n = reader.read(buf)) != -1) {
                int remaining = maxChars - sb.length();
                if (remaining <= 0) {
                    truncated = true;
                    break;
                }
                if (n > remaining) {
                    sb.append(buf, 0, remaining);
                    truncated = true;
                    break;
                }
                sb.append(buf, 0, n);
            }
        } catch (IOException ignored) {
        }
        if (truncated) {
            sb.append(TRUNCATED_MARK);
        }
        return sb.toString();
    }

    /** Best-effort удаление контейнера, оставшегося после убитого клиента podman. */
    private void cleanupContainer(String name) {
        if (!containerMode || name == null) {
            return;
        }
        try {
            Process p = new ProcessBuilder(runtime, "rm", "-f", name)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            p.waitFor(10, TimeUnit.SECONDS);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("Не удалось удалить контейнер судьи {}", name);
        }
    }

    private static String normalize(String s) {
        if (s == null) return "";
        String[] lines = s.replace("\r\n", "\n").split("\n");
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            String t = line.stripTrailing();
            if (!t.isBlank()) sb.append(t).append('\n');
        }
        return sb.toString().stripTrailing();
    }

    private static String trimOutput(String s) {
        return s == null ? "" : s.strip();
    }

    private static void deleteRecursively(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {}
    }
}
