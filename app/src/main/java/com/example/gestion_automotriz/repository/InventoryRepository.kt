package com.example.gestion_automotriz.repository

import com.example.gestion_automotriz.data.remote.BackendApiService
import com.example.gestion_automotriz.data.remote.BackendRetrofitInstance
import com.example.gestion_automotriz.model.*
import kotlinx.coroutines.flow.Flow

class AuthRepository {
    fun login(credentials: LoginCredentials): Result<UserSession> {
        return when {
            credentials.username.equals("admin", ignoreCase = true) && credentials.pin == "1234" -> {
                Result.success(UserSession("1", "Propietario Taller", UserRole.PROPIETARIO))
            }
            credentials.username.equals("operador", ignoreCase = true) && credentials.pin == "0000" -> {
                Result.success(UserSession("2", "Asistente Mecánico", UserRole.OPERADOR))
            }
            else -> Result.failure(Exception("Credenciales incorrectas (Pruebe admin/1234 o operador/0000)"))
        }
    }
}
private val DEFAULT_PROVIDERS = listOf(
    ProviderEntity("PROV-01", "Repuestos Santiago SpA", "Carlos Soto", "ventas@repuestossantiago.cl", "+56912345678", "Repuestos Generales"),
    ProviderEntity("PROV-02", "Frenos y Partes Chile", "Ana María Silva", "contacto@frenoschile.cl", "+56987654321", "Frenos y Suspensión"),
    ProviderEntity("PROV-03", "Lubricantes del Sur", "Jorge Morales", "pedidos@lubricantesdelsur.cl", "+56955554433", "Aceites y Fluidos")
)

