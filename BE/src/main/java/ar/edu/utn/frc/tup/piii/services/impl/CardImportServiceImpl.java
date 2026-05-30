package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgCardMapper;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClient;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.cards.ImportCardsResponseDto;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardImportService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link CardImportService}.
 *
 * <p>Pipeline: {@link PokemonTcgClient#fetchCardsBySet(String)} →
 * {@link PokemonTcgCardMapper#toEntity} → {@link CardRepository#saveAll}.
 * Before saving, a single batch query of {@code findAllById} resolves which
 * incoming ids already exist so the counter split (new vs existing) doesn't
 * cost an extra round-trip per card.</p>
 *
 * <p>The whole operation runs inside one transaction so a mid-import failure
 * leaves the table untouched — an admin endpoint should fail loudly rather
 * than half-commit.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CardImportServiceImpl implements CardImportService {

    private final PokemonTcgClient client;
    private final PokemonTcgCardMapper mapper;
    private final CardRepository cardRepository;

    @Override
    @Transactional
    public ImportCardsResponseDto importSet(String setId) {
        long start = System.currentTimeMillis();
        log.info("Importing set '{}' from pokemontcg.io", setId);

        List<PokemonTcgCardDto> dtos = client.fetchCardsBySet(setId);
        if (dtos.isEmpty()) {
            log.warn("pokemontcg.io returned 0 cards for set '{}'", setId);
            return new ImportCardsResponseDto(0, 0, System.currentTimeMillis() - start);
        }

        Set<String> incomingIds = new HashSet<>();
        for (PokemonTcgCardDto dto : dtos) {
            incomingIds.add(dto.id());
        }
        Set<String> existingIds = new HashSet<>();
        cardRepository.findAllById(incomingIds)
                .forEach(e -> existingIds.add(e.getId()));

        List<CardEntity> entities = dtos.stream()
                .map(mapper::toEntity)
                .toList();
        cardRepository.saveAll(entities);

        int imported = 0;
        for (CardEntity entity : entities) {
            if (!existingIds.contains(entity.getId())) {
                imported++;
            }
        }
        int skipped = entities.size() - imported;
        long duration = System.currentTimeMillis() - start;

        log.info("Imported set '{}': imported={}, skipped={}, durationMs={}",
                setId, imported, skipped, duration);
        return new ImportCardsResponseDto(imported, skipped, duration);
    }
}
