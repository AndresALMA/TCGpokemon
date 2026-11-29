package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Board control: locks, prevention flags, switches, tool effects, and special mechanics. */
final class BoardPrimitives {

    private BoardPrimitives() {}

    // ── Lock flags ───────────────────────────────────────────────────────────

    static void cantUseThisAttackNextTurn(AttackContext ctx) {
        ctx.getAttacker().setForbiddenAttackNextTurn(ctx.getAttack().getName());
        ctx.getAttacker().setForbiddenAttackSetTurn(ctx.getState().getTurn());
    }

    static void lockThisAttackNextTurn(AttackContext ctx) {
        ctx.getAttacker().setForbiddenAttackNextTurn(ctx.getAttack().getName());
        ctx.getAttacker().setForbiddenAttackSetTurn(ctx.getState().getTurn());
    }

    static void cantRetreatOnDefender(AttackContext ctx) {
        ctx.getDefender().setCantRetreat(true);
    }

    static void cantAttackOnDefender(AttackContext ctx) {
        ctx.getDefender().setCantAttackNextTurn(true);
    }

    static void cantAttackOnSelf(AttackContext ctx) {
        ctx.getAttacker().setCantAttackNextTurn(true);
    }

    static void lockOpponentStadiumNextTurn(AttackContext ctx) {
        PrimitivesSupport.defendingPlayer(ctx).setCannotPlayStadiumNextTurn(true);
    }

    static void lockOpponentSupporterNextTurn(AttackContext ctx) {
        PrimitivesSupport.defendingPlayer(ctx).setCannotPlaySupporterNextTurn(true);
    }

    static void lockOpponentItemNextTurn(AttackContext ctx) {
        PrimitivesSupport.defendingPlayer(ctx).setCannotPlayItemNextTurn(true);
    }

    static void lockOpponentCoinFlipsToTails(AttackContext ctx) {
        PrimitivesSupport.defendingPlayer(ctx).setCoinFlipsAreForcedTails(true);
    }

    static void discardActiveStadium(AttackContext ctx) {
        ctx.getState().setStadium(null);
    }

    // ── Damage prevention ────────────────────────────────────────────────────

    static void preventAllDamageOnSelfNextTurnOnHeads(AttackContext ctx) {
        if (ctx.getCoinFlipper().flip(ctx.getState())) {
            ctx.getAttacker().setPreventAllIncomingDamageNextTurn(true);
        }
    }

    static void preventAllDamageOnSelfIfLastCoinWasHeads(AttackContext ctx) {
        if (Boolean.TRUE.equals(ctx.getLastCoinResult())) {
            ctx.getAttacker().setPreventAllIncomingDamageNextTurn(true);
        }
    }

    static void preventAllDamageOnSelfNextTurn(AttackContext ctx) {
        ctx.getAttacker().setPreventAllIncomingDamageNextTurn(true);
    }

    static void preventDamageFromBasicNextTurn(AttackContext ctx) {
        ctx.getAttacker().setPreventDamageFromBasicNextTurn(true);
    }

    static void reduceDefenderDamageNextTurn(AttackContext ctx, int amount) {
        ctx.getDefender().setIncomingDamageReductionNextTurn(
                ctx.getDefender().getIncomingDamageReductionNextTurn() + amount);
    }

    static void reduceIncomingDamageOnSelfNextTurn(AttackContext ctx, int amount) {
        ctx.getAttacker().setIncomingDamageReductionNextTurn(
                ctx.getAttacker().getIncomingDamageReductionNextTurn() + amount);
    }

    static void increaseDefenderRetreatCostNextTurn(AttackContext ctx, int n) {
        PokemonInPlay defender = ctx.getDefender();
        defender.setExtraRetreatCostNextTurn(defender.getExtraRetreatCostNextTurn() + n);
    }

    static void increaseDefenderAttackCostNextTurn(AttackContext ctx, int n) {
        PokemonInPlay defender = ctx.getDefender();
        defender.setExtraAttackCostNextTurn(defender.getExtraAttackCostNextTurn() + n);
    }

    // ── Switches ─────────────────────────────────────────────────────────────

