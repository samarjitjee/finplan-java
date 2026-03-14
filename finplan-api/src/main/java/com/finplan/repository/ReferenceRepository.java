package com.finplan.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ReferenceRepository {

    private final JdbcTemplate jdbc;

    public ReferenceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> getCategories(int secureLevel) {
        return jdbc.queryForList(
            "SELECT cm_name, cm_type, cm_listas " +
            "  FROM t_category_master " +
            " WHERE cm_secure <= ? " +
            " ORDER BY cm_name",
            secureLevel
        );
    }

    /**
     * Returns accounts valid for a given mode and direction (In or Out).
     * Mirrors TRN_fillFromAC / TRN_fillToAC cascade logic.
     */
    public List<Map<String, Object>> getAccounts(int secureLevel, String mode, String direction) {
        String sql =
            "SELECT DISTINCT am_name, am_currency, am_base " +
            "  FROM t_account_master am " +
            " WHERE am_secure <= ? " +
            "   AND am_name IN ( " +
            "       SELECT avm_name FROM t_account_version_modes, v_current_account_version " +
            "        WHERE avm_name = av_name " +
            "          AND avm_date = av_date " +
            "          AND av_status <> 'Closed' " +
            "          AND avm_direction = ? " +
            "          AND avm_mode = ? " +
            "   ) " +
            " ORDER BY am_name";
        return jdbc.queryForList(sql, secureLevel, direction, mode);
    }

    /** All active (non-closed) accounts — used for filter dropdown. */
    public List<Map<String, Object>> getAllActiveAccounts(int secureLevel) {
        return jdbc.queryForList(
            "SELECT am_name, am_currency " +
            "  FROM t_account_master " +
            " WHERE am_secure <= ? " +
            "   AND am_name IN (SELECT av_name FROM v_current_account_version WHERE av_status <> 'Closed') " +
            " ORDER BY am_name",
            secureLevel
        );
    }

    /** Transaction modes from t_configuration. */
    public List<String> getModes() {
        String csv = jdbc.queryForObject(
            "SELECT c_result FROM t_configuration WHERE c_code = 'trnModes'",
            String.class
        );
        if (csv == null || csv.isBlank()) return List.of();
        return List.of(csv.split(","));
    }

    /** Configured currencies from t_parameter_details. */
    public List<String> getCurrencies() {
        return jdbc.queryForList(
            "SELECT pd_key FROM t_parameter_details WHERE pd_name = 'Currencies' ORDER BY pd_key",
            String.class
        );
    }

    /** Open check numbers for a given account. */
    public List<Long> getOpenChecks(String accountName) {
        return jdbc.queryForList(
            "SELECT ac_check FROM t_account_checks " +
            " WHERE ac_name = ? AND ac_check_status = 'Open' " +
            " ORDER BY ac_check",
            Long.class,
            accountName
        );
    }

    /** Currency of a specific account — used by UI to display label. */
    public Map<String, Object> getAccountCurrencyInfo(String accountName) {
        return jdbc.queryForMap(
            "SELECT am_currency, am_base FROM t_account_master WHERE am_name = ?",
            accountName
        );
    }
}
