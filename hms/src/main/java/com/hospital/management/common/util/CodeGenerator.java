package com.hospital.management.common.util;

import com.hospital.management.common.entity.NumberSequence;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.repository.NumberSequenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CodeGenerator {
    private final NumberSequenceRepository sequences;

    @Transactional
    public String next(String prefix) {
        NumberSequence sequence = sequences.lockByName(prefix)
                .orElseThrow(() -> BusinessException.badRequest("Unknown number sequence " + prefix));
        long value = sequence.getNextValue();
        sequence.setNextValue(value + 1);
        return prefix + "-" + value;
    }
}
