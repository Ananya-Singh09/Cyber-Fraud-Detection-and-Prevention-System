package com.ananya.cyberfraud.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.BlocklistDto;
import com.ananya.cyberfraud.dto.Dtos.BlocklistRequest;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.BlocklistEntry;
import com.ananya.cyberfraud.exception.ApiException;
import com.ananya.cyberfraud.repository.BlocklistRepository;

@Service
public class BlocklistService {

    private final BlocklistRepository repo;
    private final AuditService audit;

    public BlocklistService(BlocklistRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<BlocklistDto> list() {
        return repo.findAllByOrderByCreatedAtDesc().stream().map(BlocklistDto::of).toList();
    }

    @Transactional
    public BlocklistDto add(BlocklistRequest req, AppUser admin) {
        String value = req.value().trim();
        if (repo.existsByTypeAndEntryValueIgnoreCase(req.type(), value)) {
            throw new ApiException(HttpStatus.CONFLICT, "Already on the blocklist.");
        }
        BlocklistEntry saved = repo.save(new BlocklistEntry(req.type(), value, req.reason(), admin.getEmail()));
        audit.log(admin.getEmail(), "BLOCKLIST_ADD", req.type() + " " + value);
        return BlocklistDto.of(saved);
    }

    @Transactional
    public void remove(long id, AppUser admin) {
        BlocklistEntry e = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Entry not found."));
        repo.delete(e);
        audit.log(admin.getEmail(), "BLOCKLIST_REMOVE", e.getType() + " " + e.getEntryValue());
    }
}
