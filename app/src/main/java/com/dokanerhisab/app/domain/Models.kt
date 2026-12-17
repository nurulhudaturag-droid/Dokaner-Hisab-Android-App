package com.dokanerhisab.app.domain

/** Ledger account keys as used by the API (shared/types.ts LedgerAccount). */
enum class LedgerAccount(val key: String, val labelBn: String) {
    Cash("cash", "ক্যাশ"),
    Digital("digital", "ডিজিটাল"),
    Bank("bank", "ব্যাংক"),
    Home("home", "বাসা/সিন্দুক"),
    Receivable("receivable", "বাকি"),
    Payable("payable", "দেনা (ধার)"),
    Inventory("inventory", "স্টক"),
    Equipment("equipment", "সরঞ্জাম"),
    Capital("capital", "মূলধন"),
    Drawings("drawings", "উত্তোলন"),
    IncomeProduct("income_product", "পণ্য বিক্রি"),
    IncomeService("income_service", "সার্ভিস বিক্রি"),
    IncomeCommission("income_commission", "কমিশন আয়"),
    CommissionPending("commission_pending", "জমে থাকা কমিশন"),
    LoanReceivable("loan_receivable", "ধার পাওনা"),
    Cogs("cogs", "বিক্রিত পণ্যের খরচ"),
    Expense("expense", "খরচ");

    companion object {
        fun fromKey(key: String?): LedgerAccount? = entries.firstOrNull { it.key == key }
    }
}

/** Accounts money can move into/out of (cash/digital/bank/home). */
enum class MoneyAccount(val key: String, val labelBn: String) {
    Cash("cash", "ক্যাশ"),
    Digital("digital", "ডিজিটাল"),
    Bank("bank", "ব্যাংক"),
    Home("home", "বাসা/সিন্দুক");

    companion object {
        fun fromKey(key: String?): MoneyAccount? = entries.firstOrNull { it.key == key }
    }
}

/** Digital wallets (subdivision of the digital account). Legacy `telecom` stays read-only. */
enum class Wallet(val key: String, val labelBn: String) {
    TelecomMain("telecom_main", "টেলিকম মেইন"),
    TelecomDrive("telecom_drive", "টেলিকম ড্রাইভ"),
    Bkash("bkash", "বিকাশ"),
    Teletalk("teletalk", "টেলিটক সিম"),
    TelecomLegacy("telecom", "টেলিকম (পুরোনো)"),
    Unassigned("unassigned", "আনঅ্যাসাইনড");

    companion object {
        fun fromKey(key: String?): Wallet? = entries.firstOrNull { it.key == key }
        val selectable = listOf(TelecomMain, TelecomDrive, Bkash, Teletalk)
        fun choices(current: String?): List<Wallet> =
            if (current == TelecomLegacy.key) selectable + TelecomLegacy else selectable
        fun label(key: String?): String = fromKey(key)?.labelBn ?: key ?: "আনঅ্যাসাইনড"
    }
}

/** Mobile operators for minute cards / recharge. */
enum class Operator(val key: String, val labelBn: String) {
    Grameenphone("grameenphone", "গ্রামীণফোন"),
    Banglalink("banglalink", "বাংলালিংক"),
    Airtel("airtel", "এয়ারটেল"),
    Robi("robi", "রবি");

    companion object {
        fun fromKey(key: String?): Operator? = entries.firstOrNull { it.key == key }
    }
}

/** The 16 entry types (discriminated union on the API). */
enum class EntryType(val key: String, val labelBn: String, val numberPrefix: String) {
    SaleProduct("sale_product", "পণ্য বিক্রি", "SL"),
    SaleService("sale_service", "সার্ভিস", "SV"),
    SaleRecharge("sale_recharge", "রিচার্জ/পেমেন্ট", "RC"),
    Purchase("purchase", "ক্রয়", "PR"),
    Expense("expense", "খরচ", "EX"),
    Investment("investment", "বিনিয়োগ", "IV"),
    Equipment("equipment", "সরঞ্জাম", "EQ"),
    DueCollection("due_collection", "বাকি আদায়", "DC"),
    LoanTaken("loan_taken", "ধার নিলাম", "LT"),
    LoanRepayment("loan_repayment", "ধার পরিশোধ", "LR"),
    LoanGiven("loan_given", "ধার দিলাম", "LG"),
    LoanRecovery("loan_recovery", "ধার ফেরত", "LRec"),
    Transfer("transfer", "ট্রান্সফার", "TR"),
    Withdrawal("withdrawal", "উত্তোলন", "WD"),
    CashAdjustment("cash_adjustment", "ক্যাশ সমন্বয়", "CA"),
    TelecomLoad("telecom_load", "টেলিকম লোড", "TL");

    companion object {
        fun fromKey(key: String?): EntryType? = entries.firstOrNull { it.key == key }
    }
}

/** Display-only entry number, e.g. SL-0042 (mirrors shared/text.ts entryNumber). */
fun entryNumber(type: EntryType?, id: Long): String {
    val prefix = type?.numberPrefix ?: "?"
    return "$prefix-%04d".format(id)
}