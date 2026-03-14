package com.finplan.service;

import com.finplan.repository.ReferenceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ReferenceService {

    private final ReferenceRepository repo;

    public ReferenceService(ReferenceRepository repo) {
        this.repo = repo;
    }

    public List<Map<String, Object>> getCategories(int secureLevel) {
        return repo.getCategories(secureLevel);
    }

    public List<Map<String, Object>> getAccounts(int secureLevel, String mode, String direction) {
        return repo.getAccounts(secureLevel, mode, direction);
    }

    public List<Map<String, Object>> getAllActiveAccounts(int secureLevel) {
        return repo.getAllActiveAccounts(secureLevel);
    }

    public List<String> getModes() {
        return repo.getModes();
    }

    public List<String> getCurrencies() {
        return repo.getCurrencies();
    }

    public List<Long> getOpenChecks(String accountName) {
        return repo.getOpenChecks(accountName);
    }

    public Map<String, Object> getAccountCurrencyInfo(String accountName) {
        return repo.getAccountCurrencyInfo(accountName);
    }
}