    static void forceOpponentBenchSwitch(AttackContext ctx) {
        if (ctx.getAttackTargetBenchIndex() == null) {
            throw new RuleViolationException("attackTargetBenchIndex required for forceOpponentBenchSwitch");
        }
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        List<PokemonInPlay> bench = opp.getBench();
        if (ctx.getAttackTargetBenchIndex() < 0 || ctx.getAttackTargetBenchIndex() >= bench.size()) {
            throw new RuleViolationException("Invalid attackTargetBenchIndex: " + ctx.getAttackTargetBenchIndex());
        }
        PokemonInPlay newActive = bench.remove((int) ctx.getAttackTargetBenchIndex());
        bench.add(opp.getActivePokemon());
        opp.setActivePokemon(newActive);
    }

    static void selfSwitchWithBench(AttackContext ctx) {
        if (ctx.getAttackTargetBenchIndex() == null) return;
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<PokemonInPlay> bench = player.getBench();
        int idx = ctx.getAttackTargetBenchIndex();
        if (idx < 0 || idx >= bench.size()) return;
        PokemonInPlay newActive = bench.remove(idx);
        bench.add(player.getActivePokemon());
        player.setActivePokemon(newActive);
    }

    // ── Tool effects ─────────────────────────────────────────────────────────

    static void discardAllToolsFromOpponent(AttackContext ctx) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        Stream.concat(Stream.of(opp.getActivePokemon()), opp.getBench().stream())
                .filter(Objects::nonNull)
                .forEach(pip -> { opp.getDiscardPile().addAll(pip.getAttachedTools()); pip.getAttachedTools().clear(); });
    }

    static void discardSelectedOwnToolsBonus(AttackContext ctx, int per) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<String> selected = ctx.getSelectedCardIds() != null ? ctx.getSelectedCardIds() : List.of();
        int discarded = 0;
        for (String id : selected) {
            PokemonInPlay holder = Stream.concat(Stream.of(player.getActivePokemon()), player.getBench().stream())
                    .filter(Objects::nonNull)
                    .filter(pip -> pip.getAttachedTools().stream().anyMatch(t -> id.equals(t.getId())))
                    .findFirst().orElse(null);
            if (holder == null) continue;
            TrainerCard tool = holder.getAttachedTools().stream()
                    .filter(t -> id.equals(t.getId())).findFirst().orElseThrow();
            holder.getAttachedTools().remove(tool);
            player.getDiscardPile().add(tool);
            discarded++;
        }
        ctx.addBonusDamage(per * discarded);
    }

    // ── Special board mechanics ──────────────────────────────────────────────

    static void selfAttackBoostNextTurn(AttackContext ctx, int amount) {
        ctx.getAttacker().setNextTurnAttackBoost(ctx.getAttacker().getNextTurnAttackBoost() + amount);
    }

    static void blockChosenDefenderAttackNextTurn(AttackContext ctx) {
        String chosen = PrimitivesSupport.firstSelected(ctx);
        if (chosen == null) throw new RuleViolationException("Torment requires choosing one of the defender's attacks");
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        boolean valid = defCard.getAttacks() != null && defCard.getAttacks().stream()
                .anyMatch(a -> chosen.equals(a.getName()));
        if (!valid) throw new RuleViolationException("Defender has no attack named: " + chosen);
        ctx.getDefender().setForbiddenAttackNextTurn(chosen);
        ctx.getDefender().setForbiddenAttackSetTurn(ctx.getState().getTurn());
    }

    static void defenderAttackFailFlipsNextTurn(AttackContext ctx, int n) {
        ctx.getDefender().setAttackFailCoinFlipsNextTurn(n);
    }

    static void reflectiveBarrierNextTurn(AttackContext ctx) {
        ctx.getAttacker().setReflectiveBarrierUntilTurn(ctx.getState().getTurn() + 1);
    }

    static void byeByeFlight(AttackContext ctx) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        if (opp.getBench().isEmpty()) return;
        if (ctx.getAttackTargetBenchIndex() == null
                || ctx.getAttackTargetBenchIndex() < 0
                || ctx.getAttackTargetBenchIndex() >= opp.getBench().size()) {
            throw new RuleViolationException("Bye-Bye Flight requires a valid opponent bench target");
        }
        PokemonInPlay target = opp.getBench().remove((int) ctx.getAttackTargetBenchIndex());
        PrimitivesSupport.shufflePokemonIntoDeck(ctx, opp, target);
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        PokemonInPlay self = ctx.getAttacker();
        if (player.getActivePokemon() == self) {
            player.setActivePokemon(player.getBench().isEmpty() ? null : player.getBench().remove(0));
        }
        PrimitivesSupport.shufflePokemonIntoDeck(ctx, player, self);
    }

    static boolean isTeamPlasmaCard(Card c) {
        List<String> subtypes = switch (c) {
            case PokemonCard pc -> pc.getSubtypes();
            case TrainerCard tc -> tc.getSubtypes();
            case EnergyCard ec -> ec.getSubtypes();
            default -> null;
        };
        return subtypes != null && subtypes.contains("Team Plasma");
    }

    static void genomeHackingModify(AttackContext ctx) {
        ar.edu.utn.frc.tup.piii.models.Attack chosen = genomeHackingChosenAttack(ctx);
        String text = chosen.getDamage();
        String digits = text == null ? "" : text.replaceAll("[^0-9]", "");
        ctx.setBaseDamageOverride(digits.isEmpty() ? 0 : Integer.parseInt(digits));
        if (ctx.getEffectRegistry() != null && ctx.getDefender().getCard() != null) {
            ctx.getEffectRegistry()
                    .forAttack(ctx.getDefender().getCard().getId(), chosen.getName())
                    .ifPresent(effect -> effect.modifyDamage(ctx));
        }
    }

    static void genomeHackingAfter(AttackContext ctx) {
        ar.edu.utn.frc.tup.piii.models.Attack chosen = genomeHackingChosenAttack(ctx);
        if (ctx.getEffectRegistry() != null && ctx.getDefender().getCard() != null) {
            ctx.getEffectRegistry()
                    .forAttack(ctx.getDefender().getCard().getId(), chosen.getName())
                    .ifPresent(effect -> effect.applyAfterDamage(ctx));
        }
    }

    private static ar.edu.utn.frc.tup.piii.models.Attack genomeHackingChosenAttack(AttackContext ctx) {
        if (ctx.getSelectedCardIds() == null || ctx.getSelectedCardIds().isEmpty()) {
            throw new RuleViolationException("Genome Hacking requires choosing one of the opponent's attacks");
        }
        String chosenName = ctx.getSelectedCardIds().get(0);
        if ("Genome Hacking".equals(chosenName)) {
            throw new RuleViolationException("Genome Hacking cannot copy Genome Hacking");
        }
        if (!(ctx.getDefender().getCard() instanceof PokemonCard defCard) || defCard.getAttacks() == null) {
            throw new RuleViolationException("Defending Pokémon has no attacks to copy");
        }
        return defCard.getAttacks().stream()
                .filter(a -> chosenName.equals(a.getName()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException("Defending Pokémon has no attack named: " + chosenName));
    }

    static void optionalDiscardFossilItemBonus(AttackContext ctx, int bonus) {
        if (!Boolean.TRUE.equals(ctx.getOptionalEffectOptIn())) return;
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        String requestedId = PrimitivesSupport.firstSelected(ctx);
        Card fossil = player.getHand().stream()
                .filter(c -> c instanceof TrainerCard tc
                        && (tc.getTrainerType() == ar.edu.utn.frc.tup.piii.engine.enums.TrainerType.ITEM
                            || tc.getTrainerType() == ar.edu.utn.frc.tup.piii.engine.enums.TrainerType.ITEM_ACE_SPEC)
                        && c.getName() != null && c.getName().contains("Fossil")
                        && (requestedId == null || requestedId.equals(c.getId())))
                .findFirst().orElse(null);
        if (fossil == null) return;
        player.getHand().remove(fossil);
        player.getDiscardPile().add(fossil);
        ctx.addBonusDamage(bonus);
    }
}
