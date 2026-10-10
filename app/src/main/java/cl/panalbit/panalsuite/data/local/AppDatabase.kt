package cl.panalbit.panalsuite.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TicketEntity::class,
        CommentEntity::class,
        HistoryEntity::class,
        PendingChangeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ticketDao(): TicketDao
    abstract fun commentDao(): CommentDao
    abstract fun historyDao(): HistoryDao
    abstract fun pendingChangeDao(): PendingChangeDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "panalsuite.db"
                ).build().also { instance = it }
            }
    }
}

