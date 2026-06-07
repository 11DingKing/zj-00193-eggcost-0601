package com.eggcost.service;

import com.eggcost.entity.Farm;
import com.eggcost.repository.FarmRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FarmService {

    private final FarmRepository farmRepository;

    public List<Farm> getAllFarms() {
        return farmRepository.findAll();
    }

    public Farm getFarmById(Long id) {
        return farmRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在，ID: " + id));
    }

    @Transactional
    public Farm createFarm(Farm farm) {
        farm.setId(null);
        return farmRepository.save(farm);
    }

    @Transactional
    public Farm updateFarm(Long id, Farm farm) {
        Farm existing = getFarmById(id);
        existing.setName(farm.getName());
        existing.setLocation(farm.getLocation());
        existing.setChickenCount(farm.getChickenCount());
        existing.setContactPerson(farm.getContactPerson());
        existing.setContactPhone(farm.getContactPhone());
        existing.setBreakEvenProfit(farm.getBreakEvenProfit());
        return farmRepository.save(existing);
    }

    @Transactional
    public void deleteFarm(Long id) {
        farmRepository.deleteById(id);
    }
}
