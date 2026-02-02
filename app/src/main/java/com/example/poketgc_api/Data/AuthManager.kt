package com.example.poketgc_api.Data

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Base64

class AuthManager(private val context: Context) {

    private val credentialManager = CredentialManager.create(context)
    private val TAG = "AuthManager"

    //ID real de Google Cloud
    private val webClientId = "676649721418-4uf1ig6ighu5itt1h7km73lddh54n8h3.apps.googleusercontent.com"

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun ejecutarLoginGoogle(): String? {
        return withContext(Dispatchers.IO) {
            try {
                // 1. Generar Nonce de seguridad
                val nonce = generateSecureRandomNonce()

                // 2. Configurar la opción de Google ID
                val googleIdOption: GetGoogleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false) // Permite elegir cualquier cuenta en pruebas
                    .setServerClientId(webClientId) // Tu ID de cliente
                    .setNonce(nonce) // El nonce que generamos abajo
                    .build()

                // 3. Crear la petición de credenciales
                val request: GetCredentialRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                // 4. Lanzar el selector de cuentas (esto abre la ventanita de Google)
                val result = credentialManager.getCredential(
                    request = request,
                    context = context
                )

                // 5. Extraer datos del usuario
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
                val nombreDePila = googleIdTokenCredential.displayName
                val usuarioEmail = googleIdTokenCredential.id

                Log.i(TAG, "¡Acceso exitoso para: $usuarioEmail!")
                return@withContext nombreDePila ?: usuarioEmail

            } catch (ex: GetCredentialException) {
                Log.e(TAG, "Error de Google: ${ex.message}")
                return@withContext "Entrenador Invitado (Demo)" //por si falla el oficial
            } catch (ex: Exception) {
                Log.e(TAG, "Error inesperado: ${ex.message}")
                return@withContext null
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun generateSecureRandomNonce(): String {
        val randomBytes = ByteArray(32)
        SecureRandom.getInstanceStrong().nextBytes(randomBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes)
    }
}