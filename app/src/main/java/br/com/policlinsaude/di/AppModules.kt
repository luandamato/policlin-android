package br.com.policlinsaude.di

import br.com.policlinsaude.data.local.SessionManager
import br.com.policlinsaude.data.repositories.AppRepository
import br.com.policlinsaude.ui.activities.forgotPassword.ForgotPasswordViewModel
import br.com.policlinsaude.ui.activities.home.MenuViewModel
import br.com.policlinsaude.ui.activities.login.LoginViewModel
import br.com.policlinsaude.ui.activities.notHasPassword.NotHasPasswordViewModel
import br.com.policlinsaude.ui.activities.ownNetwork.OwnNetworkViewModel
import br.com.policlinsaude.ui.activities.healthInsuranceCard.HealthInsurancePhotoViewModel
import br.com.policlinsaude.ui.activities.editPassword.EditPasswordViewModel
import br.com.policlinsaude.ui.activities.editPhone.EditPhoneViewModel
import br.com.policlinsaude.ui.activities.deleteUser.DeleteUserViewModel
import br.com.policlinsaude.ui.activities.favorites.FavoritesViewModel
import br.com.policlinsaude.ui.activities.unitDetail.UnitDetailViewModel
import br.com.policlinsaude.ui.activities.factorExtractor.FactorExtractorViewModel
import br.com.policlinsaude.ui.activities.token.TokenViewModel
import br.com.policlinsaude.ui.fragments.home.HomeViewModel
import br.com.policlinsaude.ui.fragments.notifications.NotificationViewModel
import br.com.policlinsaude.ui.fragments.coparticipation.CoParticipationViewModel
import br.com.policlinsaude.ui.fragments.perfil.PerfilViewModel
import br.com.policlinsaude.ui.fragments.preferences.PreferencesViewModel
import br.com.policlinsaude.ui.fragments.informations.InformationsViewModel
import br.com.policlinsaude.ui.fragments.links.LinksViewModel
import br.com.policlinsaude.ui.fragments.units.UnitsViewModel
import br.com.policlinsaude.ui.fragments.tickets.TicketViewModel
import br.com.policlinsaude.ui.activities.incometax.IncomeTaxViewModel
import br.com.policlinsaude.ui.activities.scheduleCentral.ScheduleCentralViewModel
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerViewModel
import br.com.policlinsaude.ui.activities.medicalGuideList.MedicalGuideListRequest
import br.com.policlinsaude.ui.activities.medicalGuideList.MedicalGuideListViewModel
import br.com.policlinsaude.ui.activities.medicalGuideOptions.MedicalGuideOptionsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

/**
 * Módulo de injeção de dependência da nova arquitetura (Koin).
 *
 * Registra a camada de dados (repository + sessão) como singletons,
 * e os ViewModels das features.
 */
val appModules = module {
    viewModel { GuideAuthorizerViewModel(get(), get()) }
    single { AppRepository() }
    single { SessionManager(androidContext()) }

    viewModel { LoginViewModel(get(), get()) }
    viewModel { ForgotPasswordViewModel(get()) }
    viewModel { NotHasPasswordViewModel(get()) }
    viewModel { MenuViewModel(get(), get()) }
    viewModel { HomeViewModel(get(), get()) }
    viewModel { NotificationViewModel(get(), get()) }
    viewModel { CoParticipationViewModel(get(), get()) }
    viewModel { HealthInsurancePhotoViewModel(get(), get()) }
    viewModel { PerfilViewModel(get(), get()) }
    viewModel { EditPhoneViewModel(get(), get()) }
    viewModel { EditPasswordViewModel(get(), get()) }
    viewModel { DeleteUserViewModel(get(), get()) }
    viewModel { PreferencesViewModel(get(), get()) }
    viewModel { InformationsViewModel() }
    viewModel { LinksViewModel() }
    viewModel { UnitsViewModel(get()) }
    viewModel { OwnNetworkViewModel(get(), get()) }
    viewModel { FavoritesViewModel(get(), get()) }
    viewModel { UnitDetailViewModel(get(), get()) }
    viewModel { FactorExtractorViewModel(get(), get()) }
    viewModel { TokenViewModel(get(), get()) }
    viewModel { TicketViewModel(get(), get()) }
    viewModel { IncomeTaxViewModel(get(), get()) }
    viewModel { ScheduleCentralViewModel(get(), get()) }
    viewModel { MedicalGuideOptionsViewModel(get(), get()) }
    viewModel { (request: MedicalGuideListRequest) -> MedicalGuideListViewModel(request, get(), get()) }
}
