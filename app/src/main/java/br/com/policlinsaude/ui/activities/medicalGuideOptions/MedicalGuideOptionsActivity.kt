package br.com.policlinsaude.ui.activities.medicalGuideOptions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.text.TextWatcher
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import br.com.policlinsaude.R
import br.com.policlinsaude.data.models.PresentationCityOptions
import br.com.policlinsaude.data.models.PresentationEstablishmentType
import br.com.policlinsaude.data.models.PresentationMedicalGuideOptions
import br.com.policlinsaude.data.models.PresentationPlanOptions
import br.com.policlinsaude.data.models.PresentationProfessionalClass
import br.com.policlinsaude.data.models.PresentationQualificationForFilter
import br.com.policlinsaude.data.models.PresentationServiceType
import br.com.policlinsaude.data.models.PresentationSpecialityServiceOptions
import br.com.policlinsaude.databinding.ActivityMedicalGuideOptionsBinding
import br.com.policlinsaude.ui.activities.medicalGuideList.MedicalGuideListActivity
import br.com.policlinsaude.ui.dialogs.DialogHelper
import br.com.policlinsaude.ui.views.BaseActivity
import br.com.policlinsaude.util.extensions.getBitmapFromImage
import br.com.policlinsaude.util.extensions.openBrowser
import br.com.policlinsaude.util.helpers.LocationHelper
import br.com.policlinsaude.util.helpers.Mask
import com.google.android.material.snackbar.Snackbar
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.listener.multi.BaseMultiplePermissionsListener
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Tela de Opções do Guia Médico (MVVM).
 *
 * Migrado de `_legacy/.../medicalGuideOptions/view/MedicalGuideOptionsActivity.kt` (MVP → MVVM):
 * - filtros (plano/cidade/especialidade + avançados + qualificações);
 * - localização (preferência "ordenar por proximidade" + permissões/GPS);
 * - loading/erro/empty preservados; navegação para a lista na UI.
 *
 * Fluxo: UI → MedicalGuideOptionsViewModel → AppRepository.onGetMedicalGuideOptions → AppService
 *        UI ←──── LiveData/Event ──── MedicalGuideOptionsViewModel
 */
class MedicalGuideOptionsActivity : BaseActivity() {

    companion object {
        fun start(activity: Activity) {
            activity.startActivity(Intent(activity, MedicalGuideOptionsActivity::class.java))
        }

        const val EMPTY: String = ""
        private const val MY_PREFERENCES = "myPrefs"

        private const val PLAN = "plan"
        private const val CITIES = "cities"
        private const val SPECIALITY = "specialty"
        private const val ADDRESS = "address"
        private const val NEIGHBORHOOD = "neighborhood"
        private const val ZIPCODE = "zipcode"
        private const val PROFESSIONAL_CLASS = "professionalClass"
        private const val NUMBER_ON_THE_BOARD = "number_on_the_board_filter"
        private const val SERVICE_TYPE = "serviceType"
        private const val PROF_FANTASY = "profFantasy"
        private const val CNPJ = "CNPJ"
        private const val PHONES = "phones"
        private const val ESTABLISHMENT_TYPE = "establishment_type"

        private const val CBA = "cbA"
        private const val CBN = "cbN"
        private const val CBP = "cbP"
        private const val CBR = "cbR"
        private const val CBE = "cbE"
        private const val CBQ = "cbQ"
        private const val CBG = "cbG"
        private const val CBI = "cbI"
        private const val CBD = "cbM"
        private const val CBM = "cbN"
    }

    private lateinit var binding: ActivityMedicalGuideOptionsBinding

    private val viewModel: MedicalGuideOptionsViewModel by viewModel()

    private lateinit var plans: MutableList<PresentationPlanOptions>
    private lateinit var cities: MutableList<PresentationCityOptions>
    private lateinit var specialities: MutableList<PresentationSpecialityServiceOptions>
    private lateinit var professionalClass: MutableList<PresentationProfessionalClass>
    private lateinit var serviceType: MutableList<PresentationServiceType>
    private lateinit var establishmentType: MutableList<PresentationEstablishmentType>
    private lateinit var qualificationsForFilter: MutableList<PresentationQualificationForFilter>

