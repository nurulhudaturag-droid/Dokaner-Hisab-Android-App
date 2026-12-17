package com.dokanerhisab.app.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Thin typed wrapper over every endpoint the M1 app uses. Request bodies are built as JSON. */
class DokanerApi(private val api: ApiClient) {

    private val json get() = api.json

    private suspend inline fun <reified T> decode(elem: kotlinx.serialization.json.JsonElement): T =
        withContext(Dispatchers.Default) {
            json.decodeFromJsonElement(kotlinx.serialization.serializer<T>(), elem)
        }

    // ---- auth ----
    suspend fun authStatus(): AuthStatusDto =
        decode(api.get("/auth/status"))

    suspend fun setup(username: String, password: String, shopName: String?, setupKey: String?): AuthStatusDto {
        val body = buildJsonObject {
            put("username", username)
            put("password", password)
            if (!shopName.isNullOrBlank()) put("shop_name", shopName)
            if (!setupKey.isNullOrBlank()) put("setup_key", setupKey)
        }
        return decode(api.post("/auth/setup", body.toString()))
    }

    suspend fun login(username: String, password: String): AuthStatusDto {
        val body = buildJsonObject { put("username", username); put("password", password) }
        return decode(api.post("/auth/login", body.toString()))
    }

    suspend fun logout() { api.post("/auth/logout", "{}") }

    suspend fun changePassword(current: String, next: String) {
        val body = buildJsonObject { put("current_password", current); put("new_password", next) }
        api.post("/auth/change-password", body.toString())
    }

    suspend fun changeUsername(current: String, newUsername: String) {
        val body = buildJsonObject { put("current_password", current); put("new_username", newUsername) }
        api.post("/auth/change-username", body.toString())
    }

    // ---- settings ----
    suspend fun settings(): SettingsDto {
        val el = api.get("/settings") as kotlinx.serialization.json.JsonObject
        return json.decodeFromJsonElement(SettingsDto.serializer(), el["settings"]!!)
    }

    /** Full replace — pass the complete merged SettingsDto. */
    suspend fun putSettings(s: SettingsDto) {
        val body = buildJsonObject {
            put("shop_name", s.shop_name)
            put("shop_address", s.shop_address)
            put("shop_phone", s.shop_phone)
            put("currency_symbol", s.currency_symbol)
            put("receipt_footer", s.receipt_footer)
            put("receipt_size", s.receipt_size)
            put("theme", s.theme)
            put("accent", s.accent)
            put("language", s.language)
            put("bn_digits", s.bn_digits)
            put("week_starts_on", s.week_starts_on)
            put("default_min_stock", s.default_min_stock)
            put("logo_data_url", s.logo_data_url)
            put("last_backup_at", s.last_backup_at)
        }
        api.put("/settings", body.toString())
    }

