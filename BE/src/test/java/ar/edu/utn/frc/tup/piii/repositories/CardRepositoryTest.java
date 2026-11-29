package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CardRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private PokemonCardRepository pokemonCardRepository;

    @Test
    void savePokemonCard_thenFindById() {
        PokemonCardEntity card = buildPokemon("test-pk-1", "Venusaur-EX", 180);
        pokemonCardRepository.save(card);

        Optional<CardEntity> found = cardRepository.findById("test-pk-1");
        assertTrue(found.isPresent());
        assertEquals("Venusaur-EX", found.get().getName());
        assertEquals("Pokémon", found.get().getSupertype());
    }

    @Test
    void savePokemonCard_withSetCode_thenFindById() {
        PokemonCardEntity card = buildPokemon("test-pk-2", "Pikachu", 60);
        card.setSetCode("xy1");
        pokemonCardRepository.save(card);

        Optional<CardEntity> found = cardRepository.findById("test-pk-2");
        assertTrue(found.isPresent());
        assertEquals("xy1", found.get().getSetCode());
    }

    @Test
    void saveTrainerCard_thenFindById() {
        TrainerCardEntity trainer = new TrainerCardEntity();
        trainer.setId("test-tr-1");
        trainer.setName("Professor Sycamore");
        trainer.setSupertype("Trainer");
        trainer.setRarity("Uncommon");
        trainer.setSetName("XY");
        trainer.setSetCode("xy1");

        cardRepository.save(trainer);

        Optional<CardEntity> found = cardRepository.findById("test-tr-1");
        assertTrue(found.isPresent());
        assertEquals("Trainer", found.get().getSupertype());
    }

    @Test
    void saveEnergyCard_thenFindById() {
        EnergyCardEntity energy = new EnergyCardEntity();
        energy.setId("test-en-1");
        energy.setName("Grass Energy");
        energy.setSupertype("Energy");
        energy.setSetName("XY");
        energy.setSetCode("xy1");

        cardRepository.save(energy);

        Optional<CardEntity> found = cardRepository.findById("test-en-1");
        assertTrue(found.isPresent());
        assertEquals("Energy", found.get().getSupertype());
    }

    @Test
    void saveMultipleCards_thenFindAll() {
        long countBefore = cardRepository.count();
        pokemonCardRepository.save(buildPokemon("test-pk-3", "Pikachu", 60));
        pokemonCardRepository.save(buildPokemon("test-pk-4", "Raichu", 90));

        assertTrue(cardRepository.findAll().size() >= countBefore + 2);
    }

    private PokemonCardEntity buildPokemon(String id, String name, int hp) {
        PokemonCardEntity p = new PokemonCardEntity();
        p.setId(id);
        p.setName(name);
        p.setSupertype("Pokémon");
        p.setSetName("XY");
        p.setHp(hp);
        return p;
    }
}
