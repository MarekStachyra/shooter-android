package pl.shooter.app.auth

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import pl.shooter.app.BuildConfig
import kotlin.coroutines.resume

/** Logowanie Google przez Cognito (Hosted UI, kod + PKCE w Chrome Custom Tab) — jak w umowMi, własny klient aplikacji. */
object CognitoAuth {
    const val REDIRECT = "pl.shooter.app://callback"

    val configured: Boolean get() = BuildConfig.COGNITO_DOMAIN.isNotBlank() && BuildConfig.COGNITO_CLIENT_ID.isNotBlank()

    fun requestIntent(service: AuthorizationService): Intent {
        val d = BuildConfig.COGNITO_DOMAIN
        val conf = AuthorizationServiceConfiguration(Uri.parse("https://$d/oauth2/authorize"), Uri.parse("https://$d/oauth2/token"))
        val req = AuthorizationRequest.Builder(conf, BuildConfig.COGNITO_CLIENT_ID, ResponseTypeValues.CODE, Uri.parse(REDIRECT))
            .setScope("openid email")
            .setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT)
            .setAdditionalParameters(mapOf("identity_provider" to "Google"))
            .build()
        return service.getAuthorizationRequestIntent(req)
    }

    /** Wymienia kod z odpowiedzi na token dostępu (null przy błędzie lub anulowaniu). */
    suspend fun accessToken(service: AuthorizationService, data: Intent): String? {
        val response = AuthorizationResponse.fromIntent(data) ?: return null
        return suspendCancellableCoroutine { c ->
            // Błąd (access_denied, sieć) traktujemy jak brak tokenu; szczegółów nie logujemy.
            service.performTokenRequest(response.createTokenExchangeRequest()) { r, _ -> if (c.isActive) c.resume(r?.accessToken) }
            c.invokeOnCancellation { /* wynik i tak zostanie zignorowany */ }
        }
    }
}