private val DEFAULT_PRODUCTS = listOf(
    ProductEntity("ACE-10W40", "Aceite Sintético 10W40 4L", "Bidón de 4 Litros Castrol Edge", "Lubricantes", "Castrol", currentStock = 3, minStock = 5, targetStock = 20, purchasePrice = 18500.0, salePrice = 26900.0, providerId = "PROV-03", locationZone = "A", locationShelf = "Estante 1", locationPosition = "Nivel 2"),
    ProductEntity("FIL-ACE-01", "Filtro de Aceite Universal", "Filtro metálico motor 1.6-2.0", "Filtros", "Mann Filter", currentStock = 2, minStock = 8, targetStock = 15, purchasePrice = 4500.0, salePrice = 8900.0, providerId = "PROV-01", locationZone = "A", locationShelf = "Estante 2", locationPosition = "Nivel 1"),
    ProductEntity("PAST-FR-01", "Pastillas de Freno Delanteras", "Juego pastillas cerámicas delanteras", "Frenos", "Brembo", currentStock = 1, minStock = 4, targetStock = 10, purchasePrice = 22000.0, salePrice = 34900.0, providerId = "PROV-02", locationZone = "B", locationShelf = "Estante 3", locationPosition = "Nivel 3"),
    ProductEntity("LIQ-FR-500", "Líquido de Frenos DOT4 500ml", "Botella 500ml frenos hidráulicos", "Fluidos", "Bosch", currentStock = 12, minStock = 5, targetStock = 20, purchasePrice = 3800.0, salePrice = 6500.0, providerId = "PROV-02", locationZone = "B", locationShelf = "Estante 1", locationPosition = "Nivel 4"),
    ProductEntity("AMORT-DEL", "Amortiguador Delantero Izq/Der", "Amortiguador de gas reforzado", "Suspensión", "Monroe", currentStock = 0, minStock = 2, targetStock = 6, purchasePrice = 45000.0, salePrice = 68900.0, providerId = "PROV-02", locationZone = "C", locationShelf = "Estante 2", locationPosition = "Nivel 1"),
    ProductEntity("BUJ-IRID", "Bujía de Iridio Alto Rendimiento", "Pack x4 bujías de iridio", "Encendido", "NGK", currentStock = 4, minStock = 6, targetStock = 16, purchasePrice = 12000.0, salePrice = 18900.0, providerId = "PROV-01", locationZone = "A", locationShelf = "Estante 3", locationPosition = "Nivel 2")
)
class InventoryRepository(
    private val db: AppDatabase,
    private val backendApi: BackendApiService = BackendRetrofitInstance.api,
) {
    fun getAllProducts(): Flow<List<ProductEntity>> = db.productDao().getAllProducts()
    fun getLowStockProducts(): Flow<List<ProductEntity>> = db.productDao().getLowStockProducts()
    fun getAllMovements(): Flow<List<MovementEntity>> = db.movementDao().getAllMovements()
    fun getAllProviders(): Flow<List<ProviderEntity>> = db.providerDao().getAllProviders()

    suspend fun syncFromBackend() {
        runCatching {
            backendApi.getProveedores().forEach { db.providerDao().insertProvider(it) }
            backendApi.getProductos().forEach { db.productDao().insertOrUpdateProduct(it) }
            backendApi.getMovimientos().forEach { db.movementDao().insertMovement(it) }
        }
        seedMockDataIfNeeded()
    }

    suspend fun seedMockDataIfNeeded() {
        if (db.productDao().getProductByCode("ACE-10W40") == null) {
            seedMockData()
        }
    }

    suspend fun seedMockData() {
        for (prov in DEFAULT_PROVIDERS) {
            db.providerDao().insertProvider(prov)
        }
        for (prod in DEFAULT_PRODUCTS) {
            db.productDao().insertOrUpdateProduct(prod)
        }
    }

    suspend fun saveProduct(product: ProductEntity) {
        val exists = db.productDao().getProductByCode(product.code) != null
        val saved = runCatching {
            if (exists) {
                backendApi.updateProducto(product.code, product)
            } else {
                backendApi.saveProducto(product)
            }
        }.getOrDefault(product)
        db.productDao().insertOrUpdateProduct(saved)
    }

    suspend fun deleteProduct(code: String) {
        runCatching { backendApi.deleteProducto(code) }
        db.productDao().deleteProduct(code)
    }

    suspend fun saveProvider(provider: ProviderEntity) {
        val saved = runCatching { backendApi.saveProveedor(provider) }.getOrDefault(provider)
        db.providerDao().insertProvider(saved)
    }

    suspend fun deleteProvider(id: String) {
        runCatching { backendApi.deleteProveedor(id) }
        db.providerDao().deleteProvider(id)
    }

    suspend fun getProviderById(id: String): ProviderEntity? {
        return db.providerDao().getProviderById(id)
    }

    suspend fun registerMovement(
        code: String,
        qty: Int,
        type: String,
        reason: String,
        userId: String
    ): Result<Unit> {
        if (qty <= 0) return Result.failure(Exception("La cantidad debe ser mayor a cero"))

        val product = db.productDao().getProductByCode(code)
            ?: return Result.failure(Exception("El producto con código $code no existe"))

        val isOutflow = type in listOf("VENTA", "CONSUMO", "DEVOLUCION")

        if (isOutflow && product.currentStock < qty) {
            return Result.failure(Exception("Stock insuficiente. Disponible: ${product.currentStock}, Solicitado: $qty"))
        }

        val previousStock = product.currentStock
        val resultingStock = if (isOutflow) previousStock - qty else previousStock + qty
        val now = System.currentTimeMillis()

        val movement = MovementEntity(
            productCode = code,
            movementType = type,
            quantity = qty,
            timestamp = now,
            reason = reason,
            previousStock = previousStock,
            resultingStock = resultingStock,
            registeredByUserId = userId
        )

        val remoteResult = runCatching { backendApi.createMovimiento(movement) }
        val finalMovement = remoteResult.getOrDefault(movement)

        db.productDao().updateStock(code, resultingStock, now)
        db.movementDao().insertMovement(finalMovement)

        return Result.success(Unit)
    }
}