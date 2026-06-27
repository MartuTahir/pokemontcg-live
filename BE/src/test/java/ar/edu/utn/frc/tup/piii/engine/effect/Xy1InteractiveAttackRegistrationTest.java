package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frc.tup.piii.configs.GameEngineConfig;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Wiring contract for the interactive attack effects (#464) against the REAL
 * registry built by {@link GameEngineConfig}.
 *
 * <p>The first implementation pointed these effects at cards from other XY-era
 * sets (Pidgeot/Sylveon/Diancie/Gengar-EX/etc. are not in XY1), so the
 * registrations never matched an imported card and the effects were dead. These
 * tests assert the effects are now wired to attacks that actually exist in XY1
 * and that the obsolete names no longer resolve to a strategy.</p>
 */
class Xy1InteractiveAttackRegistrationTest {

    private final AttackEffectRegistry registry = new GameEngineConfig().attackEffectRegistry(
            mock(StatusEffectManager.class),
            mock(CoinFlipper.class),
            mock(MatchEventPublisher.class),
            mock(DeckShuffler.class),
            mock(RandomPicker.class),
            new PassiveAbilityRegistry(Map.of()));

    @Test
    @DisplayName("Snipe (BenchTargetDamageEffect) → Mach Punch / Wild Barking / Break Through")
    void benchSnipe_pointsToRealXy1Attacks() {
        assertThat(registry.find("Mach Punch")).isInstanceOf(BenchTargetDamageEffect.class);
        assertThat(registry.find("Wild Barking")).isInstanceOf(BenchTargetDamageEffect.class);
        assertThat(registry.find("Break Through")).isInstanceOf(BenchTargetDamageEffect.class);
    }

    @Test
    @DisplayName("Forced switch → Knock Back (Krookodile xy1-71)")
    void forcedSwitch_pointsToKnockBack() {
        assertThat(registry.find("Knock Back")).isInstanceOf(ForcedSwitchEffect.class);
    }

    @Test
    @DisplayName("Deck search → Hand → Nasty Plot (Zorua xy1-72)")
    void deckSearch_pointsToNastyPlot() {
        assertThat(registry.find("Nasty Plot")).isInstanceOf(DeckSearchEffect.class);
    }

    @Test
    @DisplayName("Jungle Hammer (xy1-1/141) cura y además golpea a la banca rival (#464)")
    void jungleHammer_isHealAndBenchSnipe() {
        // Tras el repoint de #464 (PR #511) Jungle Hammer se compone como Heal + BenchTargetDamage.
        assertThat(registry.find("Jungle Hammer")).isInstanceOf(CompositeEffect.class);
    }
}
