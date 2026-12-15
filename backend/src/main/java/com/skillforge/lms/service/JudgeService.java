package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.JudgeResultResponse;
import com.skillforge.lms.entity.TestCase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Автопроверка Java-кода: компиляция (javac) + запуск (java) по тест-кейсам с таймаутами.
 *
 * Два режима (app.judge.mode):
 *  - local     — процессы javac/java на хосте приложения (для разработки);
 *  - container — изолированный sandbox: каждый шаг в одноразовом контейнере
 *                (без сети, read-only ФС, лимиты CPU/памяти/PID, cap-drop ALL, не-root).
 * Код студента должен объявлять public class Main с методом main(String[] args).
 */
@Service
public class JudgeService {

    private static final String IMAGE = "docker.io/library/eclipse-temurin:21-jdk-jammy";
    private static final List<String> HARDENING = List.of(
            "--rm", "-i", "--network=none", "--read-only",
            "--tmpfs=/tmp:rw,noexec,nosuid,size=64m",
            "--memory=256m", "--pids-limit=64",
            "--cap-drop=ALL", "--security-opt=no-new-privileges",
            "--user=65534:65534");

    private final boolean containerMode;
    private final String runtime;
    private final int compileTimeoutSeconds;
    private final int runTimeoutSeconds;

    // Old-style two-arg constructor for backward compatibility (used in unit tests)
    public JudgeService(int compileTimeoutSeconds, int runTimeoutSeconds) {
        this("local", "podman", compileTimeoutSeconds, runTimeoutSeconds);
    }

    @Autowired
    public JudgeService(@Value("${app.judge.mode:local}") String mode,
                        @Value("${app.judge.container-runtime:podman}") String runtime,
                        @Value("${app.judge.compile-timeout-seconds:30}") int compileTimeoutSeconds,
                        @Value("${app.judge.run-timeout-seconds:5}") int runTimeoutSeconds) {
        this.containerMode = "container".equalsIgnoreCase(mode);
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
                // контейнер работает под uid nobody (65534) — каталог должен быть доступен на чтение и запись
                Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwxrwxrwx"));
                Files.setPosixFilePermissions(dir.resolve("Main.java"),
                        PosixFilePermissions.fromString("rw-r--r--"));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось записать код студента", e);
        }

        Process compile = runProcess(dir, compileCommand(dir), null, compileTimeoutSeconds);
        if (compile == null) {
            return JudgeResultResponse.compileError(tests.size(), "Компиляция превысила таймаут");
        }
        if (compile.exitValue() != 0) {
            return JudgeResultResponse.compileError(tests.size(),
                    trimOutput(compile.inputReader().lines().limit(30).reduce("", (a, b) -> a + b + "\n")));
        }

        List<JudgeResultResponse.TestResult> results = new ArrayList<>();
        int passed = 0;
        int index = 0;
        for (TestCase tc : tests) {
            Process run = runProcess(dir, runCommand(dir),
                    tc.getInputData(), runTimeoutSeconds);
            boolean ok;
            String actual;
            if (run == null) {
                ok = false;
                actual = "<таймаут>";
            } else if (run.exitValue() != 0) {
                ok = false;
                actual = "<ошибка выполнения: exit " + run.exitValue() + ">";
            } else {
                actual = trimOutput(run.inputReader().lines().reduce("", (a, b) -> a + b + "\n"));
                ok = normalize(actual).equals(normalize(tc.getExpectedOutput()));
            }
            if (ok) passed++;
            boolean hidden = Boolean.TRUE.equals(tc.getIsHidden());
            results.add(new JudgeResultResponse.TestResult(index++, ok,
                    hidden ? null : tc.getExpectedOutput(), hidden ? null : actual, hidden));
        }
        return new JudgeResultResponse(passed, tests.size(), null, results);
    }

    private List<String> compileCommand(Path dir) {
        return containerMode
                ? containerized(dir, "mkdir -p /work/classes && javac Main.java -d /work/classes")
                : List.of("javac", "Main.java");
    }

    private List<String> runCommand(Path dir) {
        return containerMode
                ? containerized(dir, "java -cp /work/classes Main")
                : List.of("java", "Main");
    }

    /** Оборачивает shell-команду в одноразовый контейнер с жёсткими ограничениями. */
    private List<String> containerized(Path dir, String shellCommand) {
        List<String> cmd = new ArrayList<>();
        cmd.add(runtime);
        cmd.add("run");
        cmd.addAll(HARDENING);
        // workdir монтируется rw (компиляция пишет .class в /work/classes); :z — SELinux-метка
        cmd.add("-v");
        cmd.add(dir.toAbsolutePath() + ":/work:z");
        cmd.add("--workdir=/work");
        cmd.add(IMAGE);
        cmd.add("sh");
        cmd.add("-c");
        cmd.add(shellCommand);
        return cmd;
    }

    /** Возвращает завершённый процесс или null при таймауте. */
    private Process runProcess(Path workDir, List<String> command, String stdin, int timeoutSeconds) {
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(workDir.toFile());
            pb.redirectErrorStream(true);
            Process p = pb.start();
            if (stdin != null) {
                p.getOutputStream().write(stdin.getBytes(StandardCharsets.UTF_8));
            }
            p.getOutputStream().close();
            if (!p.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return null;
            }
            return p;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return null;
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
