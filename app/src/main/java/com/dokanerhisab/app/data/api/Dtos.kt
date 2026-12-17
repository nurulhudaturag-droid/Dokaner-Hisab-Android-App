package com.dokanerhisab.app.data.api

import kotlinx.serialization.Serializable

// ---- auth ----
@Serializable data class UserDto(val id: Long, val username: String)
@Serializable data class AuthStatusDto(
    val hasUser: Boolean = false,
    val authenticated: Boolean = false,
    val user: UserDto? = null
)
@Serializable data class OkDto(val ok: Boolean = true)

// ---- settings ----
@Serializable data class SettingsDto(
    val shop_name: String = "দোকানের হিসাব",
    val shop_address: String = "",
    val shop_phone: String = "",
    val currency_symbol: String = "৳",
    val receipt_footer: String = "ধন্যবাদ, আবার আসবেন",
    val receipt_size: String = "80mm",
    val theme: String = "system",
    val accent: String = "teal",
    val language: String = "bn",
    val bn_digits: Boolean = false,
    val week_starts_on: String = "sat",
    val default_min_stock: Int = 1,
    val logo_data_url: String? = null,
    val last_backup_at: String? = null
)

// ---- customers / suppliers ----
@Serializable data class CustomerDto(
    val id: Long,
    val name: String,
    val phone: String? = null,
    val due: Long = 0
)
@Serializable data class SupplierDto(
    val id: Long,
    val name: String,
    val phone: String? = null,
    val purchase_count: Int = 0,
    val invoice_count: Int = 0
)
@Serializable data class InvoiceDto(
    val id: Long,
    val supplier_id: Long,
    val invoice_no: String? = null,
    val invoice_date: String,
    val image_data_url: String? = null,
    val entry_count: Int = 0
)

// ---- ledger / entry lines ----
@Serializable data class LedgerLineDto(
    val id: Long,
    val entry_id: Long,
    val entry_date: String,
    val account: String,
    val amount: Long,
    val customer_id: Long? = null,
    val product_id: Long? = null,
    val category: String? = null,
    val wallet: String? = null,
    val type: String? = null,
    val title: String? = null,
    val party_name: String? = null,
    val note: String? = null,
    val customer_name: String? = null,
    val product_name: String? = null,
    val running: Long? = null,
    val deleted_at: String? = null
)
@Serializable data class EntryLineDto(
    val id: Long,
    val entry_id: Long,
    val product_id: Long? = null,
    val description: String? = null,
    val qty: Long = 0,
    val unit_price: Long = 0,
    val unit_cost: Long = 0,
    val cogs: Long = 0,
    val product_name: String? = null
)
@Serializable data class CustomerLedgerDto(
    val customer: CustomerDto,
    val ledger: List<LedgerLineDto> = emptyList(),
    val due: Long = 0
)

// ---- products ----
@Serializable data class ProductDto(
    val id: Long,
    val name: String,
    val category: String? = null,
    val sell_price: Long = 0,
    val min_stock: Int = 0,
    val active: Int = 1,
    val kind: String = "normal",
    val operator: String? = null,
    val denomination: Long? = null,
    val image_data_url: String? = null,
    val source_entry_id: Long? = null,
    val stock_qty: Long = 0,
    val stock_value: Long = 0
)
@Serializable data class ProductHistoryRowDto(
    val id: Long,
    val entry_id: Long,
    val product_id: Long? = null,
    val description: String? = null,
    val qty: Long = 0,
    val unit_price: Long = 0,
    val unit_cost: Long = 0,
    val cogs: Long = 0,
    val type: String? = null,
    val entry_date: String? = null,
    val party_name: String? = null,
    val customer_id: Long? = null,
    val deleted_at: String? = null
)
@Serializable data class ProductHistoryDto(
    val product: ProductDto,
    val history: List<ProductHistoryRowDto> = emptyList()
)

// ---- expense categories ----
@Serializable data class ExpenseCategoryDto(
    val id: Long,
    val name: String,
    val active: Int = 1,
    val sort: Int = 0,
    val is_system: Int = 0
)

// ---- entries ----
@Serializable data class EntryDto(
    val id: Long,
    val type: String,
    val entry_date: String,
    val customer_id: Long? = null,
    val title: String? = null,
    val party_name: String? = null,
    val note: String? = null,
    val total: Long = 0,
    val discount: Long = 0,
    val meta: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
    val deleted_at: String? = null,
    val supplier_id: Long? = null,
    val chalan_no: String? = null,
    val cashmemo_no: String? = null,
    val memo_data_url: String? = null,
    val invoice_id: Long? = null,
    val customer_name: String? = null,
    val supplier_name: String? = null,
    val invoice_no: String? = null,
    val lines: List<EntryLineDto> = emptyList(),
    val ledger: List<LedgerLineDto> = emptyList()
)
@Serializable data class EntriesListDto(
    val entries: List<EntryDto> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0
)

// ---- accounts / dues ----
@Serializable data class AccountsDto(
    val balances: Map<String, Long> = emptyMap(),
    val digital_wallets: Map<String, Long> = emptyMap()
)
@Serializable data class DuesDto(
    val customers: List<CustomerDto> = emptyList(),
    val total: Long = 0
)
@Serializable data class LoanPartyDto(
    val name: String = "",
    val amount: Long = 0,
    val last_date: String = ""
)
@Serializable data class LoanPartiesDto(
    val receivable: List<LoanPartyDto> = emptyList(),
    val payable: List<LoanPartyDto> = emptyList()
)

