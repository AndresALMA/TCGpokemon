package ar.edu.utn.frc.tup.piii.engine.rules;

/**
 * The plan v3 specifies a static {@code ok()} factory, but the record's
 * auto-generated {@code boolean ok()} accessor makes that conflict at compile
 * time. The factory is named {@code success()} instead; {@code result.ok()}
 * still works as the boolean accessor per the plan.
 */
public record ValidationResult(boolean ok, String reason) {

    public static ValidationResult success() {
        return new ValidationResult(true, null);
    }

    public static ValidationResult fail(String reason) {
        return new ValidationResult(false, reason);
    }
}
