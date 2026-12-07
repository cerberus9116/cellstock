package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.data.model.CellPart
import com.example.data.model.CustomBrand
import com.example.data.model.MovementType
import com.example.data.model.PartFormInput
import com.example.data.model.StockMovement
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class InventoryRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireAuthenticatedUser(expectedUserId: String): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("Sessão expirada. Entre com o Google novamente.")
    check(uid == expectedUserId) { "Usuário alterado; operação cancelada por segurança." }
    return uid
  }

  fun observeParts(userId: String): Flow<List<CellPart>> {
    val path = "users/$userId/parts"
    return db.collection("users").document(userId).collection("parts")
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          CellPart::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedWith(
          compareByDescending<CellPart> { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            .thenBy { it.name.lowercase() }
        )
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
      }
  }

  fun observeMovements(userId: String): Flow<List<StockMovement>> {
    val path = "users/$userId/movements"
    return db.collection("users").document(userId).collection("movements")
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          StockMovement::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
      }
  }

  fun observeBrands(userId: String): Flow<List<CustomBrand>> {
    val path = "users/$userId/brands"
    return db.collection("users").document(userId).collection("brands")
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          CustomBrand::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedBy { it.name.lowercase() }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
      }
  }

  suspend fun addPart(userId: String, input: PartFormInput): Result<String> {
    var docPath = "users/$userId/parts"
    return try {
      val uid = requireAuthenticatedUser(userId)
      val sanitized = sanitizeAndValidateInput(input)
      val partsCol = db.collection("users").document(uid).collection("parts")
      val partRef = partsCol.document()
      docPath = partRef.path

      val partPayload = mapOf(
        "userId" to uid,
        "name" to sanitized.name,
        "category" to sanitized.category.name,
        "brand" to sanitized.brand,
        "compatibleModel" to sanitized.compatibleModel,
        "sku" to sanitized.sku,
        "quality" to sanitized.quality,
        "location" to sanitized.location,
        "quantity" to sanitized.quantity,
        "minStock" to sanitized.minStock,
        "costPrice" to sanitized.costPrice,
        "salePrice" to sanitized.salePrice,
        "notes" to sanitized.notes,
        "photoBase64" to sanitized.photoBase64,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.set(partRef, partPayload)

      if (sanitized.quantity > 0L) {
        val movRef = db.collection("users").document(uid).collection("movements").document()
        batch.set(
          movRef,
          mapOf(
            "userId" to uid,
            "partId" to partRef.id,
            "partName" to sanitized.name,
            "partSku" to sanitized.sku,
            "type" to MovementType.IN.name,
            "quantityDelta" to sanitized.quantity,
            "previousQuantity" to 0L,
            "newQuantity" to sanitized.quantity,
            "reason" to "Cadastro inicial em estoque",
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      batch.commit().await()
      Result.success(partRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePart(
    userId: String,
    previousPart: CellPart,
    input: PartFormInput,
  ): Result<Unit> {
    val partId = previousPart.id
    val docPath = "users/$userId/parts/$partId"
    return try {
      val uid = requireAuthenticatedUser(userId)
      require(partId.isNotBlank()) { "ID da peça inválido." }
      val sanitized = sanitizeAndValidateInput(input)

      val partRef = db.collection("users").document(uid).collection("parts").document(partId)
      val updatePayload = mapOf(
        "name" to sanitized.name,
        "category" to sanitized.category.name,
        "brand" to sanitized.brand,
        "compatibleModel" to sanitized.compatibleModel,
        "sku" to sanitized.sku,
        "quality" to sanitized.quality,
        "location" to sanitized.location,
        "quantity" to sanitized.quantity,
        "minStock" to sanitized.minStock,
        "costPrice" to sanitized.costPrice,
        "salePrice" to sanitized.salePrice,
        "notes" to sanitized.notes,
        "photoBase64" to sanitized.photoBase64,
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.update(partRef, updatePayload)

      val delta = sanitized.quantity - previousPart.quantity
      if (delta != 0L) {
        val movRef = db.collection("users").document(uid).collection("movements").document()
        val movementType = if (delta > 0L) MovementType.IN else MovementType.OUT
        batch.set(
          movRef,
          mapOf(
            "userId" to uid,
            "partId" to partId,
            "partName" to sanitized.name,
            "partSku" to sanitized.sku,
            "type" to MovementType.ADJUSTMENT.name,
            "quantityDelta" to delta,
            "previousQuantity" to previousPart.quantity,
            "newQuantity" to sanitized.quantity,
            "reason" to if (movementType == MovementType.IN) "Ajuste manual (edição)" else "Baixa manual (edição)",
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun recordMovement(
    userId: String,
    part: CellPart,
    type: MovementType,
    amountOrTarget: Long,
    reason: String,
  ): Result<Unit> {
    val docPath = "users/$userId/parts/${part.id}"
    return try {
      val uid = requireAuthenticatedUser(userId)
      require(part.id.isNotBlank()) { "ID da peça inválido." }

      val newQty: Long
      val delta: Long
      when (type) {
        MovementType.IN -> {
          require(amountOrTarget in 1L..999_999L) { "A quantidade de entrada deve ser maior que zero." }
          newQty = (part.quantity + amountOrTarget).coerceAtMost(999_999L)
          delta = newQty - part.quantity
        }
        MovementType.OUT -> {
          require(amountOrTarget in 1L..999_999L) { "A quantidade de saída deve ser maior que zero." }
          require(part.quantity >= amountOrTarget) {
            "Estoque insuficiente (disponível: ${part.quantity} un.)."
          }
          newQty = part.quantity - amountOrTarget
          delta = -amountOrTarget
        }
        MovementType.ADJUSTMENT -> {
          require(amountOrTarget in 0L..999_999L) { "Quantidade ajustada inválida." }
          newQty = amountOrTarget
          delta = newQty - part.quantity
        }
      }

      require(delta != 0L) { "A quantidade informada é igual ao saldo atual." }

      val cleanReason = reason.trim().take(120).ifEmpty {
        when (type) {
          MovementType.IN -> "Reposição de estoque"
          MovementType.OUT -> "Saída para reparo"
          MovementType.ADJUSTMENT -> "Ajuste de inventário"
        }
      }

      val partRef = db.collection("users").document(uid).collection("parts").document(part.id)
      val movRef = db.collection("users").document(uid).collection("movements").document()

      val batch = db.batch()
      batch.update(
        partRef,
        mapOf(
          "quantity" to newQty,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        movRef,
        mapOf(
          "userId" to uid,
          "partId" to part.id,
          "partName" to part.name.take(80),
          "partSku" to part.sku.take(32),
          "type" to type.name,
          "quantityDelta" to delta,
          "previousQuantity" to part.quantity,
          "newQuantity" to newQty,
          "reason" to cleanReason,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePart(userId: String, partId: String): Result<Unit> {
    val docPath = "users/$userId/parts/$partId"
    return try {
      val uid = requireAuthenticatedUser(userId)
      require(partId.isNotBlank()) { "ID da peça inválido." }
      db.collection("users").document(uid).collection("parts").document(partId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addBrand(userId: String, rawName: String): Result<String> {
    var docPath = "users/$userId/brands"
    return try {
      val uid = requireAuthenticatedUser(userId)
      val cleanName = rawName.trim()
      require(cleanName.length in 1..40) { "O nome da marca deve ter entre 1 e 40 caracteres." }
      val docRef = db.collection("users").document(uid).collection("brands").document()
      docPath = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "name" to cleanName,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(cleanName)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteBrand(userId: String, brandId: String): Result<Unit> {
    val docPath = "users/$userId/brands/$brandId"
    return try {
      val uid = requireAuthenticatedUser(userId)
      require(brandId.isNotBlank()) { "ID da marca inválido." }
      db.collection("users").document(uid).collection("brands").document(brandId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private fun sanitizeAndValidateInput(input: PartFormInput): PartFormInput {
    val name = input.name.trim()
    val brand = input.brand.trim()
    val model = input.compatibleModel.trim()
    val sku = input.sku.trim()
    val quality = input.quality.trim()
    val location = input.location.trim()
    val notes = input.notes.trim()
    val photoBase64 = input.photoBase64.trim()

    require(name.length in 1..80) { "O nome da peça deve ter entre 1 e 80 caracteres." }
    require(brand.length in 1..40) { "A marca deve ter entre 1 e 40 caracteres." }
    require(model.length in 1..60) { "O modelo compatível deve ter entre 1 e 60 caracteres." }
    require(sku.length <= 32) { "O código SKU deve ter no máximo 32 caracteres." }
    require(quality.length <= 30) { "A qualidade deve ter no máximo 30 caracteres." }
    require(location.length <= 40) { "A localização deve ter no máximo 40 caracteres." }
    require(notes.length <= 300) { "As observações devem ter no máximo 300 caracteres." }
    require(photoBase64.length <= 180_000) { "A foto selecionada excede o limite permitido." }
    require(input.quantity in 0L..999_999L) { "Quantidade deve estar entre 0 e 999.999." }
    require(input.minStock in 0L..999_999L) { "Estoque mínimo deve estar entre 0 e 999.999." }
    require(input.costPrice in 0.0..9_999_999.0) { "Preço de custo inválido." }
    require(input.salePrice in 0.0..9_999_999.0) { "Preço de venda inválido." }

    return input.copy(
      name = name,
      brand = brand,
      compatibleModel = model,
      sku = sku,
      quality = quality,
      location = location,
      notes = notes,
      photoBase64 = photoBase64,
    )
  }
}
