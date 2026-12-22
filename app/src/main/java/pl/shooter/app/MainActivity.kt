package pl.shooter.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import pl.shooter.app.game.Screen
import pl.shooter.app.ui.LobbyScreen
import pl.shooter.app.ui.LoginScreen
import pl.shooter.app.ui.NameScreen
import pl.shooter.app.ui.PlayScreen
import pl.shooter.app.ui.ResultScreen
import pl.shooter.app.ui.ShooterTheme
import pl.shooter.app.ui.WaitingScreen

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ShooterTheme { Root(vm) } }
    }
}

@Composable
fun Root(vm: GameViewModel) {
    val s by vm.state.collectAsState()
    when (s.screen) {
        Screen.Login -> LoginScreen(s, vm)
        Screen.Name -> NameScreen(s, vm)
        Screen.Lobby -> LobbyScreen(s, vm)
        Screen.Waiting -> WaitingScreen(s, vm)
        Screen.Playing -> PlayScreen(s, vm)
        Screen.Result -> ResultScreen(s, vm)
    }
}
