sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Home : Screen("home")
    object CreatePoll : Screen("create_poll")
    object PollResults : Screen("poll_results/{pollId}") {
        fun routeWith(pollId: String) = "poll_results/$pollId"
    }
    object Quarantine : Screen("quarantine/{pollId}") {
        fun routeWith(pollId: String) = "quarantine/$pollId"
    }
    object Settings : Screen("settings")
    object Archive : Screen("archive")
    object Users : Screen("users")
    object Apps : Screen("apps")
}
