package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PartCategory(
  val labelPt: String,
  val shortLabelPt: String,
) {
  DISPLAY("Telas / Displays", "Telas"),
  BATTERY("Baterias", "Baterias"),
  CHARGING_PORT("Conectores de Carga", "Conectores"),
  CAMERA("Câmeras", "Câmeras"),
  HOUSING("Carcaças / Tampas", "Carcaças"),
  FLEX_BOARD("Placas / Flex", "Placas/Flex"),
  OTHER("Outros Componentes", "Outros");

  companion object {
    fun fromRaw(raw: String?): PartCategory =
      entries.firstOrNull { it.name == raw } ?: OTHER
  }
}

enum class MovementType(val labelPt: String) {
  IN("Entrada"),
  OUT("Saída"),
  ADJUSTMENT("Ajuste");

  companion object {
    fun fromRaw(raw: String?): MovementType =
      entries.firstOrNull { it.name == raw } ?: ADJUSTMENT
  }
}

@Keep
@IgnoreExtraProperties
data class CellPart(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val category: String = PartCategory.DISPLAY.name,
  val brand: String = "",
  val compatibleModel: String = "",
  val sku: String = "",
  val quality: String = "",
  val location: String = "",
  val quantity: Long = 0L,
  val minStock: Long = 2L,
  val costPrice: Double = 0.0,
  val salePrice: Double = 0.0,
  val notes: String = "",
  val photoBase64: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

val CellPart.categoryEnum: PartCategory
  get() = PartCategory.fromRaw(category)

val CellPart.isOutOfStock: Boolean
  get() = quantity <= 0L

val CellPart.isLowStock: Boolean
  get() = quantity in 1L..minStock

@Keep
@IgnoreExtraProperties
data class StockMovement(
  @DocumentId val id: String = "",
  val userId: String = "",
  val partId: String = "",
  val partName: String = "",
  val partSku: String = "",
  val type: String = MovementType.IN.name,
  val quantityDelta: Long = 0L,
  val previousQuantity: Long = 0L,
  val newQuantity: Long = 0L,
  val reason: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

val StockMovement.typeEnum: MovementType
  get() = MovementType.fromRaw(type)

data class PartFormInput(
  val name: String,
  val category: PartCategory,
  val brand: String,
  val compatibleModel: String,
  val sku: String,
  val quality: String,
  val location: String,
  val quantity: Long,
  val minStock: Long,
  val costPrice: Double,
  val salePrice: Double,
  val notes: String,
  val photoBase64: String = "",
)

@Keep
@IgnoreExtraProperties
data class CustomBrand(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

val DEFAULT_PHONE_BRANDS = listOf(
  "Apple",
  "Samsung",
  "Xiaomi",
  "Motorola",
  "Realme",
  "LG",
  "Poco",
  "Infinix",
  "Asus",
  "Nokia",
)