    private var isLocationActive: Boolean = false

    private var zipcodeMask: TextWatcher? = null
    private var cnpjMask: TextWatcher? = null
    private var phoneMask: TextWatcher? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedPreferences = getSharedPreferences(MY_PREFERENCES, Context.MODE_PRIVATE)
        resetFiltersPreferences()

        binding = ActivityMedicalGuideOptionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.viewFilters.infoTextViewLink.setOnClickListener {
            openBrowser(getString(R.string.url_custom_infos))
        }
        binding.viewFilters.infoTextViewLink.setText(
            Html.fromHtml(getString(R.string.msg_information_about_icon_and_qualification_and_link)),
            TextView.BufferType.SPANNABLE
        )

        zipcodeMask = Mask.insert("#####-###", binding.viewFilters.zipcodeFilterTextView)
        cnpjMask = Mask.insert("##.###.###/####-##", binding.viewFilters.cnpjFilterTextView)
        binding.viewFilters.cnpjFilterTextView.addTextChangedListener(cnpjMask)

        phoneMask = Mask.insert("(##) ####-####", binding.viewFilters.phonesFilterTextView)
        binding.viewFilters.phonesFilterTextView.addTextChangedListener(phoneMask)

        // Primeiro render com dados vazios (mesmo comportamento do legado).
        showMedicalGuideOptions(PresentationMedicalGuideOptions(), null)

