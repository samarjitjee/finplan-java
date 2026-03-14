package com.finplan.controller;

import com.finplan.service.ReferenceService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReferenceController {

    private final ReferenceService svc;

    public ReferenceController(ReferenceService svc) {
        this.svc = svc;
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> getCategories(@RequestParam(defaultValue = "0") int secureLevel) {
        return svc.getCategories(secureLevel);
    }

    /**
     * Accounts filtered by mode + direction for the entry form cascade.
     * direction = "In" for To-account, "Out" for From-account.
     * Call without mode/direction to get all active accounts (for filter dropdown).
     */
    @GetMapping("/accounts")
    public Object getAccounts(
            @RequestParam(defaultValue = "0") int secureLevel,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) String direction) {
        if (mode != null && direction != null) {
            return svc.getAccounts(secureLevel, mode, direction);
        }
        return svc.getAllActiveAccounts(secureLevel);
    }

    @GetMapping("/accounts/{accountName}/currency")
    public Map<String, Object> getAccountCurrencyInfo(@PathVariable String accountName) {
        return svc.getAccountCurrencyInfo(accountName);
    }

    @GetMapping("/accounts/{accountName}/checks")
    public List<Long> getOpenChecks(@PathVariable String accountName) {
        return svc.getOpenChecks(accountName);
    }

    @GetMapping("/modes")
    public List<String> getModes() {
        return svc.getModes();
    }

    @GetMapping("/currencies")
    public List<String> getCurrencies() {
        return svc.getCurrencies();
    }
}
