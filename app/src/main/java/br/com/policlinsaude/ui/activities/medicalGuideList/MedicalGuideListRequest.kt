package br.com.policlinsaude.ui.activities.medicalGuideList

import br.com.policlinsaude.data.models.PresentationCityOptions
import br.com.policlinsaude.data.models.PresentationEstablishmentType
import br.com.policlinsaude.data.models.PresentationLocation
import br.com.policlinsaude.data.models.PresentationPlanOptions
import br.com.policlinsaude.data.models.PresentationProfessionalClass
import br.com.policlinsaude.data.models.PresentationServiceType
import br.com.policlinsaude.data.models.PresentationSpecialityServiceOptions

/**
 * Filtros selecionados na tela de Opções e trafegados para a Lista.
 *
 * Trafegado entre Activities via JSON string (premissa do projeto: sem Parcelize).
 */
data class MedicalGuideListRequest(
    val plan: PresentationPlanOptions = PresentationPlanOptions(),
    val city: PresentationCityOptions = PresentationCityOptions(),
    val speciality: PresentationSpecialityServiceOptions = PresentationSpecialityServiceOptions(),
    val location: PresentationLocation? = null,
    val professionalClass: PresentationProfessionalClass = PresentationProfessionalClass(),
    val serviceType: PresentationServiceType = PresentationServiceType(),
    val establishmentType: PresentationEstablishmentType = PresentationEstablishmentType(),
    val address: String? = null,
    val neighborhood: String? = null,
    val zipcode: String? = null,
    val numberOnTheBoard: String? = null,
    val profFantasy: String? = null,
    val cnpj: String? = null,
    val phones: String? = null,
    val qualificationsSearch: String? = null
)