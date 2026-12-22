package pl.shooter.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.shooter.app.GameViewModel
import net.openid.appauth.AuthorizationService
import pl.shooter.app.R
import pl.shooter.app.auth.CognitoAuth
import pl.shooter.app.game.UiState

@StringRes
fun messageRes(code: String): Int = when (code) {
    "brak_konfiguracji" -> R.string.err_brak_konfiguracji
    "login" -> R.string.err_login
    "auth" -> R.string.err_auth
    "inna_sesja" -> R.string.err_inna_sesja
    "polaczenie" -> R.string.err_polaczenie
    "imie" -> R.string.err_imie
    "zajety" -> R.string.err_zajety
    "przeciwnicy" -> R.string.err_przeciwnicy
    "niedostepny" -> R.string.err_niedostepny
    "gra" -> R.string.err_gra
    "za_szybko" -> R.string.err_za_szybko
    "cel" -> R.string.err_cel
    "martwy" -> R.string.err_martwy
    "detektor" -> R.string.err_detektor
    "anulowana" -> R.string.err_anulowana
    else -> R.string.err_inny
}

@Composable
fun MessageText(code: String?) {
    if (code != null) {
        Text(stringResource(messageRes(code)), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp))
    }
}

@Composable
fun LoginScreen(s: UiState, vm: GameViewModel) {
    val context = LocalContext.current
    val service = remember { AuthorizationService(context) }
    DisposableEffect(service) { onDispose { service.dispose() } }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == Activity.RESULT_OK && data != null) vm.onAuthResult(service, data) else vm.loginCancelled()
    }
    ScreenColumn {
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.displayMedium)
        Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 32.dp))
        if (s.busy) {
            CircularProgressIndicator()
            Text(stringResource(R.string.logging_in), modifier = Modifier.padding(top = 12.dp))
        } else {
            BigButton(stringResource(R.string.login_button), {
                if (vm.beginLogin()) {
                    try {
                        launcher.launch(CognitoAuth.requestIntent(service))
                    } catch (e: ActivityNotFoundException) { // brak przeglądarki / Custom Tabs
                        vm.loginFailed()
                    }
                }
            })
        }
        MessageText(s.message)
    }
}

@Composable
fun NameScreen(s: UiState, vm: GameViewModel) {
    var name by rememberSaveable { mutableStateOf(s.myName) }
    ScreenColumn {
        Text(stringResource(R.string.name_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = name, onValueChange = { name = it.take(20) }, singleLine = true,
            label = { Text(stringResource(R.string.name_label)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        )
        BigButton(stringResource(R.string.name_ok), { vm.setName(name) }, enabled = name.trim().length >= 2 && !s.busy)
        MessageText(s.message)
    }
}

@Composable
fun LobbyScreen(s: UiState, vm: GameViewModel) {
    ScreenColumn(verticalArrangement = Arrangement.Top) {
        Text(stringResource(R.string.lobby_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.lobby_hello, s.myName), modifier = Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center)
        MessageText(s.message)
        if (s.lobby.isEmpty()) {
            Text(stringResource(R.string.lobby_empty), modifier = Modifier.weight(1f).padding(top = 24.dp), textAlign = TextAlign.Center)
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(s.lobby, key = { it.id }) { p ->
                    val free = p.status == "lobby"
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(enabled = free) { vm.toggle(p.id) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = p.id in s.selected, onCheckedChange = { vm.toggle(p.id) }, enabled = free)
                        Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (!free) Text(stringResource(R.string.lobby_busy), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        BigButton(stringResource(R.string.lobby_play), { vm.startGame() }, enabled = s.selected.isNotEmpty())
    }
    s.invite?.let { inv ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.invite_title)) },
            text = { Text(stringResource(R.string.invite_text, inv.from, inv.players.joinToString { it.name })) },
            confirmButton = { TextButton(onClick = { vm.acceptInvite() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.invite_accept)) } },
            dismissButton = { TextButton(onClick = { vm.declineInvite() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.invite_decline)) } },
        )
    }
}

@Composable
fun WaitingScreen(s: UiState, vm: GameViewModel) {
    val g = s.game
    ScreenColumn {
        Text(stringResource(R.string.waiting_title), style = MaterialTheme.typography.headlineMedium)
        if (g != null) {
            Text(g.players.joinToString { it.name }, modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
            Text(stringResource(R.string.waiting_count, g.ready, g.total), modifier = Modifier.padding(vertical = 16.dp))
        }
        CircularProgressIndicator()
        Column(Modifier.padding(top = 32.dp)) { SecondaryButton(stringResource(R.string.waiting_cancel), { vm.cancelWaiting() }) }
    }
}

@Composable
fun ResultScreen(s: UiState, vm: GameViewModel) {
    val r = s.result
    ScreenColumn {
        val text = when {
            r == null || r.winner == null -> stringResource(R.string.result_none)
            r.iWon -> stringResource(R.string.result_won)
            else -> stringResource(R.string.result_lost, r.winner.name)
        }
        Text(text, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 32.dp))
        BigButton(stringResource(R.string.result_back), { vm.backToLobby() })
    }
}
