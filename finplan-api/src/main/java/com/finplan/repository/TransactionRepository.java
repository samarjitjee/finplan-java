package com.finplan.repository;

import com.finplan.model.Transaction;
import com.finplan.model.TransactionFilter;
import com.finplan.model.ScheduledTransaction;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TransactionRepository {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public TransactionRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    // -------------------------------------------------------------------------
    // Query
    // -------------------------------------------------------------------------

    public long countTransactions(TransactionFilter f) {
        StringBuilder sql = new StringBuilder(buildBaseWhereClause(f, true));
        MapSqlParameterSource params = buildParams(f);
        return namedJdbc.queryForObject("SELECT COUNT(*) " + sql, params, Long.class);
    }

    public List<Transaction> findTransactions(TransactionFilter f) {
        String select =
            "SELECT tr_key, " +
            "       DATE_FORMAT(tr_date,'%Y-%m-%d') AS tr_date, " +
            "       tr_category, tr_mode, " +
            "       IFNULL(tr_from_account,'')  AS tr_from_account, " +
            "       IFNULL(tr_from_currency,'') AS tr_from_currency, " +
            "       tr_from_amount, tr_from_unit, " +
            "       IF(tr_from_check = 0, NULL, tr_from_check) AS tr_from_check, " +
            "       IFNULL(tr_to_account,'')    AS tr_to_account, " +
            "       IFNULL(tr_to_currency,'')   AS tr_to_currency, " +
            "       tr_to_amount, tr_to_unit, " +
            "       tr_group, tr_description, tr_rec_status, " +
            "       (SELECT 1 FROM v_transaction_attachments WHERE ta_trkey = tr_key LIMIT 1) AS attach_exist ";

        String orderAndPage = " ORDER BY tr_date DESC, tr_from_currency, tr_from_amount, tr_to_currency, tr_to_amount " +
                              " LIMIT :size OFFSET :offset";

        MapSqlParameterSource params = buildParams(f);
        params.addValue("size", f.getSize());
        params.addValue("offset", f.getPage() * f.getSize());

        String fullSql = select + buildBaseWhereClause(f, false) + orderAndPage;
        return namedJdbc.query(fullSql, params, new TransactionRowMapper());
    }

    private String buildBaseWhereClause(TransactionFilter f, boolean countOnly) {
        StringBuilder w = new StringBuilder(
            " FROM t_transaction_record " +
            " WHERE tr_rec_status <> 'Delete' " +
            "   AND tr_category IN (SELECT cm_name FROM t_category_master WHERE cm_secure <= :secureLevel) " +
            "   AND (tr_from_account IS NULL OR tr_from_account IN " +
            "        (SELECT am_name FROM t_account_master WHERE am_secure <= :secureLevel)) " +
            "   AND (tr_to_account IS NULL OR tr_to_account IN " +
            "        (SELECT am_name FROM t_account_master WHERE am_secure <= :secureLevel)) "
        );

        if (f.getFromDate() != null && !f.getFromDate().isBlank())
            w.append(" AND tr_date >= :fromDate ");
        if (f.getToDate() != null && !f.getToDate().isBlank())
            w.append(" AND tr_date <= :toDate ");

        if (f.getAccounts() != null && !f.getAccounts().isEmpty())
            w.append(" AND (tr_from_account IN (:accounts) OR tr_to_account IN (:accounts)) ");

        if (f.getCategories() != null && !f.getCategories().isEmpty())
            w.append(" AND tr_category IN (:categories) ");

        if (f.getCurrencies() != null && !f.getCurrencies().isEmpty())
            w.append(" AND (tr_from_currency IN (:currencies) OR tr_to_currency IN (:currencies)) ");

        if (f.getModes() != null && !f.getModes().isEmpty())
            w.append(" AND tr_mode IN (:modes) ");

        if (f.getAmountLow() != null)
            w.append(" AND (tr_from_amount >= :amountLow OR tr_to_amount >= :amountLow) ");
        if (f.getAmountHigh() != null)
            w.append(" AND (tr_from_amount <= :amountHigh OR tr_to_amount <= :amountHigh) ");

        if (f.getCheckLow() != null && f.getCheckHigh() != null) {
            if (Boolean.TRUE.equals(f.getChecksNa()))
                w.append(" AND (tr_from_check IS NULL OR (tr_from_check >= :checkLow AND tr_from_check <= :checkHigh)) ");
            else
                w.append(" AND tr_from_check >= :checkLow AND tr_from_check <= :checkHigh ");
        }

        if (f.getGroup() != null && !f.getGroup().isBlank())
            w.append(" AND IFNULL(tr_group,'') LIKE :group ");

        if (f.getDescription() != null && !f.getDescription().isBlank())
            w.append(" AND IFNULL(tr_description,'') LIKE :description ");

        if (Boolean.TRUE.equals(f.getAttachmentOnly()))
            w.append(" AND EXISTS (SELECT 1 FROM v_transaction_attachments WHERE ta_trkey = tr_key) ");

        return w.toString();
    }

    private MapSqlParameterSource buildParams(TransactionFilter f) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        p.addValue("secureLevel", f.getSecureLevel());
        p.addValue("fromDate",    f.getFromDate());
        p.addValue("toDate",      f.getToDate());
        p.addValue("accounts",    f.getAccounts()    != null ? f.getAccounts()    : List.of());
        p.addValue("categories",  f.getCategories()  != null ? f.getCategories()  : List.of());
        p.addValue("currencies",  f.getCurrencies()  != null ? f.getCurrencies()  : List.of());
        p.addValue("modes",       f.getModes()       != null ? f.getModes()       : List.of());
        p.addValue("amountLow",   f.getAmountLow());
        p.addValue("amountHigh",  f.getAmountHigh());
        p.addValue("checkLow",    f.getCheckLow());
        p.addValue("checkHigh",   f.getCheckHigh());
        p.addValue("group",       f.getGroup());
        p.addValue("description", f.getDescription());
        return p;
    }

    // -------------------------------------------------------------------------
    // Insert / Update / Delete
    // -------------------------------------------------------------------------

    public void insertTransaction(Transaction t) {
        jdbc.update(
            "INSERT INTO t_transaction_record " +
            "  (tr_rec_status, tr_ref_key, tr_date, tr_category, tr_mode, " +
            "   tr_from_account, tr_from_currency, tr_from_amount, tr_from_unit, tr_from_check, " +
            "   tr_to_account, tr_to_currency, tr_to_amount, tr_to_unit, " +
            "   tr_description, tr_group, tr_uid, tr_timestamp) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())",
            t.getTrRecStatus(), t.getTrRefKey(), t.getTrDate(), t.getTrCategory(), t.getTrMode(),
            t.getTrFromAccount(), t.getTrFromCurrency(), t.getTrFromAmount(), t.getTrFromUnit(), t.getTrFromCheck(),
            t.getTrToAccount(), t.getTrToCurrency(), t.getTrToAmount(), t.getTrToUnit(),
            t.getTrDescription(), t.getTrGroup(), t.getTrUid()
        );
    }

    /** Soft-delete: marks old record as Delete and inserts a new Update record referencing it. */
    public void softDeleteForUpdate(Long oldKey, String uid) {
        jdbc.update(
            "UPDATE t_transaction_record SET tr_rec_status = 'Delete', tr_uid = ?, tr_timestamp = NOW() WHERE tr_key = ?",
            uid, oldKey
        );
    }

    /** Hard soft-delete (user pressed delete, not edit). */
    public void deleteTransaction(Long key, String uid) {
        jdbc.update(
            "UPDATE t_transaction_record SET tr_rec_status = 'Delete', tr_uid = ?, tr_timestamp = NOW() WHERE tr_key = ?",
            uid, key
        );
    }

    /** Returns the check number on a transaction — used to reopen it on delete. */
    public Long getCheckOnTransaction(Long key) {
        List<Long> result = jdbc.queryForList(
            "SELECT tr_from_check FROM t_transaction_record WHERE tr_key = ?",
            Long.class, key
        );
        return result.isEmpty() ? null : result.get(0);
    }

    /** Returns the from_account on a transaction — used to reopen the check. */
    public String getFromAccountOnTransaction(Long key) {
        List<String> result = jdbc.queryForList(
            "SELECT tr_from_account FROM t_transaction_record WHERE tr_key = ?",
            String.class, key
        );
        return result.isEmpty() ? null : result.get(0);
    }

    // -------------------------------------------------------------------------
    // Check management
    // -------------------------------------------------------------------------

    public void markCheckWritten(String accountName, Long checkNumber) {
        jdbc.update(
            "UPDATE t_account_checks SET ac_check_status = 'Written' WHERE ac_name = ? AND ac_check = ?",
            accountName, checkNumber
        );
    }

    public void reopenCheck(String accountName, Long checkNumber) {
        jdbc.update(
            "UPDATE t_account_checks SET ac_check_status = 'Open' WHERE ac_name = ? AND ac_check = ?",
            accountName, checkNumber
        );
    }

    // -------------------------------------------------------------------------
    // Scheduled transactions
    // -------------------------------------------------------------------------

    public List<ScheduledTransaction> findScheduledTransactions(int secureLevel) {
        return jdbc.query(
            "SELECT sd_key, DATE_FORMAT(sd_date,'%Y-%m-%d') AS sd_date, sd_category, " +
            "       IFNULL(sd_from_account,'')  AS sd_from_account, " +
            "       IFNULL(sd_from_currency,'') AS sd_from_currency, " +
            "       sd_from_amount, " +
            "       IFNULL(sd_to_account,'')    AS sd_to_account, " +
            "       IFNULL(sd_to_currency,'')   AS sd_to_currency, " +
            "       sd_to_amount, sd_name " +
            "  FROM t_schedule_detail " +
            " WHERE sd_date >= CURDATE() " +
            "   AND sd_category IN (SELECT cm_name FROM t_category_master WHERE cm_secure <= ?) " +
            "   AND (sd_from_account IS NULL OR sd_from_account IN (SELECT am_name FROM t_account_master WHERE am_secure <= ?)) " +
            "   AND (sd_to_account   IS NULL OR sd_to_account   IN (SELECT am_name FROM t_account_master WHERE am_secure <= ?)) " +
            " ORDER BY sd_date, sd_from_currency, sd_to_currency",
            new ScheduledTransactionRowMapper(),
            secureLevel, secureLevel, secureLevel
        );
    }

    public void deleteScheduledTransaction(Integer sdKey) {
        jdbc.update("DELETE FROM t_schedule_detail WHERE sd_key = ?", sdKey);
        // Remove orphaned schedule masters that have no remaining details
        jdbc.update("DELETE FROM t_schedule_master WHERE sm_name NOT IN (SELECT DISTINCT sd_name FROM t_schedule_detail)");
    }

    // -------------------------------------------------------------------------
    // Row mappers
    // -------------------------------------------------------------------------

    private static class TransactionRowMapper implements RowMapper<Transaction> {
        @Override
        public Transaction mapRow(ResultSet rs, int rowNum) throws SQLException {
            Transaction t = new Transaction();
            t.setTrKey(rs.getLong("tr_key"));
            t.setTrDate(rs.getString("tr_date"));
            t.setTrCategory(rs.getString("tr_category"));
            t.setTrMode(rs.getString("tr_mode"));
            t.setTrFromAccount(rs.getString("tr_from_account"));
            t.setTrFromCurrency(rs.getString("tr_from_currency"));
            t.setTrFromAmount(rs.getDouble("tr_from_amount"));
            t.setTrFromUnit(rs.getDouble("tr_from_unit"));
            long chk = rs.getLong("tr_from_check");
            t.setTrFromCheck(rs.wasNull() ? null : chk);
            t.setTrToAccount(rs.getString("tr_to_account"));
            t.setTrToCurrency(rs.getString("tr_to_currency"));
            t.setTrToAmount(rs.getDouble("tr_to_amount"));
            t.setTrToUnit(rs.getDouble("tr_to_unit"));
            t.setTrGroup(rs.getString("tr_group"));
            t.setTrDescription(rs.getString("tr_description"));
            t.setTrRecStatus(rs.getString("tr_rec_status"));
            Object att = rs.getObject("attach_exist");
            t.setAttachExist(att != null);
            return t;
        }
    }

    private static class ScheduledTransactionRowMapper implements RowMapper<ScheduledTransaction> {
        @Override
        public ScheduledTransaction mapRow(ResultSet rs, int rowNum) throws SQLException {
            ScheduledTransaction s = new ScheduledTransaction();
            s.setSdKey(rs.getInt("sd_key"));
            s.setSdDate(rs.getString("sd_date"));
            s.setSdCategory(rs.getString("sd_category"));
            s.setSdFromAccount(rs.getString("sd_from_account"));
            s.setSdFromCurrency(rs.getString("sd_from_currency"));
            s.setSdFromAmount(rs.getDouble("sd_from_amount"));
            s.setSdToAccount(rs.getString("sd_to_account"));
            s.setSdToCurrency(rs.getString("sd_to_currency"));
            s.setSdToAmount(rs.getDouble("sd_to_amount"));
            s.setSdName(rs.getString("sd_name"));
            return s;
        }
    }
}
