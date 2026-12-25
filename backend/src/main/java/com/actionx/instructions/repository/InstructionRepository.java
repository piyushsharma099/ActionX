package com.actionx.instructions.repository;

import com.actionx.instructions.domain.Instruction;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstructionRepository extends JpaRepository<Instruction, UUID> {
    List<Instruction> findByEventId(UUID eventId);
}
