package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;

import java.util.List;

public class DamageCalculator {

    public int calculate(PokemonCard attacker, PokemonCard defender, int baseDamage) {
        return calculate(attacker, defender, baseDamage, 2);
    }

    /** G28 (Ancient Way): like {@link #calculate} but with a custom Weakness multiplier. */
    public int calculate(PokemonCard attacker, PokemonCard defender, int baseDamage, int weaknessMultiplier) {
        int damage = Math.max(0, baseDamage);
        if (hasWeakness(attacker, defender)) {
            damage *= weaknessMultiplier;
        }
        WeaknessResistance resistance = matchingResistance(attacker, defender);
        if (resistance != null) {
            damage = Math.max(0, damage - resistanceAmount(resistance));
        }
        return damage;
    }

    /** Like {@link #calculate} but skips Weakness (used by Shadow Circle stadium effect). */
    public int calculateNoWeakness(PokemonCard attacker, PokemonCard defender, int baseDamage) {
        int damage = Math.max(0, baseDamage);
        WeaknessResistance resistance = matchingResistance(attacker, defender);
        if (resistance != null) {
            damage = Math.max(0, damage - resistanceAmount(resistance));
        }
        return damage;
    }

    /** Like {@link #calculate} but skips Resistance (used by Shadow Punch-style attacks). */
    public int calculateNoResistance(PokemonCard attacker, PokemonCard defender, int baseDamage) {
        return calculateNoResistance(attacker, defender, baseDamage, 2);
    }

    /** G28 (Ancient Way): like {@link #calculateNoResistance} but with a custom Weakness multiplier. */
    public int calculateNoResistance(PokemonCard attacker, PokemonCard defender, int baseDamage, int weaknessMultiplier) {
        int damage = Math.max(0, baseDamage);
        if (hasWeakness(attacker, defender)) {
            damage *= weaknessMultiplier;
        }
        return damage;
    }

    private boolean hasWeakness(PokemonCard attacker, PokemonCard defender) {
        return matchingModifier(attacker, defender == null ? null : defender.getWeaknesses()) != null;
    }

    private WeaknessResistance matchingResistance(PokemonCard attacker, PokemonCard defender) {
        return matchingModifier(attacker, defender == null ? null : defender.getResistances());
    }

    private WeaknessResistance matchingModifier(PokemonCard attacker, List<WeaknessResistance> modifiers) {
        if (attacker == null || attacker.getTypes() == null || attacker.getTypes().isEmpty()
                || modifiers == null || modifiers.isEmpty()) {
            return null;
        }
        String attackerType = attacker.getTypes().get(0);
        return modifiers.stream().filter(modifier -> attackerType.equals(modifier.getType())).findFirst().orElse(null);
    }

    /** Parses the printed resistance amount (e.g. {@code "-30"} -> {@code 30}); defaults to 20 if absent/unparseable. */
    private int resistanceAmount(WeaknessResistance modifier) {
        String value = modifier.getValue();
        if (value == null) {
            return 20;
        }
        String digits = value.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 20 : Integer.parseInt(digits);
    }
}
