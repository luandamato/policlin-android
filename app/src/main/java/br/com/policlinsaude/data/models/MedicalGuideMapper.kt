package br.com.policlinsaude.data.models

import br.com.policlinsaude.util.helpers.InvalidData

/**
 * Mapeadores da feature Guia Médico (Options + List v4).
 *
 * Migrado/adaptado de `_legacy/.../mapper/{PresentationMedicalGuideOptionsMapper,PresentationMedicalGuideListMapper}.kt`
 * + da lógica de flatten do legado (Presenter/Activity da lista),
 * agora direto do JSON (`data/models`) para os modelos de apresentação.
 */

// =====================================================================
// MAPP_RetornaGuiaMedicoFiltrov2 → PresentationMedicalGuideOptions
// =====================================================================
fun JsonMedicalGuideOptionsResponse.toPresentationMedicalGuideOptions(): PresentationMedicalGuideOptions {
    return PresentationMedicalGuideOptions(
        planOptions = plan?.planOptions.orEmpty().map {
            PresentationPlanOptions(
                codeGuide = it.codeGuide ?: InvalidData.UNINITIALIZED.getInt(),
                codePlan = it.codePlan ?: InvalidData.UNINITIALIZED.getInt(),
                description = it.description ?: InvalidData.UNINITIALIZED.getString()
            )
        },
        cityOptions = city?.cityOptions.orEmpty().map {
            PresentationCityOptions(
                code = it.code ?: InvalidData.UNINITIALIZED.getInt(),
                description = it.description ?: InvalidData.UNINITIALIZED.getString()
            )
        },
        specialityServiceOptions = specialityService?.specialityServiceOptions.orEmpty().map {
            PresentationSpecialityServiceOptions(
                code = it.code ?: InvalidData.UNINITIALIZED.getInt(),
                type = it.type ?: InvalidData.UNINITIALIZED.getString(),
                description = it.description ?: InvalidData.UNINITIALIZED.getString()
            )
        },
        professionalClassOptions = professionalClass?.professionalClassOptions.orEmpty().map {
            PresentationProfessionalClass(
                codeProfessionalClass = it.codeProfessionalClass ?: InvalidData.UNINITIALIZED.getString(),
                descriptionProfessionalClass = it.descriptionProfessionalClass ?: InvalidData.UNINITIALIZED.getString()
            )
        },
        serviceTypeOptions = serviceType?.serviceTypeOptions.orEmpty().map {
            PresentationServiceType(
                codeServiceType = it.codeServiceType ?: InvalidData.UNINITIALIZED.getString(),
                descriptionServiceType = it.descriptionServiceType ?: InvalidData.UNINITIALIZED.getString()
            )
        },
        establishmentTypeOptions = establishmentType?.establishmentTypeOptions.orEmpty().map {
            PresentationEstablishmentType(
                codeEstablishmentType = it.codeEstablishmentType ?: InvalidData.UNINITIALIZED.getString(),
                descriptionEstablishmentType = it.descriptionEstablishmentType ?: InvalidData.UNINITIALIZED.getString()
            )
        },
        qualificationOptions = qualification?.qualificationsOptions.orEmpty().map {
            PresentationQualificationForFilter(
                imgQualificacao = it.image ?: InvalidData.UNINITIALIZED.getString(),
                descricao = it.description ?: InvalidData.UNINITIALIZED.getString(),
                cod = it.cod ?: InvalidData.UNINITIALIZED.getString()
            )
        }
    )
}