        setupToolbarWithTitle(binding.toolbar.toolbar, R.string.title_medical_guide)
        observeViewModel()
        setOnClickListeners()
        viewModel.loadLocationPreference()
    }

    override fun onStart() {
        super.onStart()
        binding.viewFilters.zipcodeFilterTextView.removeTextChangedListener(zipcodeMask)
        binding.viewFilters.zipcodeFilterTextView.setText(sharedPreferences.getString(ZIPCODE, EMPTY))

        binding.viewFilters.cnpjFilterTextView.removeTextChangedListener(cnpjMask)
        binding.viewFilters.cnpjFilterTextView.setText(sharedPreferences.getString(CNPJ, EMPTY))

        binding.viewFilters.phonesFilterTextView.removeTextChangedListener(phoneMask)
        binding.viewFilters.phonesFilterTextView.setText(sharedPreferences.getString(PHONES, EMPTY))

        viewModel.loadOptions()
    }

    override fun onResume() {
        super.onResume()
        binding.viewFilters.zipcodeFilterTextView.addTextChangedListener(zipcodeMask)
        binding.viewFilters.cnpjFilterTextView.addTextChangedListener(cnpjMask)
        binding.viewFilters.phonesFilterTextView.addTextChangedListener(phoneMask)
    }

    // =====================================================================
    // Observers (estado/eventos do ViewModel)
    // =====================================================================
    private fun observeViewModel() {
        viewModel.loading.observe(this) { loading ->
            binding.loginProgressbar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.options.observe(this) { options ->
            options?.let { showMedicalGuideOptions(it, viewModel.userCodePlan.value) }
        }

        viewModel.event.observe(this) { event ->
            when (event) {
                is MedicalGuideOptionsEvent.ShowError -> showDialogError(event.message)
                is MedicalGuideOptionsEvent.LocationSettingLoaded -> onLocationSettingLoaded(event.enabled)
                is MedicalGuideOptionsEvent.GoToList -> MedicalGuideListActivity.start(this, event.request)
            }
        }
    }

    private fun showDialogError(message: String) {
        showDialogTryAgain(
            listenerPositiveButton = { viewModel.loadOptions() },
            message = message
        )
    }

    // ---------------------------------------------------------------------
    // LOCALIZAÇÃO
    // ---------------------------------------------------------------------
    private fun onLocationSettingLoaded(locationActive: Boolean) {
        isLocationActive = locationActive
        if (isLocationActive) {
            askForPermissions()
            if (!isGPSEnable()) showLocationMissingError()
        }
    }

    private fun askForPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Dexter.withActivity(this)
                .withPermissions(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
                .withListener(object : BaseMultiplePermissionsListener() {
                    override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                        report?.let {
                            if (it.areAllPermissionsGranted()) {
                                getCurrentLocation()
                            } else {
                                showNeedPermissionsDialog(it.isAnyPermissionPermanentlyDenied)
                            }
                        }
                    }
                })
                .check()
        } else {
            getCurrentLocation()
        }
    }

    private fun getCurrentLocation() {
        lifecycleScope.launch {
            try {
                val location = LocationHelper.getCurrentLocation(this@MedicalGuideOptionsActivity)
                viewModel.onLocationFetched(location)
            } catch (e: Exception) {
                e.printStackTrace()
                if (e is LocationHelper.LocationNotEnabledException) {
                    showLocationNotEnabledDialog()
                }
            }
        }
    }

    private fun isGPSEnable(): Boolean =
        (getSystemService(Context.LOCATION_SERVICE) as LocationManager).isProviderEnabled(LocationManager.GPS_PROVIDER)

    private lateinit var sharedPreferences: SharedPreferences

    // =====================================================================
    // Diálogos de localização / permissões
    // =====================================================================
    private fun showNeedPermissionsDialog(anyPermissionPermanentlyDenied: Boolean) {
        DialogHelper.showDialog(
            this,
            R.string.title_permissions_needed,
            R.string.text_permissions_needed,
            R.string.text_ok,
            null
        )
    }

    private fun showLocationMissingError() {
        DialogHelper.showDialog(
            this,
            R.string.title_permissions_needed,
            R.string.text_location_missing_gps_off,
            R.string.text_ok,
            null
        )
    }

    private fun showLocationFetchErrorDialog() {
        showDialogTryAgain(
            listenerPositiveButton = { askForPermissions() },
            message = getString(R.string.text_location_missing_error)
        )
    }

    private fun showLocationNotEnabledDialog() {
        DialogHelper.showDialog(
            this,
            R.string.title_error_oops,
            R.string.text_location_not_enabled,
            R.string.text_ok,
            R.string.action_cancel,
            // Legado: goToLocationSettings() era no-op.
            {}
        )
    }

    private fun showSnackFeedback(message: String, isValid: Boolean, view: View) {
        val snackbar: Snackbar = Snackbar.make(view, message, Snackbar.LENGTH_SHORT)
        val snackView: View = snackbar.view
        if (isValid)
            snackView.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
        else
            snackView.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        snackbar.show()
    }

    // =====================================================================
    // Preferências locais dos filtros (mesmas chaves do legado em "myPrefs")
    // =====================================================================
    private fun resetFiltersPreferences() {
        val editor = sharedPreferences.edit()
        editor.putInt(PLAN, 0)
        editor.putInt(CITIES, 0)
        editor.putInt(SPECIALITY, 0)
        editor.putInt(PROFESSIONAL_CLASS, 0)
        editor.putInt(SERVICE_TYPE, 0)
        editor.putInt(ESTABLISHMENT_TYPE, 0)
        editor.putInt(CBA, 0)
        editor.putInt(CBN, 0)
        editor.putInt(CBP, 0)
        editor.putInt(CBR, 0)
        editor.putInt(CBE, 0)
        editor.putInt(CBQ, 0)
        editor.putInt(CBG, 0)
        editor.putInt(CBI, 0)
        editor.putInt(CBD, 0)
        editor.putInt(CBM, 0)
        editor.putString(ADDRESS, EMPTY)
        editor.putString(NEIGHBORHOOD, EMPTY)
        editor.putString(ZIPCODE, EMPTY)
        editor.putString(NUMBER_ON_THE_BOARD, EMPTY)
        editor.putString(PROF_FANTASY, EMPTY)
        editor.putString(CNPJ, EMPTY)
        editor.putString(PHONES, EMPTY)
        editor.apply()
    }

    // =====================================================================
    // Render das opções (spinners, filtros e qualificações)
    // =====================================================================
    private fun showMedicalGuideOptions(options: PresentationMedicalGuideOptions, userCodePlan: Int?) {
        plans = mutableListOf(PresentationPlanOptions(description = getString(R.string.text_select)))
        plans.addAll(options.planOptions)
        binding.spinnerPlan.attachDataSource(plans)

        val retPlan = sharedPreferences.getInt(PLAN, 0)
        if (retPlan > 0) binding.spinnerPlan.selectedIndex = retPlan

        userCodePlan?.let {
            plans.forEachIndexed { index, plan ->
                if ((plan.codePlan == userCodePlan) && (retPlan == 0)) {
                    binding.spinnerPlan.selectedIndex = index
                }
            }
        }

        cities = mutableListOf(PresentationCityOptions(description = getString(R.string.text_select)))
        cities.addAll(options.cityOptions)
        binding.spinnerCity.attachDataSource(cities)

        val retCities = sharedPreferences.getInt(CITIES, 0)
        if (retCities > 0) binding.spinnerCity.selectedIndex = retCities

        specialities = mutableListOf(PresentationSpecialityServiceOptions(description = getString(R.string.text_select)))
        specialities.addAll(options.specialityServiceOptions)
        binding.spinnerSpeciality.attachDataSource(specialities)

        val retSpeciality = sharedPreferences.getInt(SPECIALITY, 0)
        if (retSpeciality > 0) binding.spinnerSpeciality.selectedIndex = retSpeciality

        professionalClass = mutableListOf(PresentationProfessionalClass(descriptionProfessionalClass = getString(R.string.text_select)))
        professionalClass.addAll(options.professionalClassOptions)
        binding.viewFilters.spinnerProfessionalClass.attachDataSource(professionalClass)

        val retProfessionalClass = sharedPreferences.getInt(PROFESSIONAL_CLASS, 0)
        if (retProfessionalClass > 0) binding.viewFilters.spinnerProfessionalClass.selectedIndex = retProfessionalClass

        serviceType = mutableListOf(PresentationServiceType(descriptionServiceType = getString(R.string.text_select)))
        serviceType.addAll(options.serviceTypeOptions)
        binding.viewFilters.spinnerServiceType.attachDataSource(serviceType)

        val retServiceType = sharedPreferences.getInt(SERVICE_TYPE, 0)
        if (retServiceType > 0) binding.viewFilters.spinnerServiceType.selectedIndex = retServiceType

        establishmentType = mutableListOf(PresentationEstablishmentType(descriptionEstablishmentType = getString(R.string.text_select)))
        establishmentType.addAll(options.establishmentTypeOptions)
        binding.viewFilters.spinnerEstablishmentType.attachDataSource(establishmentType)

        val retEstablishmentType = sharedPreferences.getInt(ESTABLISHMENT_TYPE, 0)
        if (retEstablishmentType > 0) binding.viewFilters.spinnerEstablishmentType.selectedIndex = retEstablishmentType

        binding.viewFilters.addressplanFilterTextView.setText(sharedPreferences.getString(ADDRESS, EMPTY))
        binding.viewFilters.neighborhoodFilterTextView.setText(sharedPreferences.getString(NEIGHBORHOOD, EMPTY))
        binding.viewFilters.numberOnTheBoardFilterTextView.setText(sharedPreferences.getString(NUMBER_ON_THE_BOARD, EMPTY))
        binding.viewFilters.profFantasyCompanyFilterTextView.setText(sharedPreferences.getString(PROF_FANTASY, EMPTY))

        qualificationsForFilter = mutableListOf(PresentationQualificationForFilter())
        qualificationsForFilter.addAll(options.qualificationOptions)

        binding.viewFilters.qualificationsFilterRecyclerView.adapter = QualificationFilterAdapter(qualificationsForFilter)
        binding.viewFilters.qualificationsFilterRecyclerView.layoutManager = LinearLayoutManager(this)


        for (qualifier in qualificationsForFilter) {
            when (qualifier.cod) {
                "A" -> {
                    binding.viewFilters.imgA.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBA, 0) > 0) binding.viewFilters.cbA.isChecked = true
                }
                "N" -> {
                    binding.viewFilters.imgN.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBN, 0) > 0) binding.viewFilters.cbN.isChecked = true
                }
                "P" -> {
                    binding.viewFilters.imgP.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBP, 0) > 0) binding.viewFilters.cbP.isChecked = true
                }
                "R" -> {
                    binding.viewFilters.imgR.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBR, 0) > 0) binding.viewFilters.cbR.isChecked = true
                }
                "E" -> {
                    binding.viewFilters.imgE.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBE, 0) > 0) binding.viewFilters.cbE.isChecked = true
                }
                "Q" -> {
                    binding.viewFilters.imgQ.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBQ, 0) > 0) binding.viewFilters.cbQ.isChecked = true
                }
                "G" -> {
                    binding.viewFilters.imgG.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBG, 0) > 0) binding.viewFilters.cbG.isChecked = true
                }
                "I" -> {
                    binding.viewFilters.imgI.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBI, 0) > 0) binding.viewFilters.cbI.isChecked = true
                }
                "D" -> {
                    binding.viewFilters.imgD.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBD, 0) > 0) binding.viewFilters.cbD.isChecked = true
                }
                "M" -> {
                    binding.viewFilters.imgM.setImageBitmap(qualifier.imgQualificacao.getBitmapFromImage())
                    if (sharedPreferences.getInt(CBM, 0) > 0) binding.viewFilters.cbM.isChecked = true
                }
            }
        }
    }

    private fun selectAllSpinnerToDefault() {
        binding.spinnerSpeciality.selectedIndex = 0
        binding.spinnerCity.selectedIndex = 0
        binding.spinnerPlan.selectedIndex = 0
        binding.viewFilters.spinnerEstablishmentType.selectedIndex = 0
        binding.viewFilters.spinnerServiceType.selectedIndex = 0
        binding.viewFilters.spinnerProfessionalClass.selectedIndex = 0
        binding.viewFilters.cbA.isChecked = false
        binding.viewFilters.cbN.isChecked = false
        binding.viewFilters.cbP.isChecked = false
        binding.viewFilters.cbR.isChecked = false
        binding.viewFilters.cbE.isChecked = false
        binding.viewFilters.cbQ.isChecked = false
        binding.viewFilters.cbG.isChecked = false
        binding.viewFilters.cbI.isChecked = false
        binding.viewFilters.cbD.isChecked = false
        binding.viewFilters.cbM.isChecked = false
        binding.viewFilters.zipcodeFilterTextView.text = null
        binding.viewFilters.addressplanFilterTextView.text = null
        binding.viewFilters.neighborhoodFilterTextView.text = null
        binding.viewFilters.numberOnTheBoardFilterTextView.text = null
        binding.viewFilters.profFantasyCompanyFilterTextView.text = null
        binding.viewFilters.cnpjFilterTextView.text = null
        binding.viewFilters.phonesFilterTextView.text = null
    }

    private fun showAdvancedFilter(pressed: Boolean) {
        binding.viewFilters.filtersDetailsContainer.visibility =
            if (pressed) View.VISIBLE else View.GONE
    }


    // =====================================================================
    // Listeners (busca, limpar, filtro avançado, ordenar por proximidade)
    // =====================================================================
    private var pressed: Boolean = false

    private fun setOnClickListeners() {
        binding.buttonSearch.setOnClickListener {
            var maskValidation = true
            // Legado: AwesomeValidation.validate() sem regras registradas — no-op.
            if ((binding.viewFilters.cnpjFilterTextView.length() > 0) && (binding.viewFilters.cnpjFilterTextView.length() < 18)) {
                showSnackFeedback("Campo CNPJ incompleto!", false, binding.viewFilters.cnpjFilterTextView)
                maskValidation = false
            }
            if ((binding.viewFilters.zipcodeFilterTextView.length() > 0) && (binding.viewFilters.zipcodeFilterTextView.length() < 9)) {
                showSnackFeedback("Campo CEP incompleto!", false, binding.viewFilters.cnpjFilterTextView)
                maskValidation = false
            }
            if ((binding.viewFilters.phonesFilterTextView.length() > 0) && (binding.viewFilters.phonesFilterTextView.length() < 8)) {
                showSnackFeedback("Campo Telefone incompleto!", false, binding.viewFilters.cnpjFilterTextView)
                maskValidation = false
            }

            var numOptionsSelected = 0
            val editor = sharedPreferences.edit()

            val plan = plans[binding.spinnerPlan.selectedIndex]
            if (binding.spinnerPlan.selectedIndex != 0) {
                numOptionsSelected++
                editor.putInt(PLAN, binding.spinnerPlan.selectedIndex)
            }

            val city = cities[binding.spinnerCity.selectedIndex]
            if (binding.spinnerCity.selectedIndex != 0) {
                numOptionsSelected++
                editor.putInt(CITIES, binding.spinnerCity.selectedIndex)
            }

            val speciality = specialities[binding.spinnerSpeciality.selectedIndex]
            if (binding.spinnerSpeciality.selectedIndex != 0) {
                numOptionsSelected++
                editor.putInt(SPECIALITY, binding.spinnerSpeciality.selectedIndex)
            }

            val professionalClass = professionalClass[binding.viewFilters.spinnerProfessionalClass.selectedIndex]
            if (binding.viewFilters.spinnerProfessionalClass.selectedIndex != 0) {
                numOptionsSelected++
                editor.putInt(PROFESSIONAL_CLASS, binding.viewFilters.spinnerProfessionalClass.selectedIndex)
            }

            val serviceType = serviceType[binding.viewFilters.spinnerServiceType.selectedIndex]
            if (binding.viewFilters.spinnerServiceType.selectedIndex != 0) {
                numOptionsSelected++
                editor.putInt(SERVICE_TYPE, binding.viewFilters.spinnerServiceType.selectedIndex)
            }

            val establishmentType = establishmentType[binding.viewFilters.spinnerEstablishmentType.selectedIndex]
            if (binding.viewFilters.spinnerEstablishmentType.selectedIndex != 0) {
                numOptionsSelected++
                editor.putInt(ESTABLISHMENT_TYPE, binding.viewFilters.spinnerEstablishmentType.selectedIndex)
            }

            val address_filter = binding.viewFilters.addressplanFilterTextView.text.toString()
            if (address_filter != "") {
                numOptionsSelected++
                editor.putString(ADDRESS, address_filter)
            }
            val neighborhood_filter = binding.viewFilters.neighborhoodFilterTextView.text.toString()
            if (neighborhood_filter != "") {
                numOptionsSelected++
                editor.putString(NEIGHBORHOOD, neighborhood_filter)
            }
            val zipcode_filter = binding.viewFilters.zipcodeFilterTextView.text.toString()
            if (zipcode_filter != "") {
                numOptionsSelected++
                editor.putString(ZIPCODE, zipcode_filter)
            }
            val number_on_the_board_filter = binding.viewFilters.numberOnTheBoardFilterTextView.text.toString()
            if (number_on_the_board_filter != "") {
                numOptionsSelected++
                editor.putString(NUMBER_ON_THE_BOARD, number_on_the_board_filter)
            }
            val prof_fantasy_filter = binding.viewFilters.profFantasyCompanyFilterTextView.text.toString()
            if (prof_fantasy_filter != "") {
                numOptionsSelected++
                editor.putString(PROF_FANTASY, prof_fantasy_filter)
            }
            val cnpj_filter = binding.viewFilters.cnpjFilterTextView.text.toString()
            if (cnpj_filter != "") {
                numOptionsSelected++
                editor.putString(CNPJ, cnpj_filter)
            }
            val phones_filter = binding.viewFilters.phonesFilterTextView.text.toString()
            if (phones_filter != "") {
                numOptionsSelected++
                editor.putString(PHONES, phones_filter)
            }


            // Qualificações (mesma ordem e regra do legado).
            var qualificationsSearch = ""
            if (binding.viewFilters.cbA.isChecked) {
                qualificationsSearch = "A"
                editor.putInt(CBA, 1)
            } else editor.putInt(CBA, 0)
            if (binding.viewFilters.cbN.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "N" else "$qualificationsSearch;N"
                editor.putInt(CBN, 1)
            } else editor.putInt(CBN, 0)
            if (binding.viewFilters.cbP.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "P" else "$qualificationsSearch;P"
                editor.putInt(CBP, 1)
            } else editor.putInt(CBP, 0)
            if (binding.viewFilters.cbR.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "R" else "$qualificationsSearch;R"
                editor.putInt(CBR, 1)
            } else editor.putInt(CBR, 0)
            if (binding.viewFilters.cbE.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "E" else "$qualificationsSearch;E"
                editor.putInt(CBE, 1)
            } else editor.putInt(CBE, 0)
            if (binding.viewFilters.cbQ.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "Q" else "$qualificationsSearch;Q"
                editor.putInt(CBQ, 1)
            } else editor.putInt(CBQ, 0)
            if (binding.viewFilters.cbG.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "G" else "$qualificationsSearch;G"
                editor.putInt(CBG, 1)
            } else editor.putInt(CBG, 0)
            if (binding.viewFilters.cbI.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "I" else "$qualificationsSearch;I"
                editor.putInt(CBI, 1)
            } else editor.putInt(CBI, 0)
            if (binding.viewFilters.cbD.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "D" else "$qualificationsSearch;D"
                editor.putInt(CBD, 1)
            } else editor.putInt(CBD, 0)
            if (binding.viewFilters.cbM.isChecked) {
                qualificationsSearch = if (qualificationsSearch.isEmpty()) "M" else "$qualificationsSearch;M"
                editor.putInt(CBM, 1)
            } else editor.putInt(CBN, 0)

            editor.apply()
            if (numOptionsSelected < 3) {
                showDialogFewOptions(
                    plan, city, speciality, professionalClass, serviceType, establishmentType,
                    address_filter, neighborhood_filter, zipcode_filter, number_on_the_board_filter,
                    prof_fantasy_filter, cnpj_filter, phones_filter, qualificationsSearch
                )
            } else if (maskValidation) {
                submitSearch(
                    plan, city, speciality, professionalClass, serviceType, establishmentType,
                    address_filter, neighborhood_filter, zipcode_filter, number_on_the_board_filter,
                    prof_fantasy_filter, cnpj_filter, phones_filter, qualificationsSearch
                )
            }
        }


        binding.buttonCleanFields.setOnClickListener {
            selectAllSpinnerToDefault()
        }

        binding.viewFilters.filtersTextView.setOnClickListener {
            pressed = !pressed
            showAdvancedFilter(pressed)
        }

        binding.orderByDistanceCheckBox.setOnCheckedChangeListener { _, checked ->
            viewModel.onOrderByDistanceChanged(checked)
            if (checked) {
                askForPermissions()
            }
        }
    }

    // =====================================================================
    // Busca → Lista (via ViewModel)
    // =====================================================================
    private fun submitSearch(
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
        viewModel.submitSearch(
            plan, city, speciality, professionalClass, serviceType, establishmentType,
            address, neighborhood, zipcode, numberOnTheBoard, profFantasy, cnpj,
            phones, qualificationsSearch
        )
    }

    private fun showDialogFewOptions(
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
        DialogHelper.showDialog(
            this,
            R.string.title_few_options,
            R.string.text_few_options,
            R.string.global_yes,
            R.string.action_cancel,
            {
                submitSearch(
                    plan, city, speciality, professionalClass, serviceType, establishmentType,
                    address, neighborhood, zipcode, numberOnTheBoard, profFantasy, cnpj,
                    phones, qualificationsSearch
                )
            })
    }
}