    // ---- customers ----
    suspend fun customers(q: String?): List<CustomerDto> {
        val el = api.get("/customers", mapOf("q" to q))
        return json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(CustomerDto.serializer()),
            (el as kotlinx.serialization.json.JsonObject)["customers"] ?: kotlinx.serialization.json.JsonArray(emptyList()))
    }

    suspend fun createCustomer(name: String, phone: String?): CustomerDto {
        val body = buildJsonObject { put("name", name); put("phone", phone) }
        return json.decodeFromJsonElement(CustomerDto.serializer(),
            (api.post("/customers", body.toString()) as kotlinx.serialization.json.JsonObject)["customer"]!!)
    }

    suspend fun updateCustomer(id: Long, name: String, phone: String?): CustomerDto {
        val body = buildJsonObject { put("name", name); put("phone", phone) }
        return json.decodeFromJsonElement(CustomerDto.serializer(),
            (api.put("/customers/$id", body.toString()) as kotlinx.serialization.json.JsonObject)["customer"]!!)
    }

    suspend fun customerLedger(id: Long): CustomerLedgerDto = decode(api.get("/customers/$id/ledger"))

    // ---- suppliers ----
    suspend fun suppliers(q: String?): List<SupplierDto> {
        val el = api.get("/suppliers", mapOf("q" to q))
        return json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(SupplierDto.serializer()),
            (el as kotlinx.serialization.json.JsonObject)["suppliers"] ?: kotlinx.serialization.json.JsonArray(emptyList()))
    }

    suspend fun createSupplier(name: String, phone: String?): SupplierDto {
        val body = buildJsonObject { put("name", name); put("phone", phone) }
        return json.decodeFromJsonElement(SupplierDto.serializer(),
            (api.post("/suppliers", body.toString()) as kotlinx.serialization.json.JsonObject)["supplier"]!!)
    }

    suspend fun updateSupplier(id: Long, name: String, phone: String?): SupplierDto {
        val body = buildJsonObject { put("name", name); put("phone", phone) }
        return json.decodeFromJsonElement(SupplierDto.serializer(),
            (api.put("/suppliers/$id", body.toString()) as kotlinx.serialization.json.JsonObject)["supplier"]!!)
    }

    suspend fun supplierInvoices(supplierId: Long): List<InvoiceDto> {
        val el = api.get("/suppliers/$supplierId/invoices")
        return json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(InvoiceDto.serializer()),
            (el as kotlinx.serialization.json.JsonObject)["invoices"] ?: kotlinx.serialization.json.JsonArray(emptyList()))
    }

    suspend fun createInvoice(supplierId: Long, invoiceNo: String?, invoiceDate: String, imageDataUrl: String?): InvoiceDto {
        val body = buildJsonObject {
            put("invoice_no", invoiceNo)
            put("invoice_date", invoiceDate)
            put("image_data_url", imageDataUrl)
        }
        return json.decodeFromJsonElement(InvoiceDto.serializer(),
            (api.post("/suppliers/$supplierId/invoices", body.toString()) as kotlinx.serialization.json.JsonObject)["invoice"]!!)
    }

    suspend fun updateInvoice(id: Long, invoiceNo: String?, invoiceDate: String, imageDataUrl: String?): InvoiceDto {
        val body = buildJsonObject {
            put("invoice_no", invoiceNo)
            put("invoice_date", invoiceDate)
            put("image_data_url", imageDataUrl)
        }
        return json.decodeFromJsonElement(InvoiceDto.serializer(),
            (api.put("/supplier-invoices/$id", body.toString()) as kotlinx.serialization.json.JsonObject)["invoice"]!!)
    }

    suspend fun deleteInvoice(id: Long) { api.del("/supplier-invoices/$id") }

    // ---- products ----
    suspend fun products(
        q: String?, lowStock: Boolean = false, includeInactive: Boolean = false,
        kind: String? = null, images: Boolean = false
    ): List<ProductDto> {
        val el = api.get("/products", mapOf(
            "q" to q,
            "lowStock" to (if (lowStock) "1" else null),
            "active" to (if (includeInactive) "0" else null),
            "kind" to kind,
            "images" to (if (images) "1" else null)
        ))
        return json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(ProductDto.serializer()),
            (el as kotlinx.serialization.json.JsonObject)["products"] ?: kotlinx.serialization.json.JsonArray(emptyList()))
    }

    suspend fun product(productBody: String): ProductDto {
        val res = api.post("/products", productBody)
        return json.decodeFromJsonElement(ProductDto.serializer(), (res as kotlinx.serialization.json.JsonObject)["product"]!!)
    }

    suspend fun updateProduct(id: Long, productBody: String): ProductDto {
        val res = api.put("/products/$id", productBody)
        return json.decodeFromJsonElement(ProductDto.serializer(), (res as kotlinx.serialization.json.JsonObject)["product"]!!)
    }

    suspend fun deleteProduct(id: Long) { api.del("/products/$id") }

    suspend fun productHistory(id: Long): ProductHistoryDto = decode(api.get("/products/$id/history"))

    // ---- expense categories ----
    suspend fun expenseCategories(): List<ExpenseCategoryDto> {
        val el = api.get("/expense-categories")
        return json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(ExpenseCategoryDto.serializer()),
            (el as kotlinx.serialization.json.JsonObject)["categories"] ?: kotlinx.serialization.json.JsonArray(emptyList()))
    }

    // ---- entries ----
    suspend fun entries(
        from: String?, to: String?, type: String?, q: String?, trash: Boolean = false,
        page: Int = 1, limit: Int = 20
    ): EntriesListDto = decode(api.get("/entries", mapOf(
        "from" to from, "to" to to, "type" to type, "q" to q,
        "trash" to (if (trash) "1" else null), "page" to page.toString(), "limit" to limit.toString()
    )))

    suspend fun entryDetail(id: Long): EntryDto =
        json.decodeFromJsonElement(EntryDto.serializer(), (api.get("/entries/$id") as kotlinx.serialization.json.JsonObject)["entry"]!!)

    suspend fun saveEntry(payloadJson: String, entryId: Long? = null): EntryDto {
        val res = if (entryId == null) api.post("/entries", payloadJson) else api.put("/entries/$entryId", payloadJson)
        return json.decodeFromJsonElement(EntryDto.serializer(), (res as kotlinx.serialization.json.JsonObject)["entry"]!!)
    }

    suspend fun deleteEntry(id: Long) { api.del("/entries/$id") }

    suspend fun restoreEntry(id: Long, force: Boolean): EntryDto {
        val body = buildJsonObject { put("force", force) }
        val res = api.post("/entries/$id/restore", body.toString())
        return json.decodeFromJsonElement(EntryDto.serializer(), (res as kotlinx.serialization.json.JsonObject)["entry"]!!)
    }

    suspend fun topSales(type: String, limit: Int = 10): List<TopItemDto> {
        val el = api.get("/reports/top-sales", mapOf("type" to type, "limit" to limit.toString()))
        return json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(TopItemDto.serializer()),
            (el as kotlinx.serialization.json.JsonObject)["items"] ?: kotlinx.serialization.json.JsonArray(emptyList()))
    }

    // ---- accounts / dues / dashboard ----
    suspend fun accounts(): AccountsDto = decode(api.get("/accounts"))
    suspend fun dues(): DuesDto = decode(api.get("/dues"))
    suspend fun loanParties(): LoanPartiesDto = decode(api.get("/loans/parties"))
    suspend fun dashboard(): DashboardDto = decode(api.get("/dashboard"))

    suspend fun backup(): Pair<ByteArray, String> = api.download("/backup")

    // ---- reports ----
    suspend fun reportsSummary(from: String, to: String, group: String): SummaryRespDto =
        decode(api.get("/reports/summary", mapOf("from" to from, "to" to to, "group" to group)))

    suspend fun reportsProducts(from: String, to: String): ProductReportRespDto =
        decode(api.get("/reports/products", mapOf("from" to from, "to" to to)))

    suspend fun reportsExpenses(from: String, to: String): ExpenseReportRespDto =
        decode(api.get("/reports/expenses", mapOf("from" to from, "to" to to)))

    suspend fun accountStatement(account: String, from: String?, to: String?, wallet: String?): StatementRespDto =
        decode(api.get("/accounts/$account/statement", mapOf("from" to from, "to" to to, "wallet" to wallet)))

    suspend fun position(date: String): PositionDto =
        decode(api.get("/reports/position", mapOf("date" to date)))

    suspend fun snapshots(date: String): SnapshotsRespDto =
        decode(api.get("/snapshots", mapOf("date" to date)))

    suspend fun saveSnapshots(date: String, amounts: Map<String, Long>) {
        val body = buildJsonObject {
            put("date", date)
            put("amounts", buildJsonObject { amounts.forEach { (k, v) -> put(k, v) } })
        }
        api.post("/snapshots", body.toString())
    }

    suspend fun deleteSnapshots(date: String) { api.del("/snapshots", mapOf("date" to date)) }

    // ---- restore (chunked) ----
    suspend fun restoreBegin(password: String, format: String, version: Int, exportedAt: String): String {
        val body = buildJsonObject {
            put("current_password", password)
            put("format", format)
            put("version", version)
            put("exported_at", exportedAt)
        }
        val res = api.post("/restore/begin", body.toString()) as kotlinx.serialization.json.JsonObject
        return (res["token"] as kotlinx.serialization.json.JsonPrimitive).content
    }

    suspend fun restoreChunk(token: String, table: String, rows: String, done: Boolean) {
        api.post("/restore/chunk", """{"token":"$token","table":"$table","rows":$rows,"done":$done}""")
    }

    suspend fun restoreFinish(token: String, password: String) {
        val body = buildJsonObject { put("token", token); put("current_password", password) }
        api.post("/restore/finish", body.toString())
    }
}

@kotlinx.serialization.Serializable
data class TopItemDto(val label: String, val count: Int = 0, val product_id: Long? = null)