// ---- dashboard ----
@Serializable data class BalancesDto(
    val cash: Long = 0,
    val digital: Long = 0,
    val bank: Long = 0,
    val home: Long = 0,
    val total: Long = 0
)
@Serializable data class OperatorQtyDto(val operator: String, val qty: Long = 0, val value: Long = 0)
@Serializable data class MinuteCardsDto(
    val total_qty: Long = 0,
    val total_value: Long = 0,
    val by_operator: List<OperatorQtyDto> = emptyList()
)
@Serializable data class PeriodDto(
    val product_sales: Long = 0,
    val service_income: Long = 0,
    val recharge_sales: Long = 0,
    val commission_income: Long = 0,
    val expenses: Long = 0,
    val cogs: Long = 0,
    val new_due: Long = 0,
    val due_collected: Long = 0,
    val gross_profit: Long = 0,
    val net_profit: Long = 0
)
@Serializable data class PeriodsDto(
    val today: PeriodDto = PeriodDto(),
    val week: PeriodDto = PeriodDto(),
    val month: PeriodDto = PeriodDto(),
    val last_month: PeriodDto = PeriodDto(),
    val all: PeriodDto = PeriodDto()
)
@Serializable data class TopDebtorDto(val id: Long, val name: String, val phone: String? = null, val due: Long = 0)
@Serializable data class DuesTotDto(val total: Long = 0, val top: List<TopDebtorDto> = emptyList())
@Serializable data class PayablesDto(val total: Long = 0)
@Serializable data class DashboardLoanPartyDto(
    val name: String = "",
    val amount: Long = 0,
    val last_date: String = ""
)
@Serializable data class DashboardLoansDto(
    val receivable_total: Long = 0,
    val payable_total: Long = 0,
    val receivable_count: Int = 0,
    val payable_count: Int = 0,
    val top_receivables: List<DashboardLoanPartyDto> = emptyList(),
    val top_payables: List<DashboardLoanPartyDto> = emptyList()
)
@Serializable data class InvestmentDto(
    val total: Long = 0,
    val owner_total: Long = 0,
    val reinvested: Long = 0,
    val net_profit: Long = 0,
    val recovery_pct: Double? = null,
    val withdrawals: Long = 0
)
@Serializable data class LowStockDto(
    val id: Long,
    val name: String,
    val min_stock: Int = 0,
    val kind: String = "normal",
    val operator: String? = null,
    val stock_qty: Long = 0
)
@Serializable data class StockDto(val value: Long = 0, val low: List<LowStockDto> = emptyList())
@Serializable data class DailyDto(
    val date: String,
    val income: Long = 0,
    val expense: Long = 0,
    val cogs: Long = 0,
    val profit: Long = 0
)
@Serializable data class CatAmountDto(val category: String, val amount: Long = 0)
@Serializable data class ChartsDto(
    val daily: List<DailyDto> = emptyList(),
    val expense_categories: List<CatAmountDto> = emptyList()
)
// ---- reports ----
@Serializable data class SummaryGroupDto(
    val period: String = "",
    val sales_count: Int = 0,
    val service_count: Int = 0,
    val product_sales: Long = 0,
    val service_income: Long = 0,
    val commission_income: Long = 0,
    val cogs: Long = 0,
    val expenses: Long = 0,
    val new_due: Long = 0,
    val due_collected: Long = 0,
    val investment_added: Long = 0,
    val withdrawals: Long = 0,
    val gross_profit: Long = 0,
    val net_profit: Long = 0
)
@Serializable data class SummaryRespDto(
    val groups: List<SummaryGroupDto> = emptyList(),
    val totals: SummaryGroupDto = SummaryGroupDto(),
    val from: String = "",
    val to: String = "",
    val group: String = "day"
)
@Serializable data class ProductReportRowDto(
    val id: Long, val name: String, val category: String? = null,
    val qty: Long = 0, val revenue: Long = 0, val cogs: Long = 0, val profit: Long = 0
)
@Serializable data class ProductReportRespDto(val products: List<ProductReportRowDto> = emptyList())
@Serializable data class ExpenseReportRespDto(val categories: List<CatAmountDto> = emptyList())
@Serializable data class StatementRespDto(
    val statement: List<LedgerLineDto> = emptyList(),
    val opening: Long = 0,
    val balance: Long = 0
)
@Serializable data class PositionDto(
    val date: String = "", val cash: Long = 0, val bank: Long = 0, val home: Long = 0,
    val telecom: Long = 0, val telecom_main: Long = 0, val telecom_drive: Long = 0,
    val telecom_legacy: Long = 0, val bkash: Long = 0, val teletalk: Long = 0,
    val unassigned: Long = 0, val total: Long = 0
)
@Serializable data class SnapshotDto(
    val id: Long, val snapshot_date: String, val account: String,
    val amount: Long = 0, val note: String? = null, val created_at: String? = null
)
@Serializable data class SnapshotsRespDto(val date: String = "", val snapshots: List<SnapshotDto> = emptyList())

@Serializable data class DashboardDto(
    val balances: BalancesDto = BalancesDto(),
    val digital_wallets: Map<String, Long> = emptyMap(),
    val minute_cards: MinuteCardsDto = MinuteCardsDto(),
    val periods: PeriodsDto = PeriodsDto(),
    val dues: DuesTotDto = DuesTotDto(),
    val payables: PayablesDto = PayablesDto(),
    val legacy_commission: Long = 0,
    val loans: DashboardLoansDto = DashboardLoansDto(),
    val investment: InvestmentDto = InvestmentDto(),
    val stock: StockDto = StockDto(),
    val charts: ChartsDto = ChartsDto()
)