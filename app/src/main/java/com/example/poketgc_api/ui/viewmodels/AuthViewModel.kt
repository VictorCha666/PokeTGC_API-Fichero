import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.poketgc_api.Data.AuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


data class AuthUiState(
    val isLoggedIn: Boolean = false,
    val userName: String? = null,
    val error: String? = null
)
class AuthViewModel(private val authManager: AuthManager) : ViewModel()
{
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun loginWithGoogle() {
        viewModelScope.launch {
            val nombreUsuario = authManager.ejecutarLoginGoogle()
            if (nombreUsuario != null) {
                _uiState.update { it.copy(isLoggedIn = true, userName = nombreUsuario) }
            } else {
                // Aquí podrías manejar el error si el login falla o se cancela
                Log.d("Auth", "El login falló o el usuario canceló")
            }
        }
    }

    fun logout() {
        _uiState.update { AuthUiState() } // Resetea el estado
    }
}
