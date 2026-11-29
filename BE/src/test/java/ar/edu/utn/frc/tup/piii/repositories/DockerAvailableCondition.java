package ar.edu.utn.frc.tup.piii.repositories;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * JUnit 5 ExecutionCondition that skips tests when Docker is not available.
 * <p>
 * Runs during test discovery phase, BEFORE Spring Boot loads the ApplicationContext,
 * preventing context loading failures when Docker Desktop is not running.
 */
public class DockerAvailableCondition implements ExecutionCondition {

    private static final String DOCKER_CMD = "docker";
    private static final String DOCKER_INFO_ARG = "info";

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        if (isDockerAvailable()) {
            return ConditionEvaluationResult.enabled("Docker Desktop is running");
        }
        return ConditionEvaluationResult.disabled(
                "Docker Desktop is not running. Skipping integration test. "
                        + "Start Docker Desktop and try again.");
    }

    private static boolean isDockerAvailable() {
        try {
            Process process = new ProcessBuilder(DOCKER_CMD, DOCKER_INFO_ARG)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            if (finished) {
                return process.exitValue() == 0;
            }
            // Timeout — Docker CLI hung, assume not available
            process.destroyForcibly();
            return false;
        } catch (IOException e) {
            // docker command not found in PATH
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
