package com.admitflow.backend.rules;

import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * BRD Sec 2 (Seat matrix: seats by course and category) & Annexure A.3 (GET /api/v1/seat-matrix):
 * Computes category-wise seat quotas (General 50%, OBC 27%, SC 15%, ST 8%) for a course capacity
 * and tracks remaining available seats per category.
 */
@Service
public class CategorySeatRuleService {

    public enum Category {
        GENERAL,
        OBC,
        SC,
        ST
    }

    public Map<Category, Integer> calculateSeatMatrix(int totalSeats) {
        if (totalSeats <= 0) {
            throw new IllegalArgumentException("Total course seats must be greater than zero.");
        }
        int obcSeats = (int) Math.floor(totalSeats * 0.27);
        int scSeats = (int) Math.floor(totalSeats * 0.15);
        int stSeats = (int) Math.floor(totalSeats * 0.08);
        int generalSeats = totalSeats - (obcSeats + scSeats + stSeats);

        Map<Category, Integer> matrix = new EnumMap<>(Category.class);
        matrix.put(Category.GENERAL, generalSeats);
        matrix.put(Category.OBC, obcSeats);
        matrix.put(Category.SC, scSeats);
        matrix.put(Category.ST, stSeats);
        return matrix;
    }

    public boolean canAllocateSeat(Category category, Map<Category, Integer> filledSeats, int totalSeats) {
        Map<Category, Integer> quota = calculateSeatMatrix(totalSeats);
        int usedInCategory = filledSeats.getOrDefault(category, 0);
        if (usedInCategory < quota.get(category)) {
            return true;
        }
        // Unfilled General seats can absorb overflow only when total seats are still available
        int totalUsed = filledSeats.values().stream().mapToInt(Integer::intValue).sum();
        return category == Category.GENERAL && totalUsed < totalSeats;
    }
}
