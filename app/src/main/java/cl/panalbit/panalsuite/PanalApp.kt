package cl.panalbit.panalsuite

import android.app.Application
import android.content.Context
import androidx.fragment.app.Fragment
import cl.panalbit.panalsuite.data.local.AppDatabase
import cl.panalbit.panalsuite.data.local.SessionManager
import cl.panalbit.panalsuite.data.remote.ApiClient
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.TicketRepository

class AppContainer(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val api = ApiClient.create(context)
    val sessionManager = SessionManager(context)
    val authRepository = AuthRepository(api, sessionManager, db)
    val ticketRepository = TicketRepository(api, db)
}

class PanalApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Shortcut so fragments can get their repositories. */
val Fragment.appContainer: AppContainer
    get() = (requireActivity().application as PanalApp).container