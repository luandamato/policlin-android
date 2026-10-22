package br.com.policlinsaude.ui.activities.medicalGuideOptions

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.policlinsaude.data.local.SessionManager
import br.com.policlinsaude.data.models.PresentationCityOptions
import br.com.policlinsaude.data.models.PresentationEstablishmentType
import br.com.policlinsaude.data.models.PresentationLocation
import br.com.policlinsaude.data.models.PresentationMedicalGuideOptions
import br.com.policlinsaude.data.models.PresentationPlanOptions
import br.com.policlinsaude.data.models.PresentationProfessionalClass
import br.com.policlinsaude.data.models.PresentationServiceType
import br.com.policlinsaude.data.models.PresentationSpecialityServiceOptions
import br.com.policlinsaude.data.models.toPresentationMedicalGuideOptions
import br.com.policlinsaude.data.repositories.AppRepository
import br.com.policlinsaude.ui.activities.medicalGuideList.MedicalGuideListRequest
import br.com.policlinsaude.util.helpers.SingleLiveEvent
import kotlinx.coroutines.launch

/** Eventos únicos da tela de Opções do Guia Médico. */
sealed interface MedicalGuideOptionsEvent {
    data class ShowError(val message: String) : MedicalGuideOptionsEvent
    data class LocationSettingLoaded(val enabled: Boolean) : MedicalGuideOptionsEvent
    data class GoToList(val request: MedicalGuideListRequest) : MedicalGuideOptionsEvent
}

/**
 * ViewModel da tela de Opções do Guia Médico (MVVM).
 *
 * Migrado de `_legacy/.../medicalGuideOptions/presenter/MedicalGuideOptionsPresenterImpl.kt`:
 * - carrega `MAPP_RetornaGuiaMedicoFiltrov2` via [AppRepository.onGetMedicalGuideOptions];
 * - lê a preferência de localização (legado: AppConstants.PREFERENCES_LOCATION = "location");
 * - guarda a localização recebida da UI (permissões/localização ficam na Activity);
 * - coordena os filtros e emite a navegação para a lista (a navegação em si é feita na UI).
 *
 * Não referencia View/Activity/Fragment/Binding e não navega.
 */
class MedicalGuideOptionsViewModel(
    private val appRepository: AppRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    private val _options = MutableLiveData<PresentationMedicalGuideOptions>()
    val options: LiveData<PresentationMedicalGuideOptions> = _options

    private val _userCodePlan = MutableLiveData<Int?>()
    val userCodePlan: LiveData<Int?> = _userCodePlan

    private val _event = SingleLiveEvent<MedicalGuideOptionsEvent>()
    val event: LiveData<MedicalGuideOptionsEvent> = _event

    private var location: PresentationLocation? = null

    /** Carrega as opções (legado: GetCurrentPerson + GetMedicalGuideOptionsUseCase). */
    fun loadOptions() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val response = appRepository.onGetMedicalGuideOptions()
                // Legado: GetCurrentPerson rodava ANTES da chamada de opções, por isso o
                // userCodePlan é emitido antes das options (usado na pré-seleção do plano).
                _userCodePlan.value = sessionManager.getPerson()?.codePlan
                    ?.takeIf { it.isNotEmpty() }
                    ?.toIntOrNull()
                _options.value = response.toPresentationMedicalGuideOptions()
            } catch (e: Exception) {
                _event.value = MedicalGuideOptionsEvent.ShowError(e.message.orEmpty())
            } finally {
                _loading.value = false
            }
        }
    }

    /** Lê a preferência de ordenar por proximidade (legado: GetBooleanPreferenceUseCase). */
    fun loadLocationPreference() {
        _event.value = MedicalGuideOptionsEvent.LocationSettingLoaded(
            sessionManager.getBoolean(PREFERENCE_LOCATION, false)
        )
    }

    /** Localização obtida pela UI (permissões + FusedLocation). */
    fun onLocationFetched(location: PresentationLocation) {
        this.location = location
    }

    /**
     * Legado: SetLocationPreferenceUseCase(checked) — persiste "ordenar por proximidade".
     * Permissões/GPS e a obtenção da coordenada ficam na Activity (LocationHelper).
     */
    fun onOrderByDistanceChanged(checked: Boolean) {
        sessionManager.putBoolean(PREFERENCE_LOCATION, checked)
    }

    // =====================================================================
    // BUSCA → LISTA
    // =====================================================================
    fun submitSearch(
        plan: PresentationPlanOptions,
        city: PresentationCityOptions,
        speciality: PresentationSpecialityServiceOptions,
        professionalClass: PresentationProfessionalClass,
        serviceType: PresentationServiceType,
        establishmentType: PresentationEstablishmentType,
        address: String?, neighborhood: String?, zipcode: String?,
        numberOnTheBoard: String?, profFantasy: String?, cnpj: String?,
        phones: String?, qualificationsSearch: String?
    ) {
        _event.value = MedicalGuideOptionsEvent.GoToList(
            MedicalGuideListRequest(
                plan = plan,
                city = city,
                speciality = speciality,
                location = location,
                professionalClass = professionalClass,
                serviceType = serviceType,
                establishmentType = establishmentType,
                address = address,
                neighborhood = neighborhood,
                zipcode = zipcode,
                numberOnTheBoard = numberOnTheBoard,
                profFantasy = profFantasy,
                cnpj = cnpj,
                phones = phones,
                qualificationsSearch = qualificationsSearch
            )
        )
    }

    private companion object {
        const val PREFERENCE_LOCATION = "location"
    }
}