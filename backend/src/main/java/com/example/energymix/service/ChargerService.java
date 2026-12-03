package com.example.energymix.service;

import com.example.energymix.dto.ChargerResponse;
import com.example.energymix.entity.Charger;
import com.example.energymix.repository.ChargerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** Provides read-only operations for the available charger list. */
@Service
public class ChargerService {
    private final ChargerRepository chargers;

    /**
     * Creates the service using the charger repository.
     *
     * @param chargers repository used to retrieve persisted chargers
     */
    public ChargerService(ChargerRepository chargers) {
        this.chargers = chargers;
    }

    /**
     * Returns all chargers sorted by name, ignoring case.
     *
     * @return available chargers as API response objects
     */
    @Transactional(readOnly = true)
    public List<ChargerResponse> listAll() {
        return chargers.findAll().stream()
                .sorted(Comparator.comparing(Charger::getName, String.CASE_INSENSITIVE_ORDER))
                .map(ChargerResponse::from)
                .toList();
    }
}
