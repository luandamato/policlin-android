package br.com.policlinsaude.ui.activities.medicalGuideList

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.policlinsaude.data.local.SessionManager
import br.com.policlinsaude.data.models.PresentationEstablishment
import br.com.policlinsaude.data.models.PresentationMedicalGuideList
import br.com.policlinsaude.data.models.flattenEstablishments
import br.com.policlinsaude.data.models.toPresentationMedicalGuideList
import br.com.policlinsaude.data.repositories.AppRepository
import br.com.policlinsaude.util.helpers.InvalidData
import br.com.policlinsaude.util.helpers.SingleLiveEvent
import kotlinx.coroutines.launch

/** Eventos únicos da tela de lista do Guia Médico. */
sealed interface MedicalGuideListEvent {
    data class ShowError(val message: String) : MedicalGuideListEvent
    data object ShowEmptyEstablishments : MedicalGuideListEvent
    data class GoToDetails(val establishment: PresentationEstablishment) : MedicalGuideListEvent
    data class GoToMaps(val establishments: List<PresentationEstablishment>) : MedicalGuideListEvent
}

/**
 * ViewModel da tela de Lista do Guia Médico (MVVM).
 *
 * Migrado de `_legacy/.../medicalGuideList/presenter/MedicalGuideListPresenterImpl.kt`:
 * - monta o request (normalização de InvalidData igual ao `GetMedicalGuideListUseCase`);
 * - chama `MAPP_Retorna_GuiaMedicov4` via [AppRepository.onGetMedicalGuideList];
 * - achata o aninhamento plano>cidade>tipo>especialidade>guia (mesma lógica do legado);
 * - emite eventos: empty, detalhe, mapa e erro — a navegação fica na UI.
 *
 * Não referencia View/Activity/Fragment/Binding e não navega.
 */
class MedicalGuideListViewModel(
    private val request: MedicalGuideListRequest,
    private val appRepository: AppRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    private val _list = MutableLiveData<PresentationMedicalGuideList>()
    val list: LiveData<PresentationMedicalGuideList> = _list

    private val _event = SingleLiveEvent<MedicalGuideListEvent>()
    val event: LiveData<MedicalGuideListEvent> = _event

    /** Carrega a lista (legado: GetMedicalGuideListUseCase + transform + flatten). */
    fun load() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val response = appRepository.onGetMedicalGuideList(
                    codePlan = normalizeInt(request.plan.codePlan),
                    codeCity = normalizeInt(request.city.code),
                    codeSpecialityService = normalizeInt(request.speciality.code),
                    ownNetwork = 0,
                    latitude = request.location?.latitude,
                    longitude = request.location?.longitude,
                    professionalClassOption = normalizeString(request.professionalClass.codeProfessionalClass),
                    serviceMappApiTypeOption = normalizeString(request.serviceType.codeServiceType),
                    establishmentType = normalizeString(request.establishmentType.codeEstablishmentType),
                    specialityType = normalizeString(request.speciality.type),
                    addressFilter = normalizeString(request.address),
                    neighborhoodFilter = normalizeString(request.neighborhood),
                    zipcodeFilter = normalizeString(request.zipcode),
                    numberOnBoardFilter = normalizeString(request.numberOnTheBoard),
                    profFantasyFilter = normalizeString(request.profFantasy),
                    cnpjFilter = normalizeString(request.cnpj),
                    phonesFilter = normalizeString(request.phones),
                    qualificationsSearch = normalizeString(request.qualificationsSearch),
                    token = sessionManager.getToken().takeIf { it.isNotEmpty() }
                ).toPresentationMedicalGuideList()

                if (response.medicalGuideListPlansV4.isEmpty()) {
                    // Legado: sem planos → diálogo vazio (UI fecha a tela).
                    _event.value = MedicalGuideListEvent.ShowEmptyEstablishments
                } else {
                    response.establishments = response.flattenEstablishments()
                    _list.value = response
                }
            } catch (e: Exception) {
                _event.value = MedicalGuideListEvent.ShowError(e.message.orEmpty())
            } finally {
                _loading.value = false
            }
        }
    }

    /** Clique em um estabelecimento (detalhe) — a UI decide a navegação. */
    fun onEstablishmentClicked(establishment: PresentationEstablishment) {
        _event.value = MedicalGuideListEvent.GoToDetails(establishment)
    }

    /** Ação do menu (mapa). A UI decide (destino Maps não migrado → Toast "Em construção"). */
    fun onMapClicked() {
        val establishments = _list.value?.flattenEstablishments() ?: emptyList()
        _event.value = MedicalGuideListEvent.GoToMaps(establishments)
    }

    private fun normalizeInt(value: Int): Int? =
        if (value == InvalidData.UNINITIALIZED.getInt()) null else value

    private fun normalizeString(value: String?): String? =
        value?.takeIf { it.isNotEmpty() && it != InvalidData.UNINITIALIZED.getString() }
}