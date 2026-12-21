package org.aetherfeed.shared.vault

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver

/** Creates an unencrypted SQLite driver until encryption module is added.
 * [GAP] See GAPS.md §1 for vault encryption path — currently using plain JdbcSqliteDriver.
 */
public class VaultEncryptedDriver(
    private val databasePath: String,
    private val passphrase: ByteArray? = null
) : SqlDriver {
    
    /** Use plain SQLite until SQLCipher module is integrated. Passphrase ignored for now. */
    private val delegate: JdbcSqliteDriver by lazy {
        if (databasePath == ":memory:") {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        } else {
            JdbcSqliteDriver("jdbc:sqlite:${java.nio.file.Paths.get(databasePath)}")
        }
    }

    override fun close(): Unit = delegate.close()
    override fun execute(identifier: Int?, sql: String, parameters: Int, binders: (app.cash.sqldelight.db.SqlPreparedStatement.() -> Unit)?): app.cash.sqldelight.db.QueryResult<Long> = 
        delegate.execute(identifier, sql, parameters, binders)
    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (app.cash.sqldelight.db.SqlCursor) -> app.cash.sqldelight.db.QueryResult<R>,
        parameters: Int,
        binders: (app.cash.sqldelight.db.SqlPreparedStatement.() -> Unit)?
    ): app.cash.sqldelight.db.QueryResult<R> = delegate.executeQuery(identifier, sql, mapper, parameters, binders)
    override fun currentTransaction(): app.cash.sqldelight.Transacter.Transaction? = delegate.currentTransaction()
    override fun addListener(vararg queryKeys: String, listener: app.cash.sqldelight.Query.Listener): Unit = delegate.addListener(*queryKeys, listener = listener)
    override fun removeListener(vararg queryKeys: String, listener: app.cash.sqldelight.Query.Listener): Unit = delegate.removeListener(*queryKeys, listener = listener)
    override fun notifyListeners(vararg queryKeys: String): Unit = delegate.notifyListeners(*queryKeys)
    override fun newTransaction(): app.cash.sqldelight.db.QueryResult<app.cash.sqldelight.Transacter.Transaction> = delegate.newTransaction()
}

/** Factory for vault driver. Returns plain SQLite until encryption module is added. */
public fun createEncryptedVaultDriver(
    databaseName: String = "aetherfeed_vault",
    passphrase: String?
): SqlDriver {
    return VaultEncryptedDriver("data/$databaseName.db", passphrase?.toByteArray(Charsets.UTF_8))
}
