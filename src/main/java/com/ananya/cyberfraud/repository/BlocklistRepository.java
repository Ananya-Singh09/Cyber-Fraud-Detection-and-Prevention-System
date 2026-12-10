package com.ananya.cyberfraud.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ananya.cyberfraud.entity.BlocklistEntry;

public interface BlocklistRepository extends JpaRepository<BlocklistEntry, Long> {

    boolean existsByTypeAndEntryValueIgnoreCase(BlocklistEntry.Type type, String entryValue);

    List<BlocklistEntry> findAllByOrderByCreatedAtDesc();
}
