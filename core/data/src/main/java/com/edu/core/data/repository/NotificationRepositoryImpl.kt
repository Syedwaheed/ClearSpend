package com.edu.core.data.repository

import com.edu.core.database.dao.NotificationDao
import com.edu.core.database.entity.NotificationEntity
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationType
import com.edu.core.domain.repository.NotificationRepository
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.EmptyResult
import com.edu.core.domain.util.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant

private const val BASELINE_TYPE = "BASELINE"
private val RETENTION: Duration = Duration.ofDays(90)

/** Local notifications in Room. Exceptions stop here and become [Result.Error]. */
class NotificationRepositoryImpl(
    private val dao: NotificationDao,
    private val clock: Clock,
) : NotificationRepository {

    override fun observeNotifications(): Flow<Result<List<AppNotification>, DataError.LocalError>> =
        dao.observeVisible()
            .map<List<NotificationEntity>, Result<List<AppNotification>, DataError.LocalError>> { rows ->
                Result.Success(rows.mapNotNull { it.toDomain() })
            }
            .catch { emit(Result.Error(DataError.LocalError.DISKFULL)) }

    override fun observeHasUnread(): Flow<Boolean> = dao.observeUnreadCount()
        .map { it > 0 }
        .catch { emit(false) }
        .distinctUntilChanged()

    override suspend fun record(
        notifications: List<AppNotification>,
    ): Result<List<AppNotification>, DataError.LocalError> = guarded {
        val unique = notifications.distinctBy { it.id }
        val rowIds = dao.insertNew(unique.map { it.toEntity() })
        dao.deleteOlderThan(clock.instant().minus(RETENTION).toEpochMilli(), BASELINE_TYPE)
        unique.filterIndexed { index, notification -> rowIds[index] != -1L && !notification.isHidden }
    }

    override suspend fun markAllRead(): EmptyResult<DataError.LocalError> = guarded { dao.markAllRead() }

    override suspend fun hasBaseline(accountId: String): Boolean =
        (guarded { dao.exists(baselineId(accountId)) } as? Result.Success)?.data ?: false

    override suspend fun saveBaseline(accountId: String) {
        guarded {
            dao.insertNew(
                listOf(
                    NotificationEntity(baselineId(accountId), BASELINE_TYPE, clock.millis(), "0", "", isRead = true, isHidden = true),
                ),
            )
        }
    }

    private fun baselineId(accountId: String) = "baseline:$accountId"

    private suspend fun <T> guarded(block: suspend () -> T): Result<T, DataError.LocalError> = try {
        Result.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.LocalError.DISKFULL)
    }

    private fun AppNotification.toEntity() = NotificationEntity(
        id = id,
        type = type.name,
        occurredAtEpochMillis = occurredAt.toEpochMilli(),
        amount = amount.toPlainString(),
        counterparty = counterparty,
        isRead = isRead,
        isHidden = isHidden,
    )

    private fun NotificationEntity.toDomain(): AppNotification? {
        val type = NotificationType.entries.firstOrNull { it.name == type } ?: return null
        return AppNotification(
            id = id,
            type = type,
            occurredAt = Instant.ofEpochMilli(occurredAtEpochMillis),
            amount = BigDecimal(amount),
            counterparty = counterparty,
            isRead = isRead,
            isHidden = isHidden,
        )
    }
}
