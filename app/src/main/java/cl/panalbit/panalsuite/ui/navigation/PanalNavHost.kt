package cl.panalbit.panalsuite.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.panalbit.panalsuite.AppContainer
import cl.panalbit.panalsuite.ui.login.LoginScreen
import cl.panalbit.panalsuite.ui.tickets.CreateTicketScreen
import cl.panalbit.panalsuite.ui.tickets.TicketDetailScreen
import cl.panalbit.panalsuite.ui.tickets.TicketListScreen

object Routes {
    const val LOGIN = "login"
    const val TICKETS = "tickets"
    const val DETAIL = "tickets/{ticketId}"
    const val CREATE = "create"

    fun detail(ticketId: String) = "tickets/$ticketId"
}

@Composable
fun PanalNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN,
        enterTransition = { slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut() }
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(container) {
                navController.navigate(Routes.TICKETS) { popUpTo(Routes.LOGIN) { inclusive = true } }
            }
        }
        composable(Routes.TICKETS) {
            TicketListScreen(
                container = container,
                onOpen = { navController.navigate(Routes.detail(it)) },
                onCreate = { navController.navigate(Routes.CREATE) },
                onLoggedOut = {
                    navController.navigate(Routes.LOGIN) { popUpTo(Routes.TICKETS) { inclusive = true } }
                }
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("ticketId") { type = NavType.StringType })
        ) { entry ->
            TicketDetailScreen(
                container = container,
                ticketId = entry.arguments?.getString("ticketId").orEmpty(),
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CREATE) {
            CreateTicketScreen(container = container, onBack = { navController.popBackStack() })
        }
    }
}
