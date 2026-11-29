package ar.edu.utn.frc.tup.piii.configs;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class, method, or constructor as excluded from JaCoCo code-coverage reports.
 *
 * <p>JaCoCo 0.8.x auto-excludes annotated elements whose simple annotation name contains
 * the substring {@code Generated}. This annotation satisfies that contract while being
 * semantically meaningful: elements annotated here are either impossible to test
 * (e.g. {@code main()} entry point) or test-irrelevant (e.g. SPA catch-all resource resolver).
 *
 * <p>Usage:
 * <pre>{@code
 * @ExcludeFromJacocoGeneratedReport
 * public static void main(String[] args) { ... }
 * }</pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface ExcludeFromJacocoGeneratedReport {
}