// =====================================================================
// MAPP_Retorna_GuiaMedicov4 → PresentationMedicalGuideList (plano>cidade>tipo>especialidade>guia)
// =====================================================================
fun JsonMedicalGuideListResponse.toPresentationMedicalGuideList(): PresentationMedicalGuideList {
    return PresentationMedicalGuideList(
        qualifications = qualifications.orEmpty().map { it.toPresentation() },
        medicalGuideListPlansV4 = plans.orEmpty().map { plan ->
            PresentationMedicalGuideListPlansV4(
                planName = plan.planName ?: InvalidData.UNINITIALIZED.getString(),
                planCod = plan.planCod ?: InvalidData.UNINITIALIZED.getString(),
                cities = plan.cities.orEmpty().map { city ->
                    PresentationMedicalGuideListCitiesV4(
                        cityName = city.cityName ?: InvalidData.UNINITIALIZED.getString(),
                        cityCod = city.cidCod ?: InvalidData.UNINITIALIZED.getString(),
                        serviceType = city.serviceType.orEmpty().map { service ->
                            PresentationMedicalGuideListServiceTypesV4(
                                serviceType = service.serviceType ?: InvalidData.UNINITIALIZED.getString(),
                                specialities = service.speciality.orEmpty().map { speciality ->
                                    PresentationMedicalGuideListSpecialitiesV4(
                                        specialityName = speciality.specialityName ?: InvalidData.UNINITIALIZED.getString(),
                                        specialityCod = speciality.specialityCode ?: InvalidData.UNINITIALIZED.getString(),
                                        ent_tipo = speciality.entType ?: InvalidData.UNINITIALIZED.getString(),
                                        medicalGuide = speciality.medicalGuide.orEmpty().map { it.toPresentation() }
                                    )
                                }
                            )
                        }
                    )
                }
            )
        }
    )
}

/**
 * Achata a estrutura aninhada (plano → cidade → tipo de serviço → especialidade → guia médico)
 * em uma lista única de [PresentationEstablishment], preservando os rótulos V4
 * (planNameV4/cityV4/serviceTypeV4/especialityNameV4) usados pelo adaptador.
 *
 * Réplica fiel do loop do legado (MedicalGuideListActivity.showMedicalGuideList), inclusive
 * `typePhoneOne`/`typePhoneTwo` (usados no detalhe/WhatsApp).
 */
fun PresentationMedicalGuideList.flattenEstablishments(): List<PresentationEstablishment> {
    val establishments = mutableListOf<PresentationEstablishment>()

    for (planV4 in medicalGuideListPlansV4) {
        for (cidade in planV4.cities) {
            for (serviceV4 in cidade.serviceType) {
                for (specialityV4 in serviceV4.specialities) {
                    for (item in specialityV4.medicalGuide) {
                        val establishment = PresentationEstablishment().apply {
                            planNameV4 = planV4.planName
                            cityV4 = cidade.cityName
                            serviceTypeV4 = serviceV4.serviceType
                            especialityNameV4 = specialityV4.specialityName

                            name = item.name
                            socialName = item.socialName
                            cnpj = item.cnpj
                            qualifications = item.qualifications
                            type = item.type
                            title = item.title
                            subTitle = item.subTitle
                            // No legado: speciality recebia especialityNameV4 e depois era sobrescrito
                            // por item.speciality — resultado final idêntico:
                            speciality = item.speciality
                            publicPlace = item.publicPlace
                            number = item.number
                            neighborhood = item.neighborhood
                            zipCode = item.zipCode
                            complement = item.complement
                            city = item.city
                            state = item.state
                            phoneOne = item.phoneOne
                            phoneTwo = item.phoneTwo
                            typePhoneOne = item.typePhoneOne
                            typePhoneTwo = item.typePhoneTwo
                            latitude = item.latitude
                            longitude = item.longitude
                            distance = item.distance
                            photoFront = item.photoFront
                            cidCod = item.cidCod
                            esCod = item.esCod
                            prsSeq = item.prsSeq
                            prsCod = item.prsCod
                            proUf = item.proUf
                            proCls = item.proCls
                            proCod = item.proCod
                            isOwnNetwork = item.isOwnNetwork
                            favorited = item.favorited
                            uType = item.uType
                        }
                        establishments.add(establishment)
                    }
                }
            }
        }
    }
    return establishments
}