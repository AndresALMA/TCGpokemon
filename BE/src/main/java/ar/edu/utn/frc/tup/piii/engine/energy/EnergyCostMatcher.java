package ar.edu.utn.frc.tup.piii.engine.energy;

import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;

import java.util.ArrayList;
import java.util.List;

public class EnergyCostMatcher {

    private static final String COLORLESS = "Colorless";
    private static final String DOUBLE_COLORLESS = "Double Colorless Energy";
    private static final String RAINBOW = "Rainbow Energy";

    /**
     * G20 (Drifting Balloon): affordability check with up to {@code colorlessDiscount} Colorless
     * units removed from the cost before matching.
     */
    public boolean canAfford(List<Card> attachedEnergies, List<String> attackCost, int colorlessDiscount) {
        if (attackCost == null || colorlessDiscount <= 0) {
            return canAfford(attachedEnergies, attackCost);
        }
        List<String> reduced = new ArrayList<>(attackCost);
        for (int i = 0; i < colorlessDiscount && reduced.remove(COLORLESS); i++) {
            // each iteration removes one Colorless unit; stops early if none remain
        }
        return canAfford(attachedEnergies, reduced);
    }

    /**
     * G20 (Sticky Jail): returns the attack's printed cost plus one Colorless for each point of
     * {@code extraAttackCostNextTurn} currently active on the attacker. The printed list is never
     * mutated — a defensive copy is returned only when a surcharge applies.
     */
    public static List<String> effectiveAttackCost(PokemonInPlay attacker, Attack attack) {
        List<String> base = attack.getCost() != null ? attack.getCost() : List.of();
        int extra = attacker != null ? attacker.getExtraAttackCostNextTurn() : 0;
        if (extra <= 0) {
            return base;
        }
        List<String> cost = new ArrayList<>(base);
        for (int i = 0; i < extra; i++) {
            cost.add(COLORLESS);
        }
        return cost;
    }

    public boolean canAfford(List<Card> attachedEnergies, List<String> attackCost) {
        if (attackCost == null || attackCost.isEmpty()) {
            return true;
        }

        List<String> available = buildAvailableUnits(attachedEnergies);

        // First pass: satisfy specific (non-Colorless) costs
        for (String cost : attackCost) {
            if (cost.equals(COLORLESS)) {
                continue;
            }
            if (!consumeUnit(available, cost)) {
                return false;
            }
        }

        // Second pass: satisfy Colorless costs with any remaining unit
        for (String cost : attackCost) {
            if (!cost.equals(COLORLESS)) {
                continue;
            }
            if (available.isEmpty()) {
                return false;
            }
            available.remove(0);
        }

        return true;
    }

    private List<String> buildAvailableUnits(List<Card> attachedEnergies) {
        List<String> units = new ArrayList<>();
        if (attachedEnergies == null) {
            return units;
        }
        for (Card card : attachedEnergies) {
            String name = card.getName();
            if (name == null) {
                continue;
            }
            if (name.equals(DOUBLE_COLORLESS)) {
                units.add(COLORLESS);
                units.add(COLORLESS);
            } else if (name.equals(RAINBOW)) {
                units.add("WILDCARD");
            } else {
                // Basic energy: "Fire Energy" -> "Fire", "Water Energy" -> "Water", etc.
                String type = extractType(name);
                units.add(type);
            }
        }
        return units;
    }

    /** Consumes from available a unit matching cost, preferring exact match over wildcard. Returns true if consumed. */
    private boolean consumeUnit(List<String> available, String cost) {
        // Try exact match first
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).equals(cost)) {
                available.remove(i);
                return true;
            }
        }
        // Try wildcard
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).equals("WILDCARD")) {
                available.remove(i);
                return true;
            }
        }
        return false;
    }

    /**
     * Parses the element type out of a Basic Energy card's printed name. Most printings are
     * named "{@code <Type> Energy}" (e.g. "Fire Energy"), but some — e.g. sv3pt5-207 "Basic
     * Psychic Energy" — are printed as "{@code Basic <Type> Energy}"; both must resolve to
     * the bare type ("Fire", "Psychic") for cost matching to recognize them.
     */
    private String extractType(String energyCardName) {
        String name = energyCardName;
        if (name.startsWith("Basic ")) {
            name = name.substring("Basic ".length());
        }
        if (name.endsWith(" Energy")) {
            name = name.substring(0, name.length() - " Energy".length());
        }
        return name;
    }
}
