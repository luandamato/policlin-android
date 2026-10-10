package br.com.policlinsaude.ui.activities.scheduleCentral

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.policlinsaude.data.local.SessionManager
import br.com.policlinsaude.data.models.ScheduleCentralBodyModel
import br.com.policlinsaude.data.models.ScheduleCentralResponseModel
import br.com.policlinsaude.data.repositories.AppRepository
import br.com.policlinsaude.util.helpers.SingleLiveEvent
import kotlinx.coroutines.launch

/** Eventos únicos da tela de central de agendamento. */
sealed interface ScheduleCentralEvent {
    data object Nothing : ScheduleCentralEvent
    data class ShowError(val message: String) : ScheduleCentralEvent
}

/**
 * ViewModel da central de agendamento.
 *
 * Migrado do legado `ScheduleCentralViewModel` (stack `com.policlinsaude.newfeature`),
 * que expunha `LiveData<ViewModelResponse<ScheduleCentralResponseModel, ServerErrorResponse>>`.
 * Convertido para o padrão do novo app: LiveData de estado (`loading`/`data`) +
 * [SingleLiveEvent] para erros, usando [AppRepository] e [SessionManager].
 *
 * Não referencia View/Activity/Fragment/Binding e não navega.
 */
class ScheduleCentralViewModel(
    private val appRepository: AppRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _data = MutableLiveData<ScheduleCentralResponseModel?>(null)
    val data: LiveData<ScheduleCentralResponseModel?> = _data

    private val _event = SingleLiveEvent<ScheduleCentralEvent>()
    val event: LiveData<ScheduleCentralEvent> = _event

    /** Busca os dados da central (aviso, telefone, whatsapp e e-mail). */
    fun onGetData() {
        val token = sessionManager.getToken()
        viewModelScope.launch {
            _loading.value = true
            try {
                val response = appRepository.onGetScheduleCentral(ScheduleCentralBodyModel(token = token))
                _data.value = response
            } catch (e: Exception) {
                _event.value = ScheduleCentralEvent.ShowError(
                    e.message?.takeIf { it.isNotBlank() } ?: "Erro ao carregar os dados da central."
                )
            } finally {
                _loading.value = false
            }
        }
    }
}
